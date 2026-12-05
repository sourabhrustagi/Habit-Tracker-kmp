package com.example.habittracker.fees

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MoneyTest {
    @Test
    fun halfEvenRoundsTiesToEven() {
        assertEquals(0L, FeeCalculator.multiplyHalfEven(1, 500_000))
        assertEquals(2L, FeeCalculator.multiplyHalfEven(3, 500_000))
        assertEquals(1L, FeeCalculator.multiplyHalfEven(2, 500_000))
    }

    @Test
    fun zeroStaysZero() {
        assertEquals(Money(0), FeeCalculator.fee(Money(0)))
        assertEquals(Money(0), RateTable.convert(Money(0), Currency("USD"), Currency("EUR")))
    }

    @Test
    fun negativeAmountKeepsItsSign() {
        assertEquals(Money(-2), FeeCalculator.fee(Money(-100)))
        assertEquals(Money(-138), RateTable.convert(Money(-150), Currency("USD"), Currency("EUR")))
    }

    @Test
    fun tiersAndKnownPairs() {
        assertTrue(RateTable.pairCount() >= 5)
        assertEquals(Money(20), FeeCalculator.fee(Money(1_000)))
        assertEquals(Money(30), FeeCalculator.fee(Money(2_000)))
        assertEquals(Money(200), FeeCalculator.fee(Money(20_000)))
        assertEquals(Money(92), RateTable.convert(Money(100), Currency("USD"), Currency("EUR")))
        assertEquals(Money(100), RateTable.convert(Money(100), Currency("USD"), Currency("USD")))
    }

    @Test
    fun unknownPairFails() {
        assertFailsWith<IllegalArgumentException> {
            RateTable.convert(Money(100), Currency("USD"), Currency("CHF"))
        }
    }
}
