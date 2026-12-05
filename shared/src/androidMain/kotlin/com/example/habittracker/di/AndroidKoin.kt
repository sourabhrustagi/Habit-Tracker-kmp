package com.example.habittracker.di

import android.content.Context
import androidx.fragment.app.FragmentActivity
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.example.habittracker.AndroidBiometricGate
import com.example.habittracker.AndroidEntry
import com.example.habittracker.AndroidSecureKeyStore
import com.example.habittracker.data.BiometricGate
import com.example.habittracker.data.HabitCache
import com.example.habittracker.data.SecureKeyStore
import com.example.habittracker.data.SqlHabitCache
import com.example.habittracker.db.HabitDatabase
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module

private val androidModule = module {
    single<HttpClientEngine> { OkHttp.create() }
    single<SqlDriver> {
        AndroidSqliteDriver(HabitDatabase.Schema, get<Context>(), "habits.db")
    }
    single { HabitDatabase(get()) }
    single<HabitCache> { SqlHabitCache(get()) }
    single<SecureKeyStore> { AndroidSecureKeyStore(get()) }
    single<BiometricGate> { AndroidBiometricGate() }
}

fun startAndroidKoin(activity: FragmentActivity) {
    AndroidEntry.activity = activity
    if (org.koin.mp.KoinPlatform.getKoinOrNull() != null) return
    startKoin {
        androidContext(activity.applicationContext)
        modules(commonModule, androidModule)
    }
}
