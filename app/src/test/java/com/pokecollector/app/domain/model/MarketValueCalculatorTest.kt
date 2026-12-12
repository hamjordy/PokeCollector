package com.pokecollector.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketValueCalculatorTest {
    private val copy = CollectionCopy(
        copyId = "copy-1",
        printingId = "printing-1",
        condition = CardCondition.NEAR_MINT,
        quantity = 2
    )

    private fun price(
        amount: Double,
        condition: CardCondition? = CardCondition.NEAR_MINT,
        timestamp: Long = 100L,
        currency: String = "EUR",
        basis: String = "ASKING"
    ) = MarketPriceObservation(
        printingId = "printing-1",
        amount = amount,
        currencyCode = currency,
        source = "manual",
        observedAtEpochMillis = timestamp,
        condition = condition,
        basis = basis
    )

    @Test
    fun usesNewestExactConditionPriceAndQuantity() {
        val latest = MarketValueCalculator.latestExactPrices(
            listOf(copy),
            listOf(price(10.0), price(12.0, timestamp = 200L), price(99.0, CardCondition.MINT))
        )
        assertEquals(12.0, latest[ConditionPriceKey("printing-1", CardCondition.NEAR_MINT)]?.amount ?: 0.0, 0.0)
        assertEquals(24.0, MarketValueCalculator.estimatedTotal(listOf(copy), latest), 0.0)
    }

    @Test
    fun doesNotUsePriceFromDifferentOrUnknownCondition() {
        val latest = MarketValueCalculator.latestExactPrices(
            listOf(copy),
            listOf(price(15.0, CardCondition.MINT), price(20.0, null))
        )
        assertTrue(latest.isEmpty())
        assertEquals(2, MarketValueCalculator.unvaluedQuantity(listOf(copy), latest))
    }

    @Test
    fun ignoresNonAskingAndNonEurObservations() {
        val latest = MarketValueCalculator.latestExactPrices(
            listOf(copy),
            listOf(price(5.0, currency = "USD"), price(8.0, basis = "SOLD"))
        )
        assertFalse(latest.containsKey(ConditionPriceKey("printing-1", CardCondition.NEAR_MINT)))
    }
}
