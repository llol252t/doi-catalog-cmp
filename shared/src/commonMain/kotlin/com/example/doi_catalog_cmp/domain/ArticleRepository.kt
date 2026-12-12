package com.example.doi_catalog_cmp.domain

interface ArticleRepository {
    suspend fun getArticlePage(query: String, cursor: String? = null): ArticlePage
    suspend fun getArticleById(doi: String): ArticleModel?

    suspend fun  getRelatedArticle(journal: String, excludeDoi: String) : ArticleModel?
}