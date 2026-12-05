package com.example.habittracker.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.habittracker.fees.Currency
import com.example.habittracker.fees.FeeCalculator
import com.example.habittracker.fees.Money
import com.example.habittracker.fees.RateTable
import com.example.habittracker.isHighContrastEnabled
import com.example.habittracker.model.Habit
import habittracker.shared.generated.resources.Res
import habittracker.shared.generated.resources.add_habit
import habittracker.shared.generated.resources.app_title
import habittracker.shared.generated.resources.back
import habittracker.shared.generated.resources.cadence
import habittracker.shared.generated.resources.check_in
import habittracker.shared.generated.resources.converted
import habittracker.shared.generated.resources.daily
import habittracker.shared.generated.resources.empty_habits
import habittracker.shared.generated.resources.fee
import habittracker.shared.generated.resources.history
import habittracker.shared.generated.resources.language
import habittracker.shared.generated.resources.loading
import habittracker.shared.generated.resources.logo
import habittracker.shared.generated.resources.name_label
import habittracker.shared.generated.resources.no_rate
import habittracker.shared.generated.resources.offline_error
import habittracker.shared.generated.resources.offline_switch
import habittracker.shared.generated.resources.platform_label
import habittracker.shared.generated.resources.pledge
import habittracker.shared.generated.resources.retry
import habittracker.shared.generated.resources.sample_reminder
import habittracker.shared.generated.resources.save
import habittracker.shared.generated.resources.settings
import habittracker.shared.generated.resources.theme
import habittracker.shared.generated.resources.unlock
import habittracker.shared.generated.resources.weekdays
import habittracker.shared.generated.resources.weekly
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val currencies = listOf("USD", "EUR", "GBP", "INR", "JPY")

