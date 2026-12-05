package com.example.habittracker.di

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.js.Js

actual fun webEngine(): HttpClientEngine = Js.create()
