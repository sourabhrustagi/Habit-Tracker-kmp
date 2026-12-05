package com.example.habittracker.data

import com.example.habittracker.model.CheckIn
import com.example.habittracker.model.Habit
import com.example.habittracker.model.OutboxRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Web targets have no synchronous SQLDelight driver in this sample. The UI still reads only this cache. */
class MemoryHabitCache : HabitCache {
    private val habits = MutableStateFlow<List<Habit>>(emptyList())
    private val checkIns = MutableStateFlow<List<CheckIn>>(emptyList())
    private val pendingSends = MutableStateFlow<List<OutboxRow>>(emptyList())

    override fun observe(): Flow<List<Habit>> = habits

    override fun observeCheckIns(habitId: String): Flow<List<CheckIn>> =
        checkIns.map { rows -> rows.filter { it.habitId == habitId } }

    override fun merge(habits: List<Habit>) {
        val unsent = pending().map { it.id }.toSet()
        habits.filterNot { it.id in unsent }.forEach(::insert)
    }

    override fun insert(habit: Habit) {
        habits.update { current ->
            (current.filterNot { it.id == habit.id } + habit).sortedBy { it.name }
        }
    }

    override fun markSynced(id: String) {
        habits.update { current -> current.map { if (it.id == id) it.copy(synced = true) else it } }
        dropOutbox(id)
    }

    override fun pending(): List<Habit> = habits.value.filterNot { it.synced }

    override fun addCheckIn(checkIn: CheckIn) {
        checkIns.update { it + checkIn }
    }

    override fun outbox(): List<OutboxRow> = pendingSends.value

    override fun insertPending(habit: Habit) {
        insert(habit)
        pendingSends.update { current ->
            current.filterNot { it.habitId == habit.id } + OutboxRow(habit.id, habit.id, 0)
        }
    }

    override fun dropOutbox(habitId: String) {
        pendingSends.update { current -> current.filterNot { it.habitId == habitId } }
    }

    override fun bump(habitId: String) {
        pendingSends.update { current ->
            current.map { if (it.habitId == habitId) it.copy(attempts = it.attempts + 1) else it }
        }
    }

    override fun clear() {
        habits.value = emptyList()
        checkIns.value = emptyList()
        pendingSends.value = emptyList()
    }
}
