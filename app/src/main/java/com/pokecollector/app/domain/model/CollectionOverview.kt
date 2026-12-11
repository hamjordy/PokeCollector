package com.pokecollector.app.domain.model

/**
 * Aggregated collection figures. Card count includes physical quantity;
 * uniquePrintings counts distinct exact printings.
 */
data class CollectionOverview(
    val totalCards: Int,
    val uniquePrintings: Int,
    val favoritePrintings: Int,
    val wishlistEntries: Int,
    val estimatedMarketValue: Double? = null,
    val currencyCode: String = "EUR"
) {
    init {
        require(totalCards >= 0)
        require(uniquePrintings >= 0)
        require(favoritePrintings >= 0)
        require(wishlistEntries >= 0)
        require(estimatedMarketValue == null || estimatedMarketValue >= 0.0)
        require(currencyCode.matches(Regex("[A-Z]{3}")))
    }
}

data class WishlistEntry(
    val printingId: String,
    val priority: WishlistPriority = WishlistPriority.NORMAL,
    val targetQuantity: Int = 1,
    val notes: String? = null
) {
    init {
        require(printingId.isNotBlank())
        require(targetQuantity > 0)
    }
}

enum class WishlistPriority { LOW, NORMAL, HIGH }
