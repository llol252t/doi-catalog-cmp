package com.example.doi_catalog_cmp.data.network

import com.example.doi_catalog_cmp.domain.ArticlePage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

fun main() {
    val scope = CoroutineScope(Dispatchers.Default)
    val session = openLocalArticleRepository()
    val repository = session.repository

    listenForArticleRequest { operation, value, argument, reply, fail ->
        scope.launch {
            try {
                val page = when (operation) {
                    "page" -> repository.getArticlePage(value, argument.ifEmpty { null })
                    "detail" -> ArticlePage(listOfNotNull(repository.getArticleById(value)))
                    "related" -> ArticlePage(listOfNotNull(repository.getRelatedArticle(value, argument)))
                    else -> error("Unknown article request")
                }
                reply(Json.encodeToString(page))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e.message ?: "Article request failed")
            } finally {
                session.close()
            }
        }
    }
}

private fun listenForArticleRequest(
    handler: (String, String, String, (String) -> Unit, (String) -> Unit) -> Unit
) {
    js("""
        self.addEventListener("message", function (event) {
            const { operation, value, argument } = event.data;
            handler(operation, value, argument,
                function (json) { self.postMessage({ page: JSON.parse(json) }); },
                function (error) { self.postMessage({ error: error }); });
        }, { once: true });
    """)
}
