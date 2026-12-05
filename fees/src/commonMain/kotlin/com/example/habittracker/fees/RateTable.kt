package com.example.habittracker.fees

/**
 * Mock rates only. Each value is quote-minor per one base-minor, times 1_000_000.
 * Every code uses 2 decimal places, including the sandbox JPY rate.
 */
public object RateTable {
    private val micros: Map<Pair<String, String>, Long> = mapOf(
        ("USD" to "EUR") to 920_000L,
        ("EUR" to "USD") to 1_086_957L,
        ("USD" to "GBP") to 780_000L,
        ("GBP" to "USD") to 1_282_051L,
        ("USD" to "INR") to 83_250_000L,
        ("INR" to "USD") to 12_012L,
        ("EUR" to "GBP") to 847_826L,
        ("USD" to "JPY") to 1_495_000L,
    )

    public fun pairCount(): Int = micros.size

    public fun convert(amount: Money, from: Currency, to: Currency): Money {
        if (from.code == to.code) return amount
        val rate = micros[from.code to to.code]
            ?: throw IllegalArgumentException("Unknown currency pair ${from.code}/${to.code}")
        return Money(FeeCalculator.multiplyHalfEven(amount.minorUnits, rate))
    }
}
