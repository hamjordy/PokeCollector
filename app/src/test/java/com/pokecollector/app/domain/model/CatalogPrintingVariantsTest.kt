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
    }

    @Test
    fun keepsFirstEditionAndPromoFlagsAsSeparateVariantMetadata() {
        val variants = CatalogPrintingVariants.parse(
            """{"normal":true,"holo":true,"firstEdition":true,"wPromo":true}"""
        )

        assertEquals(2, variants.size)
        assertTrue(variants.all { it.edition == CardEdition.FIRST_EDITION })
        assertTrue(variants.all { it.label.contains("W-Promo") })
    }

    @Test
    fun doesNotInventUnlimitedWhenFirstEditionFlagIsAbsent() {
        val variants = CatalogPrintingVariants.parse("""{"holo":true}""")

        assertEquals(CardEdition.UNKNOWN, variants.single().edition)
        assertEquals(CardFinish.HOLO, variants.single().finish)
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
