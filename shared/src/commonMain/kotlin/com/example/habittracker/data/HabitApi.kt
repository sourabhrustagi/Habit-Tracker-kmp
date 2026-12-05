package com.example.habittracker.data

import com.example.habittracker.model.Habit
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json

class OfflineException(message: String) : Exception(message)

class MockNetwork {
    var offline: Boolean = false
}

private val fixtureJson = Json.encodeToString(
    listOf(
        Habit("h1", "Drink water", "daily", 1_773_450_300_000L, 150, "USD", synced = true),
        Habit("h2", "Walk", "weekly", null, 0, "EUR", synced = true),
    ),
)

private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

fun createMockClient(network: MockNetwork, latencyMs: Long): HttpClient = HttpClient(MockEngine) {
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
    engine {
        addHandler { request ->
            delay(latencyMs)
            if (network.offline) {
                respond(
                    """{"message":"offline"}""",
                    HttpStatusCode.ServiceUnavailable,
                    jsonHeaders,
                )
            } else if (request.url.encodedPath.endsWith("/habits")) {
                respond(fixtureJson, HttpStatusCode.OK, jsonHeaders)
            } else {
                respond("""{"message":"missing"}""", HttpStatusCode.NotFound, jsonHeaders)
            }
        }
    }
}

class HabitApi(private val client: HttpClient) {
    suspend fun fetch(): List<Habit> {
        val response = client.get("https://mock.habits/habits")
        if (response.status.value >= 400) throw OfflineException("offline")
        return response.body()
    }

    suspend fun send(habit: Habit, signature: String) {
        val response = client.post("https://mock.habits/habits") {
            contentType(ContentType.Application.Json)
            header("X-Signature", signature)
            setBody(habit)
        }
        if (response.status.value >= 400) throw OfflineException("offline")
    }
}