@Composable
@Preview
fun HabitScreenPreview() {
    HabitScreen(
        state = HabitListState.Content(
            listOf(Habit("1", "Read", "daily", 0L, 150, "USD", synced = true)),
        ),
        language = "en",
        dark = false,
        offline = false,
        platformLine = "Preview",
        osName = "Test",
        engineName = "Mock",
        keyBytes = 32,
        onLanguage = {},
        onDark = {},
        onOffline = {},
        onRetry = {},
        onAdd = { _, _, _, _, _ -> },
        onCheckIn = {},
        onUnlock = { true },
    )
}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HabitScreen(
    state: HabitListState,
    language: String,
    dark: Boolean,
    offline: Boolean,
    platformLine: String,
    osName: String,
    engineName: String,
    keyBytes: Int,
    onLanguage: (String) -> Unit,
    onDark: (Boolean) -> Unit,
    onOffline: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onAdd: (String, String, Long?, Long, String) -> Unit,
    onCheckIn: (String) -> Unit,
    onUnlock: suspend () -> Boolean,
    onUnsavedChange: (Boolean) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var unlocked by remember { mutableStateOf(false) }
    val backStack = rememberNavBackStack(routeConfiguration, Route.Habits)
    var name by rememberSaveable { mutableStateOf("") }
    var cadence by rememberSaveable { mutableStateOf("daily") }
    var pledgeText by rememberSaveable { mutableStateOf("150") }
    var currency by rememberSaveable { mutableStateOf("USD") }
    // Derived from the draft and reported upwards, for hosts that warn before closing.
    val unsaved = name.isNotBlank()
    LaunchedEffect(unsaved) { onUnsavedChange(unsaved) }
    val direction = if (layoutDirectionFor(language) == "rtl") LayoutDirection.Rtl else LayoutDirection.Ltr
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val colors = if (isHighContrastEnabled()) {
        base.copy(
            primary = if (dark) Color.White else Color.Black,
            onPrimary = if (dark) Color.Black else Color.White,
        )
    } else {
        base
    }
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            if (!unlocked) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(Res.string.app_title), style = MaterialTheme.typography.headlineMedium)
                    Button(
                        onClick = { scope.launch { unlocked = onUnlock() } },
                        modifier = Modifier.padding(top = 16.dp),
                    ) {
                        Text(stringResource(Res.string.unlock))
                    }
                }
            } else BoxWithConstraints(Modifier.fillMaxSize()) {
                val windowSize = WindowSizeClass.calculateFromSize(DpSize(maxWidth, maxHeight))
                val wide = windowSize.widthSizeClass != WindowWidthSizeClass.Compact
                currentWindowAdaptiveInfoV2()
                // Screens are drawn by NavDisplay later than this function, so they read these as state.
                val currentState by rememberUpdatedState(state)
                val currentWide by rememberUpdatedState(wide)
                val currentLanguage by rememberUpdatedState(language)
                val currentDark by rememberUpdatedState(dark)
                val currentOffline by rememberUpdatedState(offline)
                val current = backStack.lastOrNull()
                val habitList: @Composable (Modifier) -> Unit = { modifier ->
                    HabitList(
                        state = currentState,
                        onRetry = onRetry,
                        onOpen = { habit -> backStack.open(Route.Detail(habit.id)) },
                        modifier = modifier,
                    )
                }
                val addPane: @Composable () -> Unit = {
                    AddPane(
                        name, cadence, pledgeText, currency, currentLanguage,
                        onName = { name = it },
                        onCadence = { cadence = it },
                        onPledge = { pledgeText = it.filter { ch -> ch == '-' || ch.isDigit() } },
                        onCurrency = { currency = it },
                        onSave = {
                            val pledge = pledgeText.toLongOrNull() ?: 0L
                            onAdd(name, cadence, 0L, pledge, currency)
                            name = ""
                            backStack.open(Route.Habits)
                        },
                    )
                }
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = current == Route.Habits || current is Route.Detail,
                                onClick = { backStack.open(Route.Habits) },
                                icon = { Text("•") },
                                label = { Text(stringResource(Res.string.app_title)) },
                            )
                            NavigationBarItem(
                                selected = current == Route.Add,
                                onClick = { backStack.open(Route.Add) },
                                icon = { Text("+") },
                                label = { Text(stringResource(Res.string.add_habit)) },
                            )
                            NavigationBarItem(
                                selected = current == Route.Settings,
                                onClick = { backStack.open(Route.Settings) },
                                icon = { Text("*") },
                                label = { Text(stringResource(Res.string.settings)) },
                            )
                        }
                    },
                ) { padding ->
                    Row(Modifier.fillMaxSize().padding(padding)) {
                        // A wide window keeps the list on the left and navigates in the right half.
                        if (wide) habitList(Modifier.weight(1f).fillMaxHeight())
                        NavDisplay(
                            backStack = backStack,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onBack = { backStack.removeLastOrNull() },
                            entryProvider = entryProvider {
                                entry<Route.Habits> {
                                    if (currentWide) addPane() else habitList(Modifier.fillMaxSize())
                                }
                                entry<Route.Add> { addPane() }
                                entry<Route.Settings> {
                                    SettingsPane(
                                        currentLanguage, currentDark, currentOffline, platformLine, osName,
                                        engineName, keyBytes, onLanguage, onDark, onOffline, onRetry,
                                    )
                                }
                                entry<Route.Detail> { route ->
                                    DetailPane(
                                        habit = (currentState as? HabitListState.Content)?.habits
                                            ?.find { it.id == route.habitId },
                                        language = currentLanguage,
                                        onBack = { backStack.removeLastOrNull() },
                                        onCheckIn = { habit -> onCheckIn(habit.id) },
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitList(
    state: HabitListState,
    onRetry: () -> Unit,
    onOpen: (Habit) -> Unit,
    modifier: Modifier,
) {
    val listState = rememberLazyListState()
    Box(modifier) {
        when (state) {
            HabitListState.Loading -> Text(
                stringResource(Res.string.loading),
                modifier = Modifier.padding(16.dp),
            )
            HabitListState.Empty -> Text(
                stringResource(Res.string.empty_habits),
                modifier = Modifier.padding(16.dp),
            )
            is HabitListState.Error -> Column(Modifier.padding(16.dp)) {
                Text(stringResource(Res.string.offline_error))
                Text(state.message)
                Button(onClick = onRetry) { Text(stringResource(Res.string.retry)) }
            }
            is HabitListState.Content -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                items(state.habits, key = { it.id }) { habit ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onOpen(habit) }
                            .padding(16.dp)
                            .semantics { contentDescription = habit.name },
                    ) {
                        Text(habit.name, style = MaterialTheme.typography.titleMedium)
                        Text("${habit.cadence} · ${habit.currencyCode}")
                    }
                }
            }
        }
        DesktopListScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddPane(
    name: String,
    cadence: String,
    pledgeText: String,
    currency: String,
    language: String,
    onName: (String) -> Unit,
    onCadence: (String) -> Unit,
    onPledge: (String) -> Unit,
    onCurrency: (String) -> Unit,
    onSave: () -> Unit,
) {
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.verticalScroll(scroll).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.add_habit), style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = name,
                onValueChange = onName,
                label = { Text(stringResource(Res.string.name_label)) },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            )
            Text(stringResource(Res.string.cadence))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("daily" to Res.string.daily, "weekly" to Res.string.weekly, "weekdays" to Res.string.weekdays)
                    .forEach { (value, label) ->
                        Button(onClick = { onCadence(value) }) { Text(stringResource(label)) }
                    }
            }
            Text(cadence)
            OutlinedTextField(
                value = pledgeText,
                onValueChange = onPledge,
                label = { Text(stringResource(Res.string.pledge)) },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                currencies.forEach { code ->
                    Button(onClick = { onCurrency(code) }) { Text(code) }
                }
            }
            FeeCard(pledgeText, currency, language)
            Button(onClick = onSave, enabled = name.isNotBlank()) { Text(stringResource(Res.string.save)) }
        }
        DesktopScrollScrollbar(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

@Composable
private fun FeeCard(pledgeText: String, currency: String, language: String) {
    val minor = pledgeText.toLongOrNull() ?: 0L
    val money = Money(minor)
    val fee = FeeCalculator.fee(money)
    val other = if (currency == "EUR") "USD" else "EUR"
    val converted = try {
        formatMoney(
            RateTable.convert(money, Currency(currency), Currency(other)).minorUnits,
            other,
            language,
        )
    } catch (_: IllegalArgumentException) {
        stringResource(Res.string.no_rate)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(12.dp),
    ) {
        Text("${stringResource(Res.string.fee)} ${formatMoney(fee.minorUnits, currency, language)}")
        Text("${stringResource(Res.string.converted)} $converted")
    }
}

@Composable
private fun DetailPane(
    habit: Habit?,
    language: String,
    onBack: () -> Unit,
    onCheckIn: (Habit) -> Unit,
) {
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.verticalScroll(scroll).padding(16.dp)) {
            Button(onClick = onBack) { Text(stringResource(Res.string.back)) }
            if (habit == null) {
                Text(stringResource(Res.string.empty_habits))
            } else {
                Text(habit.name, style = MaterialTheme.typography.headlineSmall)
                habit.reminderEpochMillis?.let { Text(formatReminder(it, language)) }
                Text(formatMoney(habit.pledgeMinor, habit.currencyCode, language))
                Button(onClick = { onCheckIn(habit) }) { Text(stringResource(Res.string.check_in)) }
                Text(stringResource(Res.string.history))
                CheckInHistory(habit.id)
            }
        }
        DesktopScrollScrollbar(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

@Composable
private fun CheckInHistory(habitId: String) {
    val rows = remember(habitId) { emptyList<String>() }
    if (rows.isEmpty()) {
        Text("—")
    } else {
        LazyColumn { items(rows) { Text(it) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsPane(
    language: String,
    dark: Boolean,
    offline: Boolean,
    platformLine: String,
    osName: String,
    engineName: String,
    keyBytes: Int,
    onLanguage: (String) -> Unit,
    onDark: (Boolean) -> Unit,
    onOffline: (Boolean) -> Unit,
    onRetry: () -> Unit,
) {
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.verticalScroll(scroll).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.settings), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(Res.string.language))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("en", "de", "ar", "zh", "sr").forEach { tag ->
                    Button(onClick = { onLanguage(tag) }) { Text(tag) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = dark, onCheckedChange = onDark)
                Text(stringResource(Res.string.theme))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = offline, onCheckedChange = onOffline)
                Text(stringResource(Res.string.offline_switch))
            }
            Button(onClick = onRetry) { Text(stringResource(Res.string.retry)) }
            Text("${stringResource(Res.string.sample_reminder)} ${formatReminder(0L, language)}")
            Text("${stringResource(Res.string.platform_label)} $platformLine")
            Text(osName)
            Text(engineName)
            Text("key bytes: $keyBytes")
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Image(
                    painter = painterResource(Res.drawable.logo),
                    contentDescription = stringResource(Res.string.app_title),
                )
            }
        }
        DesktopScrollScrollbar(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}
