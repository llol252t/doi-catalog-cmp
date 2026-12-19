package com.example.doi_catalog_cmp.data.local

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberStore(): KeyValueStore {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        val preferences = context.getSharedPreferences("doi-catalog", Context.MODE_PRIVATE)
        object : KeyValueStore {
            override fun read(key: String) = preferences.getString(key, null)
            override fun write(key: String, value: String) {
                preferences.edit().putString(key, value).apply()
            }
        }
    }
}
