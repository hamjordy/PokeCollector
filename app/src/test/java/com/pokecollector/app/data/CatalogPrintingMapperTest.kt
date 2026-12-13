package com.pokecollector.app.data

import com.pokecollector.app.data.local.CatalogCardEntity
import com.pokecollector.app.data.local.CatalogSetEntity
import com.pokecollector.app.domain.model.CardEdition
import com.pokecollector.app.domain.model.CardFinish
import com.pokecollector.app.domain.model.CardLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogPrintingMapperTest {
    private fun card(language: String = "en", variants: String? = """{"normal":true,"holo":true,"reverse":true}""") =
        CatalogCardEntity(
            languageCode = language,
            cardId = "base1-4",
            setId = "base1",
            localId = "4",
            name = "Charizard",
            imageUrl = null,
            rarity = "Rare Holo",
            variantsJson = variants
        )

    private fun set(language: String = "en") = CatalogSetEntity(
        languageCode = language,
        setId = "base1",
        name = "Base",
        officialCardCount = 102,
        totalCardCount = 102,
        releaseDate = "1999/01/09"
    )

    @Test
    fun createsSeparatePrintingForEachReportedFinish() {
        val printings = CatalogPrintingMapper.toPrintings(card(), set())

        assertEquals(3, printings.size)
        assertEquals(
            setOf(CardFinish.NON_HOLO, CardFinish.HOLO, CardFinish.REVERSE_HOLO),
            printings.map { it.finish }.toSet()
        )
        assertEquals(3, printings.map { it.id }.distinct().size)
    }

    @Test
    fun preservesLanguageAsPartOfPrintingIdentity() {
        val english = CatalogPrintingMapper.toPrintings(
            card("en", """{"normal":true}"""),
            set("en")
        ).single()
        val japanese = CatalogPrintingMapper.toPrintings(
            card("ja", """{"holo":true}"""),
            set("ja")
        ).single()

        assertEquals(CardLanguage.ENGLISH, english.language)
        assertEquals(CardLanguage.JAPANESE, japanese.language)
        assertNotEquals(english.id, japanese.id)
    }

    @Test
    fun preservesFirstEditionAndPromoMetadata() {
        val printings = CatalogPrintingMapper.toPrintings(
            card(variants = """{"normal":true,"firstEdition":true,"wPromo":true}"""),
            set()
        )

        assertEquals(CardEdition.FIRST_EDITION, printings.single().edition)
        assertTrue(printings.single().printingVariant!!.contains("W-Promo"))
    }

    @Test
    fun unknownVariantDataStaysUnknownInsteadOfBeingGuessed() {
        val printing = CatalogPrintingMapper.toPrintings(card(variants = null), set()).single()

        assertEquals(CardFinish.UNKNOWN, printing.finish)
        assertEquals(CardEdition.UNKNOWN, printing.edition)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMismatchedCardAndSetLanguage() {
        CatalogPrintingMapper.toPrintings(card("en"), set("ja"))
    }
}
