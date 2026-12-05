package com.example.habittracker.fees

public object FeeCalculator {
    private const val SCALE: Long = 1_000_000L
    private const val TWO_PERCENT: Long = 20_000L
    private const val ONE_AND_HALF_PERCENT: Long = 15_000L
    private const val ONE_PERCENT: Long = 10_000L

    /**
     * Tiered fee in the same currency.
     * Up to 1_000 minor units: 2%. Up to 10_000: 1.5%. Above that: 1%.
     * A negative amount is a refund of the same tier. Zero stays zero.
     *
     * ponytail: product of minor units and the rate must fit in a Long.
     * Split the multiply if amounts get near 2^63 / rate.
     */
    public fun fee(amount: Money): Money {
        val minor = amount.minorUnits
        if (minor == 0L) return Money(0)
        val rate = when (kotlin.math.abs(minor)) {
            in 0L..1_000L -> TWO_PERCENT
            in 1_001L..10_000L -> ONE_AND_HALF_PERCENT
            else -> ONE_PERCENT
        }
        return Money(multiplyHalfEven(minor, rate))
    }

    /**
     * [rateMicros] is the rate times 1_000_000. Half-even (banker's) rounding:
     * a remainder of exactly one half rounds to the even quotient.
     */
    public fun multiplyHalfEven(minorUnits: Long, rateMicros: Long): Long {
        if (minorUnits == Long.MIN_VALUE) error("Amount is too small to negate safely.")
        val negative = minorUnits < 0
        val product = kotlin.math.abs(minorUnits) * rateMicros
        val quotient = product / SCALE
        val remainder = product % SCALE
        val doubled = remainder * 2
        val roundUp = when {
            doubled > SCALE -> true
            doubled < SCALE -> false
            else -> quotient % 2L != 0L
        }
        val rounded = if (roundUp) quotient + 1 else quotient
        return if (negative) -rounded else rounded
    }
}
