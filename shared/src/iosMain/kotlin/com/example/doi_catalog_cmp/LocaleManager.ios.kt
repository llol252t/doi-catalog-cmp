package com.example.doi_catalog_cmp

import platform.Foundation.NSUserDefaults

actual fun setAppLocale(language: String) {
    NSUserDefaults.standardUserDefaults.setObject(listOf(language), forKey = "AppleLanguages")
}
