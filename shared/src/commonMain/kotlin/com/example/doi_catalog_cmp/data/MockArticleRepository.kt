package com.example.doi_catalog_cmp.data

import com.example.doi_catalog_cmp.domain.ArticleModel
import com.example.doi_catalog_cmp.domain.ArticleRepository
import com.example.doi_catalog_cmp.domain.ArticlePage

class MockArticleRepository : ArticleRepository {
    override suspend fun getArticleById(doi: String): ArticleModel? {
        return mockArticles.find { it.doi == doi }
    }

    override suspend fun getArticlePage(query: String, cursor: String?): ArticlePage {
        return ArticlePage(searchArticles(query))
    }

    private fun searchArticles(query: String): List<ArticleModel> {
        if (query.isBlank()) return mockArticles
        val q = query.lowercase()
        return mockArticles.filter { article ->
            article.title.lowercase().contains(q) ||
                    article.authors.any { author -> author.lowercase().contains(q) } ||
                    article.journal.lowercase().contains(q)
        }
    }
    override suspend fun getRelatedArticle(journal: String, excludeDoi: String): ArticleModel? {
        return mockArticles.firstOrNull {
            it.journal == journal && it.doi != excludeDoi
        }
    }
}