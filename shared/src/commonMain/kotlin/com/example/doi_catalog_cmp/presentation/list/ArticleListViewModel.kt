package com.example.doi_catalog_cmp.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doi_catalog_cmp.domain.ArticleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

class ArticleListViewModel(
    private val repository: ArticleRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()
    private var requestJob: Job? = null
    private val _state = MutableStateFlow<ArticleListState>(ArticleListState.Loading)
    val state: StateFlow<ArticleListState> = _state.asStateFlow()

    init {
        load(_query.value)
    }

    fun search(query: String) = load(query)

    fun retry() = load(_query.value)

    fun loadNextPage() {
        val current = _state.value as? ArticleListState.Success ?: return
        val cursor = current.nextCursor ?: return
        if (current.appendState == AppendState.Loading) return

        _state.value = current.copy(appendState = AppendState.Loading)
        requestJob = viewModelScope.launch {
            try {
                val page = repository.getArticlePage(current.query, cursor)
                val merged = withContext(Dispatchers.Default) {
                    (current.articles + page.articles).distinctBy { it.doi.lowercase() }
                }
                ensureActive()
                _state.value = current.copy(
                    articles = merged,
                    nextCursor = page.nextCursor,
                    appendState = AppendState.Idle
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                _state.value = current.copy(appendState = AppendState.Error)
            }
        }
    }

    private fun load(query: String) {
        _query.value = query
        requestJob?.cancel()

        _state.value = ArticleListState.Loading
        requestJob = viewModelScope.launch {
            try {
                val page = repository.getArticlePage(query)
                val articles = page.articles.distinctBy { it.doi.lowercase() }

                ensureActive()
                _state.value = if (articles.isEmpty()) {
                    ArticleListState.NotFound
                } else {
                    ArticleListState.Success(articles, query, page.nextCursor)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                _state.value = ArticleListState.Error
            }
        }
    }
}
