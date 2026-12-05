package com.example.habittracker

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.habittracker.db.HabitDatabase
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

actual fun sqliteTestDriver(): SqlDriver? {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    HabitDatabase.Schema.create(driver)
    return driver
}

class LocaleTestRule(private val locale: Locale) : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            val previous = Locale.getDefault()
            Locale.setDefault(locale)
            try {
                base.evaluate()
            } finally {
                Locale.setDefault(previous)
            }
        }
    }
}

class LocaleAndroidHostTest {
    @get:org.junit.Rule
    val locale = LocaleTestRule(Locale.GERMANY)

    @Test
    fun germanLocaleIsVisible() {
        assertEquals("de-DE", defaultLocaleTag())
    }
}
