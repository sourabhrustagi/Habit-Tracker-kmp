package com.example.habittracker.di

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.habittracker.data.AcceptBiometricGate
import com.example.habittracker.data.BiometricGate
import com.example.habittracker.data.HabitCache
import com.example.habittracker.data.SecureKeyStore
import com.example.habittracker.data.SqlHabitCache
import com.example.habittracker.db.HabitDatabase
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import java.io.File
import org.koin.dsl.module

private class FileSecureKeyStore : SecureKeyStore {
    private val file = File(System.getProperty("user.home"), ".habittracker/db.key")
    override fun getOrCreateKey(): ByteArray {
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            file.writeBytes(ByteArray(32) { index -> (index * 3 + 1).toByte() })
        }
        return file.readBytes()
    }
}

private val desktopModule = module {
    single<HttpClientEngine> { OkHttp.create() }
    single<SqlDriver> {
        val path = File(System.getProperty("user.home"), ".habittracker/habits.db")
        path.parentFile?.mkdirs()
        JdbcSqliteDriver("jdbc:sqlite:${path.absolutePath}").also { driver ->
            try {
                HabitDatabase.Schema.create(driver)
            } catch (_: Exception) {
                // Tables already exist from the previous launch.
            }
        }
    }
    single { HabitDatabase(get()) }
    single<HabitCache> { SqlHabitCache(get()) }
    single<SecureKeyStore> { FileSecureKeyStore() }
    single<BiometricGate> { AcceptBiometricGate() }
}

fun startDesktopKoin() = startAppKoin(desktopModule)
