package com.example.habittracker.ui

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/** Every place the app can show. A route carries the arguments its screen needs. */
sealed interface Route : NavKey {
    @Serializable data object Habits : Route
    @Serializable data object Add : Route
    @Serializable data object Settings : Route
    @Serializable data class Detail(val habitId: String) : Route
}

// iOS and web cannot find serializers by reflection, so each route is registered for saving the back stack.
val routeConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Route.Habits::class, Route.Habits.serializer())
            subclass(Route.Add::class, Route.Add.serializer())
            subclass(Route.Settings::class, Route.Settings.serializer())
            subclass(Route.Detail::class, Route.Detail.serializer())
        }
    }
}

/** The list stays at the bottom and at most one screen sits on it, so Back always returns to the list. */
fun MutableList<NavKey>.open(route: Route) {
    while (size > 1) removeAt(lastIndex)
    if (route != Route.Habits) add(route)
}
