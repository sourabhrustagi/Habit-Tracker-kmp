package com.example.habittracker.data

import com.example.habittracker.model.CheckIn
import com.example.habittracker.model.Habit
import com.example.habittracker.model.OutboxRow
import kotlinx.coroutines.flow.Flow

interface HabitCache {
    fun observe(): Flow<List<Habit>>
    fun observeCheckIns(habitId: String): Flow<List<CheckIn>>
    fun replaceAll(habits: List<Habit>)
    fun insert(habit: Habit)
    fun markSynced(id: String)
    fun pending(): List<Habit>
    fun addCheckIn(checkIn: CheckIn)
    fun outbox(): List<OutboxRow>
    fun enqueue(habitId: String)
    fun dropOutbox(habitId: String)
    fun bump(habitId: String)
    fun clear()
}
