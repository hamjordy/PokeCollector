package com.pokecollector.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogPrintingVariantsTest {
    @Test
    fun parsesNormalHoloAndReverseAsSeparateFinishes() {
        val variants = CatalogPrintingVariants.parse(
            """{"normal":true,"holo":true,"reverse":true}"""
        )

        assertEquals(
            setOf(CardFinish.NON_HOLO, CardFinish.HOLO, CardFinish.REVERSE_HOLO),
            variants.map { it.finish }.toSet()
        )
        assertEquals(3, variants.size)
        assertTrue(variants.all { it.edition == CardEdition.UNKNOWN })
    }

    @Test
    fun retainsFirstEditionAndPromoFlagsWithoutInventingTheirPairing() {
        val variants = CatalogPrintingVariants.parse(
            """{"normal":true,"holo":true,"firstEdition":true,"wPromo":true}"""
        )

        assertEquals(2, variants.size)
        assertTrue(variants.all { it.edition == CardEdition.UNKNOWN })
        assertTrue(variants.all { it.label.contains("1st Edition gemeld") })
        assertTrue(variants.all { it.label.contains("W-Promo gemeld") })
        assertTrue(variants.any { it.finish == CardFinish.NON_HOLO })
        assertTrue(variants.any { it.finish == CardFinish.HOLO })
    }

    @Test
    fun doesNotInventUnlimitedOrFirstEditionAsExactPrinting() {
        val variants = CatalogPrintingVariants.parse(
            """{"holo":true,"firstEdition":true}"""
        )

        assertEquals(CardEdition.UNKNOWN, variants.single().edition)
        assertTrue(variants.single().label.contains("1st Edition gemeld"))
    }

    @Test
    fun missingOrInvalidVariantDataRemainsUnknown() {
        assertEquals(
            CardFinish.UNKNOWN,
            CatalogPrintingVariants.parse(null).single().finish
        )
        assertEquals(
            CardFinish.UNKNOWN,
            CatalogPrintingVariants.parse("not-json").single().finish
        )
    }

    @Test
    fun variantIdentityIsUniqueForDifferentFinishes() {
        val variants = CatalogPrintingVariants.parse(
            """{"normal":true,"holo":true}"""
        )

        assertEquals(variants.size, variants.map { it.identity }.distinct().size)
    }
}
