package com.pokecollector.app.domain.model

/**
 * Provider quote candidate before it is allowed to affect a collection valuation.
 * Every identity field must match; missing or approximate metadata is not accepted.
 */
data class ProviderPriceCandidate(
    val provider: String,
    val providerCardId: String,
    val setId: String,
    val collectorNumber: String,
    val language: CardLanguage,
    val finish: CardFinish,
    val edition: CardEdition,
    val amount: Double,
    val currencyCode: String,
    val source: String,
    val observedAtEpochMillis: Long,
    val basis: String,
    val printingVariant: String? = null
) {
    init {
        require(provider.isNotBlank())
        require(providerCardId.isNotBlank())
        require(setId.isNotBlank())
        require(collectorNumber.isNotBlank())
        require(amount.isFinite() && amount >= 0.0)
        require(currencyCode.matches(Regex("[A-Z]{3}")))
        require(source.isNotBlank())
        require(observedAtEpochMillis >= 0L)
        require(basis.isNotBlank())
    }
}

object ExactPriceMatcher {
    /**
     * Returns a quote only when provider ID and all known printing identity
     * dimensions match. It deliberately refuses language/finish/edition fallback.
     */
    fun findExact(
        printing: CardPrinting,
        provider: String,
        candidates: List<ProviderPriceCandidate>,
        currencyCode: String = "EUR"
    ): ProviderPriceCandidate? {
        require(currencyCode.matches(Regex("[A-Z]{3}")))
        val expectedProviderId = printing.sourceIds[provider] ?: return null
        return candidates
            .asSequence()
            .filter { it.provider == provider }
            .filter { it.currencyCode == currencyCode }
            .filter { it.providerCardId == expectedProviderId }
            .filter { it.setId == printing.setId }
            .filter { it.collectorNumber == printing.collectorNumber }
            .filter { it.language == printing.language }
            .filter { it.finish == printing.finish }
            .filter { it.edition == printing.edition }
            .filter { it.printingVariant == printing.printingVariant }
            .maxByOrNull { it.observedAtEpochMillis }
    }
}
