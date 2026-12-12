package com.pokecollector.app.domain.model

/**
 * Only values for the same exact printing and physical condition may affect
 * the collection estimate. Unknown condition never inherits a Near Mint quote.
 */
data class ConditionPriceKey(
    val printingId: String,
    val condition: CardCondition?
)

object MarketValueCalculator {
    fun latestExactPrices(
        copies: List<CollectionCopy>,
        observations: List<MarketPriceObservation>,
        currencyCode: String = "EUR"
    ): Map<ConditionPriceKey, MarketPriceObservation> {
        require(currencyCode.matches(Regex("[A-Z]{3}")))
        val ownedKeys = copies.map { ConditionPriceKey(it.printingId, it.condition) }.toSet()
        return observations.asSequence()
            .filter { it.currencyCode == currencyCode }
            .filter { it.basis == "ASKING" && it.variant == "MARKET" }
            .filter { ConditionPriceKey(it.printingId, it.condition) in ownedKeys }
            .groupBy { ConditionPriceKey(it.printingId, it.condition) }
            .mapNotNull { (key, rows) -> rows.maxByOrNull { it.observedAtEpochMillis }?.let { key to it } }
            .toMap()
    }

    fun estimatedTotal(
        copies: List<CollectionCopy>,
        latestPrices: Map<ConditionPriceKey, MarketPriceObservation>
    ): Double {
        return copies.sumOf { copy ->
            val key = ConditionPriceKey(copy.printingId, copy.condition)
            (latestPrices[key]?.amount ?: 0.0) * copy.quantity
        }
    }

    fun unvaluedQuantity(
        copies: List<CollectionCopy>,
        latestPrices: Map<ConditionPriceKey, MarketPriceObservation>
    ): Int = copies.filter {
        ConditionPriceKey(it.printingId, it.condition) !in latestPrices
    }.sumOf { it.quantity }
}
