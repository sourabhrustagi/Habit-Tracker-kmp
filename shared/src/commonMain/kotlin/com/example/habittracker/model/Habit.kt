package com.example.habittracker.model

import kotlinx.serialization.Serializable

@Serializable
data class Habit(
    val id: String,
    val name: String,
    val cadence: String,
    val reminderEpochMillis: Long?,
    val pledgeMinor: Long,
    val currencyCode: String,
    val synced: Boolean = false,
)

data class CheckIn(
    val id: String,
    val habitId: String,
    val epochDay: Long,
)

data class OutboxRow(
    val id: String,
    val habitId: String,
    val attempts: Long,
)
