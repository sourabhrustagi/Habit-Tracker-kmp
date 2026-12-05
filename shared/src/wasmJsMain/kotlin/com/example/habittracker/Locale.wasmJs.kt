package com.example.habittracker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

actual object LocalAppLocale {
    private var tag: String = "en-US"

    actual val current: String get() = tag

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        tag = value ?: tag
        val direction = if (tag.startsWith("ar") || tag.startsWith("he")) LayoutDirection.Rtl else LayoutDirection.Ltr
        return LocalLayoutDirection.provides(direction)
    }
}

actual fun defaultLocaleTag(): String = "en-US"
