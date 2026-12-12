package com.example.doi_catalog_cmp

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

@OptIn(ExperimentalWasmJsInterop::class)
private fun currentDoi(): String? = js("""
    (() => {
        if (!location.hash.startsWith('#/article/')) return null;
        try { return decodeURIComponent(location.hash.slice(10)) || null; }
        catch (error) { return null; }
    })()
""")

@OptIn(ExperimentalWasmJsInterop::class)
private fun pushArticle(doi: String) {
    js("history.pushState({ doiCatalog: true }, '', '#/article/' + encodeURIComponent(doi))")
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun backToCatalog() {
    js("""
        if (history.state && history.state.doiCatalog) history.back();
        else {
            history.replaceState(null, '', location.pathname + location.search);
            window.dispatchEvent(new Event('hashchange'));
        }
    """)
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun observeAddress(callback: () -> Unit, enabled: Boolean) {
    js("""
        if (enabled) window.addEventListener('hashchange', callback);
        else window.removeEventListener('hashchange', callback);
    """)
}

private object BrowserAddress : ArticleAddress {
    override fun current() = currentDoi()
    override fun open(doi: String) = pushArticle(doi)
    override fun back() = backToCatalog()
    override fun listen(onChange: (String?) -> Unit): () -> Unit {
        val callback = { onChange(current()) }
        observeAddress(callback, true)
        return { observeAddress(callback, false) }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport { App(BrowserAddress) }
}
