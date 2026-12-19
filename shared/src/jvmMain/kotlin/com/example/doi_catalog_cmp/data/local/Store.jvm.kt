package com.example.doi_catalog_cmp.data.local

import androidx.compose.runtime.Composable
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.StandardCopyOption

private object DesktopStore : KeyValueStore {
    private val directory = Paths.get(System.getProperty("user.home"), ".doi-catalog")

    override fun read(key: String): String? {
        val file = directory.resolve(key)
        return if (Files.isRegularFile(file)) Files.readString(file) else null
    }

    override fun write(key: String, value: String) {
        Files.createDirectories(directory)
        val temporary = Files.createTempFile(directory, key, ".tmp")
        try {
            Files.writeString(temporary, value)
            Files.move(temporary, directory.resolve(key), StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary)
        }
    }
}

@Composable
internal actual fun rememberStore(): KeyValueStore = DesktopStore
