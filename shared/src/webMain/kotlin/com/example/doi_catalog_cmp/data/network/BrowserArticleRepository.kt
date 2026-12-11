package com.example.doi_catalog_cmp.data.network

import com.example.doi_catalog_cmp.domain.ArticleModel
import com.example.doi_catalog_cmp.domain.ArticlePage
import com.example.doi_catalog_cmp.domain.ArticleRepository
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal actual fun openArticleRepository(): ArticleRepositorySession {
    val repository = BrowserArticleRepository()
    return ArticleRepositorySession(repository, repository::close)
}

private class BrowserArticleRepository : ArticleRepository {
    private val pending = mutableMapOf<ArticleWorker, CancellableContinuation<ArticlePage>>()
    private var closed = false

    override suspend fun getArticlePage(query: String, cursor: String?): ArticlePage =
        request("page", query, cursor.orEmpty())

    override suspend fun getArticleById(doi: String): ArticleModel? =
        request("detail", doi).articles.firstOrNull()

    override suspend fun getRelatedArticle(journal: String, excludeDoi: String): ArticleModel? =
        request("related", journal, excludeDoi).articles.firstOrNull()

    fun close() {
        closed = true
        val requests = pending.toMap()
        pending.clear()
        for ((worker, continuation) in requests) {
            worker.terminate()
            continuation.cancel()
        }
    }

    private suspend fun request(
        operation: String,
        value: String = "",
        argument: String = ""
    ): ArticlePage = withTimeoutOrNull(40_000) {
        suspendCancellableCoroutine { continuation ->
            if (closed) {
                continuation.cancel()
                return@suspendCancellableCoroutine
            }
            val worker = startArticleWorker(
                operation,
                value,
                argument,
                onSuccess = { sender, page ->
                    if (pending.remove(sender) != null) {
                        sender.terminate()
                        try {
                            val models = List(page.articles.length) { index -> page.articles.at(index).toModel() }
                            continuation.resume(ArticlePage(models, page.nextCursor.ifEmpty { null }))
                        } catch (e: Exception) {
                            continuation.resumeWithException(e)
                        }
                    }
                },
                onFailure = { sender, message ->
                    if (pending.remove(sender) != null) {
                        sender.terminate()
                        continuation.resumeWithException(IllegalStateException(message))
                    }
                }
            )
            pending[worker] = continuation
            continuation.invokeOnCancellation {
                pending.remove(worker)
                worker.terminate()
            }
        }
    } ?: error("Article worker timed out")
}

private external interface ArticleWorker {
    fun terminate()
}

private external interface WorkerPage {
    val articles: WorkerArticles
    val nextCursor: String
}

private external interface WorkerArticles {
    val length: Int
    fun at(index: Int): WorkerArticle
}

private external interface WorkerAuthors {
    val length: Int
    fun at(index: Int): String
}

private external interface WorkerArticle {
    val doi: String
    val title: String
    val authors: WorkerAuthors
    val year: Int
    val journal: String
    val type: String
    val abstractText: String
}

private fun WorkerArticle.toModel() = ArticleModel(
    doi, title, List(authors.length) { authors.at(it) }, year, journal, type, abstractText
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun startArticleWorker(
    operation: String,
    value: String,
    argument: String,
    onSuccess: (ArticleWorker, WorkerPage) -> Unit,
    onFailure: (ArticleWorker, String) -> Unit
): ArticleWorker = js("""
    (() => {
        const worker = new Worker(new URL("article-worker/crossref-worker.js", document.baseURI));
        worker.onmessage = ({ data }) => {
            if (data.error != null) onFailure(worker, data.error);
            else {
                data.page.nextCursor = data.page.nextCursor || "";
                onSuccess(worker, data.page);
            }
        };
        worker.onerror = (event) => onFailure(worker, event.message || "Article worker failed");
        worker.onmessageerror = () => onFailure(worker, "Invalid article worker reply");
        worker.postMessage({ operation, value, argument });
        return worker;
    })()
""")
