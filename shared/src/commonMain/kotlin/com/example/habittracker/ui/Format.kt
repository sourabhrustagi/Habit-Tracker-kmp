package com.example.habittracker.ui

import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

fun formatMoney(minor: Long, currencyCode: String, localeTag: String): String {
    val negative = minor < 0
    val abs = if (negative) -minor else minor
    val major = abs / 100
    val cents = (abs % 100).toString().padStart(2, '0')
    val german = localeTag.startsWith("de")
    val number = if (german) "$major,$cents" else "$major.$cents"
    val symbol = when (currencyCode) {
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "JPY" -> "¥"
        "INR" -> "₹"
        else -> currencyCode
    }
    val body = if (german) "$number $symbol" else "$symbol$number"
    return if (negative) "-$body" else body
}

fun formatReminder(epochMillis: Long, localeTag: String): String {
    val date = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.UTC)
    val day = date.day.toString().padStart(2, '0')
    val month = (date.month.ordinal + 1).toString().padStart(2, '0')
    val minute = date.minute.toString().padStart(2, '0')
    return if (localeTag.startsWith("de")) {
        val hour = date.hour.toString().padStart(2, '0')
        "$day.$month.${date.year}, $hour:$minute"
    } else {
        val hour12 = when (val hour = date.hour % 12) {
            0 -> 12
            else -> hour
        }
        val suffix = if (date.hour < 12) "AM" else "PM"
        "$month/$day/${date.year}, $hour12:$minute $suffix"
    }
}

/** "ltr" or "rtl". [forceLtr] keeps a logo from mirroring. */
fun layoutDirectionFor(languageTag: String, forceLtr: Boolean = false): String {
    if (forceLtr) return "ltr"
    val language = languageTag.substringBefore('-').substringBefore('_')
    return if (language == "ar" || language == "he") "rtl" else "ltr"
}
