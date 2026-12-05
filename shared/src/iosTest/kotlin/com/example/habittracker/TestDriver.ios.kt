package com.example.habittracker

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.inMemoryDriver
import com.example.habittracker.db.HabitDatabase
import kotlin.test.Test
import kotlin.test.assertEquals

actual fun sqliteTestDriver(): SqlDriver? = inMemoryDriver(HabitDatabase.Schema)

class LocaleIosTest {
    @Test
    fun launchArgumentLocale() {
        localeTagForTests = "de-DE"
        try {
            assertEquals("de-DE", defaultLocaleTag())
        } finally {
            localeTagForTests = null
        }
    }
}
