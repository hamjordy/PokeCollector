package com.pokecollector.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CollectionCalculatorTest {
    @Test
    fun overviewCountsQuantitiesAndDistinctPrintings() {
        val copies = listOf(
            CollectionCopy("copy-1", "printing-a", quantity = 2, isFavorite = true),
            CollectionCopy("copy-2", "printing-a", quantity = 1, isFavorite = true),
            CollectionCopy("copy-3", "printing-b", quantity = 1)
        )

        val result = CollectionCalculator.overview(copies, emptyList(), emptyList())

        assertEquals(4, result.totalCards)
        assertEquals(2, result.uniquePrintings)
        assertEquals(1, result.favoritePrintings)
        assertNull(result.estimatedMarketValue)
    }

    @Test
    fun usesLatestMatchingCurrencyPriceAndMultipliesByQuantity() {
        val copies = listOf(
            CollectionCopy("copy-1", "printing-a", quantity = 2),
            CollectionCopy("copy-2", "printing-b", quantity = 1)
        )
        val prices = listOf(
            MarketPriceObservation("printing-a", 5.0, "EUR", "source", 100),
            MarketPriceObservation("printing-a", 7.5, "EUR", "source", 200),
            MarketPriceObservation("printing-b", 3.0, "EUR", "source", 150),
            MarketPriceObservation("printing-a", 99.0, "USD", "source", 300)
        )

        val result = CollectionCalculator.overview(copies, emptyList(), prices)

        assertEquals(18.0, result.estimatedMarketValue!!, 0.001)
    }

    @Test
    fun realizedSalesDoNotReplaceAskingPricesInCollectionValue() {
        val copies = listOf(CollectionCopy("copy-1", "printing-a", quantity = 2))
        val prices = listOf(
            MarketPriceObservation("printing-a", 8.0, "EUR", "market", 100, basis = "ASKING"),
            MarketPriceObservation("printing-a", 25.0, "EUR", "sold-listing", 200, basis = "SOLD")
        )

        val result = CollectionCalculator.overview(copies, emptyList(), prices)

        assertEquals(16.0, result.estimatedMarketValue!!, 0.001)
    }

    @Test
    fun includesWishlistCount() {
        val wishlist = listOf(WishlistEntry("printing-a"), WishlistEntry("printing-b", WishlistPriority.HIGH))
        val result = CollectionCalculator.overview(emptyList(), wishlist, emptyList())
        assertEquals(2, result.wishlistEntries)
    }
}
