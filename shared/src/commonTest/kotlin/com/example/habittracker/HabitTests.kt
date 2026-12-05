package com.example.habittracker

import app.cash.sqldelight.db.SqlDriver
import com.example.habittracker.data.DefaultHabitRepository
import com.example.habittracker.data.HabitApi
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.MockNetwork
import com.example.habittracker.data.SqlHabitCache
import com.example.habittracker.data.createMockClient
import com.example.habittracker.db.HabitDatabase
import com.example.habittracker.model.CheckIn
import com.example.habittracker.model.Habit
import com.example.habittracker.ui.HabitListState
import com.example.habittracker.ui.HabitStateHolder
import com.example.habittracker.ui.formatMoney
import com.example.habittracker.ui.formatReminder
import com.example.habittracker.ui.layoutDirectionFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

expect fun sqliteTestDriver(): SqlDriver?

class RepositoryTest {
    @Test
    fun writesLocallyBeforeTheMockSendAndRetries() = runTest {
        val driver = sqliteTestDriver() ?: return@runTest
        val database = HabitDatabase(driver)
        val cache = SqlHabitCache(database, Dispatchers.Unconfined)
        val network = MockNetwork()
        val repository = DefaultHabitRepository(
            cache = cache,
            api = HabitApi(createMockClient(network, latencyMs = 0)),
            network = network,
            dispatcher = Dispatchers.Unconfined,
            retryDelayMs = 0,
            ids = { "local-1" },
        )
        network.offline = true
        try {
            repository.add("Read", "daily", 0L, 100, "USD")
        } catch (_: Exception) {
            // The row is already stored. The mock send is what failed.
        }
        val pending = cache.pending()
        assertEquals(1, pending.size)
        assertEquals(false, pending.single().synced)
        assertEquals("Read", cache.observe().first().single().name)

        network.offline = false
        repository.retry()
        assertTrue(cache.pending().isEmpty())
        assertTrue(cache.observe().first().single().synced)
        driver.close()
    }

    @Test
    fun refreshStoresTheFixture() = runTest {
        val driver = sqliteTestDriver() ?: return@runTest
        val cache = SqlHabitCache(HabitDatabase(driver), Dispatchers.Unconfined)
        val network = MockNetwork()
        val repository = DefaultHabitRepository(
            cache = cache,
            api = HabitApi(createMockClient(network, latencyMs = 0)),
            network = network,
            dispatcher = Dispatchers.Unconfined,
            retryDelayMs = 0,
        )
        repository.refresh()
        assertTrue(cache.observe().first().size >= 2)
        driver.close()
    }
}

class RefreshKeepsLocalRowsTest {
    @Test
    fun aFailedOutboxWriteDoesNotLeaveAnUnsendableHabit() = runTest {
        val driver = sqliteTestDriver() ?: return@runTest
        val cache = SqlHabitCache(HabitDatabase(driver), Dispatchers.Unconfined)
        val network = MockNetwork()
        val repository = DefaultHabitRepository(
            cache = cache,
            api = HabitApi(createMockClient(network, latencyMs = 0)),
            network = network,
            dispatcher = Dispatchers.Unconfined,
        )
        // Stands in for the app dying between the two writes.
        driver.execute(null, "CREATE TRIGGER stop BEFORE INSERT ON outbox BEGIN SELECT RAISE(ABORT, 'stop'); END", 0)
        runCatching { repository.add("Read", "daily", null, 0, "USD") }
        assertTrue(cache.pending().isEmpty(), "habit saved without an outbox row")
        driver.close()
    }


    @Test
    fun addedHabitsSurviveRefresh() = runTest {
        val driver = sqliteTestDriver() ?: return@runTest
        val network = MockNetwork()
        var next = 0
        val repository = DefaultHabitRepository(
            cache = SqlHabitCache(HabitDatabase(driver), Dispatchers.Unconfined),
            api = HabitApi(createMockClient(network, latencyMs = 0)),
            network = network,
            dispatcher = Dispatchers.Unconfined,
            retryDelayMs = 0,
            ids = { "local-${next++}" },
        )
        repository.add("Sent", "daily", null, 0, "USD")
        network.offline = true
        runCatching { repository.add("Unsent", "daily", null, 0, "USD") }
        network.offline = false
        repository.refresh()
        val names = repository.observe().first().map { it.name }
        assertTrue("Sent" in names && "Unsent" in names, "lost a local habit: $names")
        driver.close()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class StateHolderTest {
    @Test
    fun contentEmptyAndError() = runTest {
        val fake = FakeRepository()
        val holder = HabitStateHolder(fake, this)
        fake.habits += Habit("1", "Read", "daily", null, 0, "USD", synced = true)
        holder.refresh()
        advanceUntilIdle()
        assertIs<HabitListState.Content>(holder.state.value)

        fake.habits.clear()
        holder.refresh()
        advanceUntilIdle()
        assertIs<HabitListState.Empty>(holder.state.value)

        fake.fail = true
        holder.refresh()
        advanceUntilIdle()
        assertIs<HabitListState.Error>(holder.state.value)
        holder.dispose()
    }

    @Test
    fun failedRefreshStillShowsCachedHabits() = runTest {
        val fake = FakeRepository()
        val holder = HabitStateHolder(fake, this)
        fake.habits += Habit("1", "Read", "daily", null, 0, "USD", synced = true)
        holder.refresh()
        advanceUntilIdle()
        fake.fail = true
        holder.refresh()
        advanceUntilIdle()
        assertIs<HabitListState.Content>(holder.state.value)
        holder.dispose()
    }
}

class FormatTest {
    @Test
    fun moneyAndReminderFollowTheLocale() {
        assertEquals("$1.50", formatMoney(150, "USD", "en-US"))
        assertEquals("1,50 €", formatMoney(150, "EUR", "de-DE"))
        assertEquals("-$1.50", formatMoney(-150, "USD", "en-US"))
        assertEquals("01/01/1970, 12:00 AM", formatReminder(0, "en-US"))
        assertEquals("01.01.1970, 00:00", formatReminder(0, "de-DE"))
    }

    @Test
    fun arabicAndHebrewMirrorExceptTheLogo() {
        assertEquals("rtl", layoutDirectionFor("ar"))
        assertEquals("rtl", layoutDirectionFor("he-IL"))
        assertEquals("ltr", layoutDirectionFor("en-US"))
        assertEquals("ltr", layoutDirectionFor("ar", forceLtr = true))
    }

    @Test
    fun sha256OfAbc() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            signPayload("abc".encodeToByteArray()),
        )
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            portableSha256("abc".encodeToByteArray()),
        )
    }
}

private class FakeRepository : HabitRepository {
    val habits = mutableListOf<Habit>()
    var fail = false
    private val flow = MutableStateFlow<List<Habit>>(emptyList())

    override fun observe() = flow
    override fun observeCheckIns(habitId: String) = MutableStateFlow<List<CheckIn>>(emptyList())
    override suspend fun refresh() {
        if (fail) throw IllegalStateException("offline")
        flow.value = habits.toList()
    }
    override suspend fun add(name: String, cadence: String, reminderEpochMillis: Long?, pledgeMinor: Long, currencyCode: String) = Unit
    override suspend fun checkIn(habitId: String) = Unit
    override suspend fun retry() = Unit
    override fun setOffline(offline: Boolean) = Unit
    override fun isOffline() = false
}
