package com.example.doi_catalog_cmp.data.local

import androidx.compose.runtime.Composable
import platform.Foundation.NSUserDefaults

private object AppleStore : KeyValueStore {
    private val defaults = NSUserDefaults.standardUserDefaults
    override fun read(key: String) = defaults.stringForKey("doi-catalog.$key")
    override fun write(key: String, value: String) {
        defaults.setObject(value, forKey = "doi-catalog.$key")
    }
}

@Composable
internal actual fun rememberStore(): KeyValueStore = AppleStore
