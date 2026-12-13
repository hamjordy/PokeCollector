package com.pokecollector.app.domain.model

/**
 * Pure domain calculations; price observations are kept separate from card
 * identity so the UI can always show where and when a value was observed.
 */
data class MarketPriceObservation(
    val printingId: String,
    val amount: Double,
    val currencyCode: String,
    val source: String,
    val observedAtEpochMillis: Long,
    val condition: CardCondition? = null,
    val variant: String = "MARKET",
    val basis: String = "ASKING",
    val locale: String? = null,
    val printingVariant: String? = null,
    val sampleCount: Int? = null
) {
    init {
        require(printingId.isNotBlank())
        require(amount.isFinite() && amount >= 0.0)
        require(currencyCode.matches(Regex("[A-Z]{3}")))
        require(source.isNotBlank())
        require(observedAtEpochMillis >= 0L)
        require(variant.isNotBlank())
        require(basis.isNotBlank())
        require(sampleCount == null || sampleCount >= 0)
    }
}

object CollectionCalculator {
    fun overview(
        copies: List<CollectionCopy>,
        wishlist: List<WishlistEntry>,
        prices: List<MarketPriceObservation>,
        currencyCode: String = "EUR"
    ): CollectionOverview {
        require(currencyCode.matches(Regex("[A-Z]{3}")))

        // Collection valuation uses asking prices only. Realized sales remain
        // separate observations and must never silently inflate/replace asks.
        val matchingPrices = prices
            .filter { it.currencyCode == currencyCode && it.basis.equals("ASKING", ignoreCase = true) }
            .groupBy { it.printingId }
            .mapValues { (_, observations) ->
                observations.maxByOrNull { it.observedAtEpochMillis }!!.amount
            }

        val totalValue = copies.sumOf { copy ->
            (matchingPrices[copy.printingId] ?: 0.0) * copy.quantity
        }

        return CollectionOverview(
            totalCards = copies.sumOf { it.quantity },
            uniquePrintings = copies.map { it.printingId }.distinct().size,
            favoritePrintings = copies.filter { it.isFavorite }.map { it.printingId }.distinct().size,
            wishlistEntries = wishlist.size,
            estimatedMarketValue = if (matchingPrices.isEmpty()) null else totalValue,
            currencyCode = currencyCode
        )
    }
}
