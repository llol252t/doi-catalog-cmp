package com.example.doi_catalog_cmp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.example.doi_catalog_cmp.data.local.*
import com.example.doi_catalog_cmp.data.network.openArticleRepository
import com.example.doi_catalog_cmp.domain.ArticleModel
import com.example.doi_catalog_cmp.navigation.ArticleDetailRoute
import com.example.doi_catalog_cmp.navigation.ArticleListRoute
import com.example.doi_catalog_cmp.presentation.list.*
import com.example.doi_catalog_cmp.presentation.list.detail.*
import com.example.doi_catalog_cmp.ui.theme.AppTheme
import doi_catalog_cmp.shared.generated.resources.Res
import doi_catalog_cmp.shared.generated.resources.save_error
import doi_catalog_cmp.shared.generated.resources.select_article
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import org.jetbrains.compose.resources.stringResource

interface ArticleAddress {
    fun current(): String?
    fun open(doi: String)
    fun back()
    fun listen(onChange: (String?) -> Unit): () -> Unit
}

// Screen ViewModels survive Android configuration changes and share this client lifetime.
private class CatalogSession(store: KeyValueStore) : ViewModel() {
    private val session = openArticleRepository()
    val repository = CachedArticleRepository(session.repository, store)

    override fun onCleared() = session.close()
}

@Composable
fun App(address: ArticleAddress? = null) {
    val store = rememberStore()
    val session: CatalogSession = viewModel { CatalogSession(store) }
    val repository = session.repository
    val listModel: ArticleListViewModel = viewModel { ArticleListViewModel(repository) }
    val query by listModel.query.collectAsState()
    val listState by listModel.state.collectAsState()
    var onlyFavorites by rememberSaveable { mutableStateOf(false) }
    var favorites by remember(store) {
        mutableStateOf(store.decode<List<ArticleModel>>("favorites").orEmpty())
    }
    var dark by remember(store) { mutableStateOf(store.read("theme") == "dark") }
    val systemLanguage = Locale.current.language
    var language by remember(store) {
        val saved = store.read("language")
        val initial = saved ?: if (systemLanguage == "ru") "ru" else "en"
        if (saved != null) setAppLocale(initial)
        mutableStateOf(initial)
    }

    val config = remember {
        SavedStateConfiguration {
            serializersModule = SerializersModule {
                polymorphic(NavKey::class) {
                    subclass(ArticleListRoute::class, ArticleListRoute.serializer())
                    subclass(ArticleDetailRoute::class, ArticleDetailRoute.serializer())
                }
            }
        }
    }
    val stack = rememberNavBackStack(config, ArticleListRoute)
    DisposableEffect(address) {
        fun show(doi: String?) {
            while (stack.size > 1) stack.removeAt(stack.lastIndex)
            if (doi != null) stack.add(ArticleDetailRoute(doi))
        }
        if (address != null) show(address.current())
        val unsubscribe = address?.listen(::show)
        onDispose { unsubscribe?.invoke() }
    }
    val openArticle: (String) -> Unit = { doi ->
        if (stack.lastOrNull() != ArticleDetailRoute(doi)) {
            stack.add(ArticleDetailRoute(doi))
            address?.open(doi)
        }
    }
    val back: () -> Unit = {
        if (address != null) address.back() else if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    key(language) {
        val saveError = stringResource(Res.string.save_error)
        fun save(key: String, value: String): Boolean = try {
            store.write(key, value)
            true
        } catch (_: Exception) {
            scope.launch { snackbar.showSnackbar(saveError) }
            false
        }
        AppTheme(darkTheme = dark) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val wide = maxWidth >= 840.dp
                val list: @Composable () -> Unit = {
                    val visible = when {
                        !onlyFavorites -> listState
                        favorites.isEmpty() -> ArticleListState.NotFound
                        else -> ArticleListState.Success(favorites, "", null)
                    }
                    ArticleListScreen(
                        state = visible, query = query,
                        onlyFavorites = onlyFavorites,
                        onToggleFavorites = { onlyFavorites = !onlyFavorites },
                        onArticleClick = { openArticle(it.doi) },
                        onSearch = listModel::search, onRetry = listModel::retry,
                        onLoadNextPage = listModel::loadNextPage,
                        isDarkTheme = dark, isRusLn = language == "ru",
                        onToggleTheme = {
                            if (save("theme", if (dark) "light" else "dark")) dark = !dark
                        },
                        onToggleLn = {
                            val next = if (language == "ru") "en" else "ru"
                            if (save("language", next)) {
                                setAppLocale(next)
                                language = next
                            }
                        }
                    )
                }
                Row(Modifier.fillMaxSize()) {
                    if (wide) {
                        Box(Modifier.weight(0.45f)) { list() }
                        VerticalDivider()
                    }
                    NavDisplay(
                        modifier = Modifier.weight(if (wide) 0.55f else 1f),
                        backStack = stack,
                        onBack = back,
                        entryProvider = entryProvider {
                            entry<ArticleListRoute> {
                                if (wide) Surface(Modifier.fillMaxSize()) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(stringResource(Res.string.select_article))
                                    }
                                } else list()
                            }
                            entry<ArticleDetailRoute> { route ->
                                val model: ArticleDetailViewModel = viewModel(key = route.doi) {
                                    ArticleDetailViewModel(repository)
                                }
                                LaunchedEffect(model, route.doi) { model.loadArticle(route.doi) }
                                val state by model.state.collectAsState()
                                ArticleDetailScreen(
                                    state = state, onBack = back,
                                    onRetry = { model.loadArticle(route.doi) },
                                    onRelatedArticleClick = openArticle,
                                    isFavorite = favorites.any { it.doi.equals(route.doi, true) },
                                    onToggleFavorite = { article ->
                                        val without = favorites.filterNot { it.doi.equals(article.doi, true) }
                                        val next = if (without.size == favorites.size) without + article else without
                                        if (save("favorites", Json.encodeToString(next))) favorites = next
                                    }
                                )
                            }
                        }
                    )
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}
