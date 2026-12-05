package com.example.habittracker

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.habittracker.db.HabitDatabase
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

actual fun sqliteTestDriver(): SqlDriver? {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    HabitDatabase.Schema.create(driver)
    return driver
}

class LocaleJvmTest {
    @Test
    fun desktopLocaleDefault() {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.GERMANY)
        try {
            assertEquals("de-DE", defaultLocaleTag())
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun germanAndArabicResourceFiles() {
        val german = java.io.File("src/commonMain/composeResources/values-de/strings.xml").readText()
        val arabic = java.io.File("src/commonMain/composeResources/values-ar/strings.xml").readText()
        assertTrue(german.contains("Erneut versuchen"))
        assertTrue(arabic.contains("العادات"))
    }
}
