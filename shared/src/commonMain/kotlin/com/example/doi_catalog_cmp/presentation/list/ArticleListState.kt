package com.example.doi_catalog_cmp.presentation.list

import com.example.doi_catalog_cmp.domain.ArticleModel

sealed interface ArticleListState{
    data object Loading : ArticleListState
    data class Success(
        val articles : List<ArticleModel>,
        val query: String,
        val nextCursor: String?,
        val appendState: AppendState = AppendState.Idle
    ) : ArticleListState
    data object NotFound : ArticleListState
    data object Error : ArticleListState
}

enum class AppendState {
    Idle,
    Loading,
    Error
}
