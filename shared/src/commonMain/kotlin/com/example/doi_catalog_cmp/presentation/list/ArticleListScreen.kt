package com.example.doi_catalog_cmp.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.doi_catalog_cmp.domain.ArticleModel
import com.example.doi_catalog_cmp.presentation.list.ArticleCard
import doi_catalog_cmp.shared.generated.resources.favorites
import doi_catalog_cmp.shared.generated.resources.empty_favorites
import doi_catalog_cmp.shared.generated.resources.Res
import doi_catalog_cmp.shared.generated.resources.app_title
import doi_catalog_cmp.shared.generated.resources.nothing_found
import doi_catalog_cmp.shared.generated.resources.search_hint
import doi_catalog_cmp.shared.generated.resources.load_error
import doi_catalog_cmp.shared.generated.resources.retry
import doi_catalog_cmp.shared.generated.resources.end_of_list
import doi_catalog_cmp.shared.generated.resources.load_more_error
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource

@Composable
fun ArticleListScreen(
    state: ArticleListState,
    onArticleClick: (ArticleModel) -> Unit,
    onSearch: (String) -> Unit,
    onRetry: () -> Unit,
    onLoadNextPage: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLn: () -> Unit,
    isRusLn: Boolean,
    isDarkTheme: Boolean,
    query: String,
    onlyFavorites: Boolean,
    onToggleFavorites: () -> Unit
) {
    val loadNextPage by rememberUpdatedState(onLoadNextPage)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.app_title)) },
                actions = {
                    TextButton(onClick = onToggleLn) {
                        Text(if (isRusLn) "RU" else "EN")
                    }
                    TextButton(onClick = onToggleTheme) {
                        Text(if (isDarkTheme) "☀️" else "🌙")
                    }

                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            FilterChip(
                selected = onlyFavorites,
                onClick = onToggleFavorites,
                label = { Text(stringResource(Res.string.favorites)) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            if (!onlyFavorites) OutlinedTextField(
                value = query,
                onValueChange = onSearch,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                placeholder = { Text(stringResource(Res.string.search_hint)) },
                singleLine = true
            )

            when (state) {
                is ArticleListState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is ArticleListState.Success -> {
                    val listState = rememberLazyListState()
                    if (state.nextCursor != null && state.appendState == AppendState.Idle) {
                        LaunchedEffect(listState, state.query, state.nextCursor, state.articles.size) {
                            snapshotFlow {
                                val layout = listState.layoutInfo
                                val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
                                layout.totalItemsCount >= state.articles.size &&
                                    lastVisible >= state.articles.lastIndex
                            }.first { it }
                            loadNextPage()
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.articles, key = { it.doi.lowercase() }) { article ->
                            ArticleCard(
                                article = article,
                                onClick = { onArticleClick(article) }
                            )
                        }
                        if (state.nextCursor == null || state.appendState != AppendState.Idle) {
                            item {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    when {
                                        state.appendState == AppendState.Loading ->
                                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                        state.appendState == AppendState.Error -> {
                                            Text(stringResource(Res.string.load_more_error))
                                            TextButton(onClick = onLoadNextPage) {
                                                Text(stringResource(Res.string.retry))
                                            }
                                        }
                                        else -> Text(stringResource(Res.string.end_of_list))
                                    }
                                }
                            }
                        }
                    }
                }
                ArticleListState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stringResource(Res.string.load_error))
                        Button(onClick = onRetry) {
                            Text(stringResource(Res.string.retry))
                        }
                    }
                }
                is ArticleListState.NotFound -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(if (onlyFavorites) Res.string.empty_favorites else Res.string.nothing_found))
                    }
                }
            }
        }
    }
}