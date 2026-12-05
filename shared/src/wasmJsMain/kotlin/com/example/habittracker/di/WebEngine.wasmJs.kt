package com.example.habittracker.di

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode

actual fun webEngine(): HttpClientEngine = MockEngine { respond("{}", HttpStatusCode.OK) }
