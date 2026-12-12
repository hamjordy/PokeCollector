package com.pokecollector.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExactPriceMatcherTest {
    private val printing = CardPrinting(
        id = "local-1",
        cardName = "Example",
        setId = "set-1",
        setName = "Example Set",
        collectorNumber = "012/100",
        language = CardLanguage.ENGLISH,
        finish = CardFinish.HOLO,
        edition = CardEdition.UNLIMITED,
        sourceIds = mapOf("pokemontcgapi" to "provider-card-1")
    )

    private fun quote(
        language: CardLanguage = CardLanguage.ENGLISH,
        finish: CardFinish = CardFinish.HOLO,
        edition: CardEdition = CardEdition.UNLIMITED,
        timestamp: Long = 100L
    ) = ProviderPriceCandidate(
        provider = "pokemontcgapi",
        providerCardId = "provider-card-1",
        setId = "set-1",
        collectorNumber = "012/100",
        language = language,
        finish = finish,
        edition = edition,
        amount = 12.5,
        currencyCode = "EUR",
        source = "Example source",
        observedAtEpochMillis = timestamp,
        basis = "ASKING"
    )

    @Test
    fun acceptsExactPrintingAndChoosesNewestObservation() {
        val result = ExactPriceMatcher.findExact(printing, "pokemontcgapi", listOf(quote(), quote(timestamp = 200L)))
        assertEquals(200L, result?.observedAtEpochMillis)
    }

    @Test
    fun refusesDifferentLanguage() {
        assertNull(ExactPriceMatcher.findExact(printing, "pokemontcgapi", listOf(quote(language = CardLanguage.JAPANESE))))
    }

    @Test
    fun refusesDifferentFinishOrEdition() {
        assertNull(ExactPriceMatcher.findExact(printing, "pokemontcgapi", listOf(quote(finish = CardFinish.NON_HOLO))))
        assertNull(ExactPriceMatcher.findExact(printing, "pokemontcgapi", listOf(quote(edition = CardEdition.FIRST_EDITION))))
    }

    @Test
    fun refusesDifferentCurrencyAndAllowsRequestedCurrencyOnly() {
        val usd = quote().copy(currencyCode = "USD")
        assertNull(ExactPriceMatcher.findExact(printing, "pokemontcgapi", listOf(usd)))
        assertEquals("USD", ExactPriceMatcher.findExact(printing, "pokemontcgapi", listOf(usd), "USD")?.currencyCode)
    }

    @Test
    fun refusesDifferentPrintingVariant() {
        val promoPrinting = printing.copy(printingVariant = "W-Promo")
        assertNull(ExactPriceMatcher.findExact(promoPrinting, "pokemontcgapi", listOf(quote())))
        val exactPromoQuote = quote().copy(printingVariant = "W-Promo")
        assertEquals("W-Promo", ExactPriceMatcher.findExact(promoPrinting, "pokemontcgapi", listOf(exactPromoQuote))?.printingVariant)
    }

    @Test
    fun refusesQuoteWithoutProviderIdentity() {
        val withoutId = printing.copy(sourceIds = emptyMap())
        assertNull(ExactPriceMatcher.findExact(withoutId, "pokemontcgapi", listOf(quote())))
    }
}
