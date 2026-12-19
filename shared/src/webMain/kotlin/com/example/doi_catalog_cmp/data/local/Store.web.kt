package com.example.doi_catalog_cmp.data.local

import androidx.compose.runtime.Composable

@OptIn(ExperimentalWasmJsInterop::class)
private fun readValue(key: String): String? =
    js("(() => { try { return localStorage.getItem('doi-catalog.' + key); } catch (e) { return null; } })()")

@OptIn(ExperimentalWasmJsInterop::class)
private fun writeValue(key: String, value: String): Boolean = js("""
    (() => {
        try { localStorage.setItem('doi-catalog.' + key, value); return true; }
        catch (e) { return false; }
    })()
""")

private object BrowserStore : KeyValueStore {
    override fun read(key: String) = readValue(key)
    override fun write(key: String, value: String) {
        check(writeValue(key, value)) { "Browser storage is unavailable" }
    }
}

@Composable
internal actual fun rememberStore(): KeyValueStore = BrowserStore
