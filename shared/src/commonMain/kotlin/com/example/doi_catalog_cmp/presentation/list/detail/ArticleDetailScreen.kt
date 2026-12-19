package com.example.doi_catalog_cmp.presentation.list.detail

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.doi_catalog_cmp.domain.ArticleModel
import doi_catalog_cmp.shared.generated.resources.add_favorite
import doi_catalog_cmp.shared.generated.resources.remove_favorite
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import doi_catalog_cmp.shared.generated.resources.Res
import doi_catalog_cmp.shared.generated.resources.article_label
import doi_catalog_cmp.shared.generated.resources.article_not_found
import doi_catalog_cmp.shared.generated.resources.back_button
import doi_catalog_cmp.shared.generated.resources.related_articles
import doi_catalog_cmp.shared.generated.resources.load_error
import doi_catalog_cmp.shared.generated.resources.retry
import org.jetbrains.compose.resources.stringResource

@Composable
fun ArticleDetailScreen(
    state: ArticleDetailState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: (ArticleModel) -> Unit,
    onRelatedArticleClick: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.article_label)) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(Res.string.back_button))
                    }
                }
            )
        }
    ) { paddingValues ->
        when (state) {
            is ArticleDetailState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is ArticleDetailState.Success -> {
                val article = state.article
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    TextButton(onClick = { onToggleFavorite(article) }) {
                        Text(stringResource(if (isFavorite) Res.string.remove_favorite else Res.string.add_favorite))
                    }
                    if (article.authors.isNotEmpty()) {
                        Text(
                            text = article.authors.joinToString(", "),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    val publication = listOfNotNull(
                        article.year.takeIf { it > 0 }?.toString(),
                        article.journal.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    if (publication.isNotEmpty()) {
                        Text(
                            text = publication,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = article.type,
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (article.abstractText.isNotEmpty()) {
                        Text(
                            text = article.abstractText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (state.relatedDoi != null) {
                        Button(
                            onClick = { onRelatedArticleClick(state.relatedDoi) },
                            modifier = Modifier.padding(top = 24.dp)
                        ) {
                            Text(stringResource(Res.string.related_articles, article.journal))
                        }
                    }
                }
            }
            ArticleDetailState.Error -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(Res.string.load_error))
                    Button(onClick = onRetry) {
                        Text(stringResource(Res.string.retry))
                    }
                }
            }
            is ArticleDetailState.NotFound -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(Res.string.article_not_found))
                }
            }
        }
    }
}