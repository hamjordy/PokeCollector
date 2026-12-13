package com.pokecollector.app.domain.model

import com.pokecollector.app.data.local.CatalogCardEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogCardSearchTest {
    private val cards = listOf(
        card("en", "base1-4", "4", "Charizard", "base1"),
        card("en", "base1-2", "2", "Blastoise", "base1"),
        card("ja", "base1-4-ja", "4", "リザードン", "base1"),
        card("en", "promo-4", "4", "Pikachu", "promo")
    )

    @Test
    fun exactCardNumberRanksBeforeNameMatches() {
        val results = CatalogCardSearch.filter(cards, "4", "en")
        assertEquals(listOf("base1-4", "promo-4"), results.map { it.cardId })
    }

    @Test
    fun searchNeverMixesLanguages() {
        val results = CatalogCardSearch.filter(cards, "リザードン", "en")
        assertTrue(results.isEmpty())
    }

    @Test
    fun selectedSetFiltersSearchResults() {
        val results = CatalogCardSearch.filter(cards, "4", "en", "base1")
        assertEquals(listOf("base1-4"), results.map { it.cardId })
    }

    @Test
    fun blankQueryShowsOnlyCardsFromSelectedSet() {
        val results = CatalogCardSearch.filter(cards, "", "en", "base1")
        assertEquals(listOf("base1-2", "base1-4"), results.map { it.cardId })
    }

    private fun card(
        language: String,
        id: String,
        number: String,
        name: String,
        set: String
    ) = CatalogCardEntity(
        languageCode = language,
        cardId = id,
        setId = set,
        localId = number,
        name = name,
        imageUrl = null
    )
}
