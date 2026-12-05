package com.example.habittracker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue

/**
 * In-app language. Each platform actual applies the tag to the system locale
 * that Compose resources read, and returns a [ProvidedValue] so composition restarts.
 */
expect object LocalAppLocale {
    val current: String

    @Composable
    infix fun provides(value: String?): ProvidedValue<*>
}

expect fun defaultLocaleTag(): String
