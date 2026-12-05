package com.example.habittracker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import java.util.Locale

actual object LocalAppLocale {
    actual val current: String
        get() = Locale.getDefault().toLanguageTag()

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        val tag = value ?: Locale.getDefault().toLanguageTag()
        Locale.setDefault(Locale.forLanguageTag(tag))
        val direction = if (tag.startsWith("ar") || tag.startsWith("he")) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }
        return LocalLayoutDirection.provides(direction)
    }
}

actual fun defaultLocaleTag(): String = Locale.getDefault().toLanguageTag()
