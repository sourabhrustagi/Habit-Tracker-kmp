package com.example.habittracker.di

import com.example.habittracker.data.AcceptBiometricGate
import com.example.habittracker.data.BiometricGate
import com.example.habittracker.data.HabitCache
import com.example.habittracker.data.MemoryHabitCache
import com.example.habittracker.data.MemorySecureKeyStore
import com.example.habittracker.data.SecureKeyStore
import io.ktor.client.engine.HttpClientEngine
import org.koin.dsl.module

expect fun webEngine(): HttpClientEngine

private val webModule = module {
    single<HttpClientEngine> { webEngine() }
    single<HabitCache> { MemoryHabitCache() }
    single<SecureKeyStore> { MemorySecureKeyStore() }
    single<BiometricGate> { AcceptBiometricGate() }
}

fun startWebKoin() = startAppKoin(webModule)
