package com.example.habittracker.di

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.example.habittracker.IosBiometricGate
import com.example.habittracker.IosSecureKeyStore
import com.example.habittracker.data.BiometricGate
import com.example.habittracker.data.HabitCache
import com.example.habittracker.data.SecureKeyStore
import com.example.habittracker.data.SqlHabitCache
import com.example.habittracker.db.HabitDatabase
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import org.koin.dsl.module

private val iosModule = module {
    single<HttpClientEngine> { Darwin.create() }
    single<SqlDriver> { NativeSqliteDriver(HabitDatabase.Schema, "habits.db") }
    single { HabitDatabase(get()) }
    single<HabitCache> { SqlHabitCache(get()) }
    single<SecureKeyStore> { IosSecureKeyStore() }
    single<BiometricGate> { IosBiometricGate() }
}

fun startIosKoin() = startAppKoin(iosModule)
