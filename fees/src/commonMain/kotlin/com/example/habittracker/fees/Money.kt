package com.example.habittracker.fees

import kotlin.jvm.JvmInline

/**
 * Whole currency units are never stored. [minorUnits] is cents, paise, or the
 * sandbox equivalent. A [Long] cannot invent a fraction the way [Double] can.
 */
@JvmInline
public value class Money(public val minorUnits: Long)

/** ISO-like code. This sandbox treats every code as 2-decimal minor units. */
@JvmInline
public value class Currency(public val code: String) {
    init {
        require(code.length == 3) { "Currency code must be 3 letters." }
    }
}
