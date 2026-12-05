package com.example.habittracker

import androidx.navigation3.runtime.NavKey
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
import com.example.habittracker.ui.HabitViewModel
import com.example.habittracker.ui.Route
import com.example.habittracker.ui.open
import com.example.habittracker.ui.formatMoney
import com.example.habittracker.ui.formatReminder
import com.example.habittracker.ui.layoutDirectionFor
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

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
class HabitViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val fake = FakeRepository()
    private val read = Habit("1", "Read", "daily", null, 0, "USD", synced = true)

    @BeforeTest
    fun useTestMain() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun restoreMain() = Dispatchers.resetMain()

    // state only runs while something collects it, as the screen does.
    private fun TestScope.viewModel() = HabitViewModel(fake).also { vm ->
        backgroundScope.launch { vm.state.collect {} }
    }

    @Test
    fun contentEmptyAndError() = runTest(dispatcher) {
        fake.habits += read
        val vm = viewModel()
        assertIs<HabitListState.Content>(vm.state.value.habits)

        fake.habits.clear()
        vm.refresh()
        assertIs<HabitListState.Empty>(vm.state.value.habits)

        fake.fail = true
        vm.refresh()
        assertIs<HabitListState.Error>(vm.state.value.habits)
    }

    @Test
    fun failedRefreshStillShowsCachedHabits() = runTest(dispatcher) {
        fake.habits += read
        val vm = viewModel()
        fake.fail = true
        vm.refresh()
        assertIs<HabitListState.Content>(vm.state.value.habits)
    }

    @Test
    fun cachedHabitsShowWhileTheDownloadIsRunning() = runTest(dispatcher) {
        fake.flow.value = listOf(read)
        fake.gate = CompletableDeferred()
        val vm = viewModel()
        assertIs<HabitListState.Content>(vm.state.value.habits)
    }

    @Test
    fun theOfflineSwitchIsPartOfTheState() = runTest(dispatcher) {
        val vm = viewModel()
        vm.setOffline(true)
        assertTrue(vm.state.value.offline)
    }
}

class RoutesTest {
    @Test
    fun theListStaysUnderAtMostOneScreen() {
        val stack = mutableListOf<NavKey>(Route.Habits)
        stack.open(Route.Add)
        stack.open(Route.Detail("1"))
        assertEquals(listOf<NavKey>(Route.Habits, Route.Detail("1")), stack)
        stack.open(Route.Habits)
        assertEquals(listOf<NavKey>(Route.Habits), stack)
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
    val flow = MutableStateFlow<List<Habit>>(emptyList())
    var gate: CompletableDeferred<Unit>? = null

    override fun observe() = flow
    override fun observeCheckIns(habitId: String) = MutableStateFlow<List<CheckIn>>(emptyList())
    override suspend fun refresh() {
        gate?.await()
        if (fail) throw IllegalStateException("offline")
        flow.value = habits.toList()
    }
    override suspend fun add(name: String, cadence: String, reminderEpochMillis: Long?, pledgeMinor: Long, currencyCode: String) = Unit
    override suspend fun checkIn(habitId: String) = Unit
    override suspend fun retry() = Unit
    override fun setOffline(offline: Boolean) = Unit
    override fun isOffline() = false
}
