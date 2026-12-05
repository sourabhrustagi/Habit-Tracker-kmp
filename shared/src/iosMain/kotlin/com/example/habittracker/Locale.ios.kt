package com.example.habittracker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import platform.Foundation.NSLocale
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSUserDefaults
import platform.Foundation.countryCode
import platform.Foundation.currentLocale
import platform.Foundation.languageCode

var localeTagForTests: String? = null

actual object LocalAppLocale {
    private var tag: String = defaultLocaleTag()

    actual val current: String
        get() = tag

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        tag = value ?: defaultLocaleTag()
        NSUserDefaults.standardUserDefaults.setObject(listOf(tag), forKey = "AppleLanguages")
        val direction = if (tag.startsWith("ar") || tag.startsWith("he")) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }
        return LocalLayoutDirection.provides(direction)
    }
}

actual fun defaultLocaleTag(): String {
    localeTagForTests?.let { return it }
    val arguments = NSProcessInfo.processInfo.arguments.map { it.toString() }
    arguments.firstOrNull { it.startsWith("locale=") }?.substringAfter("=")?.let { return it }
    val locale = NSLocale.currentLocale
    val language = locale.languageCode ?: "en"
    val country = locale.countryCode
    return if (country.isNullOrBlank()) language else "$language-$country"
}
