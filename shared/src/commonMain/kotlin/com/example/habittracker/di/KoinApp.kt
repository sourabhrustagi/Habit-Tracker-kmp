package com.example.habittracker.di

import com.example.habittracker.data.DefaultHabitRepository
import com.example.habittracker.data.HabitApi
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.HabitSdk
import com.example.habittracker.data.MockNetwork
import com.example.habittracker.data.createMockClient
import com.example.habittracker.ui.HabitViewModel
import io.ktor.client.engine.HttpClientEngine
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val commonModule = module {
    single { MockNetwork() }
    single { createMockClient(network = get(), latencyMs = 200) }
    single { HabitApi(get()) }
    single<HabitRepository> { DefaultHabitRepository(get(), get(), get()) }
    viewModelOf(::HabitViewModel)
    single {
        HabitSdk(
            repository = get(),
            engineName = get<HttpClientEngine>().toString().substringBefore("@").substringAfterLast("."),
            keyStore = get(),
            biometrics = get(),
        )
    }
}

fun startAppKoin(platform: Module) {
    if (KoinPlatform.getKoinOrNull() != null) return
    startKoin { modules(commonModule, platform) }
}
