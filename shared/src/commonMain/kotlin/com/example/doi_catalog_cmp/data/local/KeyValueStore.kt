package com.example.doi_catalog_cmp.data.local

import androidx.compose.runtime.Composable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

internal interface KeyValueStore {
    fun read(key: String): String?
    fun write(key: String, value: String)
}

@Composable
internal expect fun rememberStore(): KeyValueStore

internal inline fun <reified T> KeyValueStore.decode(key: String): T? {
    val value = read(key) ?: return null
    return try {
        Json.decodeFromString<T>(value)
    } catch (_: SerializationException) {
        null
    }
}
