package com.example.doi_catalog_cmp.data.network

import com.example.doi_catalog_cmp.domain.ArticleModel
import com.example.doi_catalog_cmp.domain.ArticlePage
import com.example.doi_catalog_cmp.domain.ArticleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal class CrossrefArticleRepository(private val api: ArticleApi) : ArticleRepository {

    override suspend fun getArticlePage(query: String, cursor: String?): ArticlePage =
        withContext(Dispatchers.Default) {
            val page = api.getWorks(
                query = query.trim().takeIf { it.isNotEmpty() },
                cursor = cursor ?: "*",
                rows = PAGE_SIZE
            )
            val nextCursor = page.nextCursor?.takeIf {
                page.items.size == PAGE_SIZE && it.isNotBlank() && it != cursor && it != "*"
            }
            ArticlePage(
                articles = page.items.map { dto ->
                    ensureActive()
                    dto.toModel()
                },
                nextCursor = nextCursor
            )
        }

    override suspend fun getArticleById(doi: String): ArticleModel? =
        withContext(Dispatchers.Default) {
            api.getWork(doi)?.toModel()
        }
    override suspend fun getRelatedArticle(
        journal: String,
        excludeDoi: String
    ): ArticleModel? = withContext(Dispatchers.Default) {
        if (journal.isBlank()) return@withContext null

        api.getWorks(journal = journal).items.firstOrNull { candidate ->
            !candidate.doi.equals(excludeDoi, ignoreCase = true) &&
                    candidate.containerTitle.any { title ->
                        title.trim().equals(journal.trim(), ignoreCase = true)
                    }
        }?.toModel()
    }

    private companion object {
        const val PAGE_SIZE = 20
    }
}
