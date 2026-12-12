package com.example.doi_catalog_cmp.domain

import kotlinx.serialization.Serializable

@Serializable
data class ArticlePage(
    val articles: List<ArticleModel>,
    val nextCursor: String? = null
)
