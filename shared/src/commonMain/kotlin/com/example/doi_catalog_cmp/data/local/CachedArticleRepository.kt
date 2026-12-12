package com.example.doi_catalog_cmp.data.local

import com.example.doi_catalog_cmp.core.suspendRunCatching
import com.example.doi_catalog_cmp.domain.ArticleModel
import com.example.doi_catalog_cmp.domain.ArticlePage
import com.example.doi_catalog_cmp.domain.ArticleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class SavedPage(val query: String, val cursor: String?, val page: ArticlePage)

internal class CachedArticleRepository(
    private val remote: ArticleRepository,
    private val store: KeyValueStore
) : ArticleRepository {
    private val mutex = Mutex()

    override suspend fun getArticlePage(query: String, cursor: String?): ArticlePage {
        val normalized = query.trim()
        val result = suspendRunCatching { remote.getArticlePage(normalized, cursor) }
        return withContext(Dispatchers.Default) {
            mutex.withLock {
                val pages = store.decode<List<SavedPage>>("pages").orEmpty()
                val matches: (SavedPage) -> Boolean = { it.query == normalized && it.cursor == cursor }
                val page = result.getOrElse { failure ->
                    return@withLock pages.firstOrNull(matches)?.page ?: throw failure
                }
                // Keep the catalog's first page available even after a long search session.
                val updated = listOf(SavedPage(normalized, cursor, page)) + pages.filterNot(matches)
                val first = updated.firstOrNull { it.query.isEmpty() && it.cursor == null }
                val recent = updated.filter { it !== first }.take(9) + listOfNotNull(first)
                suspendRunCatching { store.write("pages", Json.encodeToString(recent)) }
                page
            }
        }
    }

    override suspend fun getArticleById(doi: String): ArticleModel? {
        val result = suspendRunCatching { remote.getArticleById(doi) }
        return withContext(Dispatchers.Default) {
            mutex.withLock {
                val details = store.decode<List<ArticleModel>>("details").orEmpty()
                val matches: (ArticleModel) -> Boolean = { it.doi.equals(doi, ignoreCase = true) }
                val article = result.getOrElse { failure ->
                    return@withLock details.firstOrNull(matches)
                        ?: store.decode<List<ArticleModel>>("favorites")?.firstOrNull(matches)
                        ?: store.decode<List<SavedPage>>("pages").orEmpty()
                            .firstNotNullOfOrNull { it.page.articles.firstOrNull(matches) }
                        ?: throw failure
                }
                val updated = listOfNotNull(article) + details.filterNot(matches)
                suspendRunCatching { store.write("details", Json.encodeToString(updated.take(30))) }
                article
            }
        }
    }

    override suspend fun getRelatedArticle(journal: String, excludeDoi: String): ArticleModel? =
        remote.getRelatedArticle(journal, excludeDoi)
}
