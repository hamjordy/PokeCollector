package com.pokecollector.app.domain.model

import com.pokecollector.app.data.local.CatalogCardEntity
import java.util.Locale

/**
 * Searches only cached printings in the selected language. Exact card numbers
 * and IDs rank ahead of name matches; set filtering remains independent.
 */
object CatalogCardSearch {
    fun filter(
        cards: List<CatalogCardEntity>,
        query: String,
        languageCode: String,
        selectedSetId: String? = null
    ): List<CatalogCardEntity> {
        val normalizedQuery = normalize(query)
        return cards.asSequence()
            .filter { it.languageCode.equals(languageCode, ignoreCase = true) }
            .filter { selectedSetId == null || it.setId == selectedSetId }
            .mapNotNull { card ->
                if (normalizedQuery.isBlank()) {
                    if (selectedSetId == null) null else card to 0
                } else {
                    val fields = listOf(card.name, card.localId, card.cardId, card.setId)
                        .map(::normalize)
                    if (fields.none { it.contains(normalizedQuery) }) null
                    else {
                        val rank = when {
                            normalize(card.localId) == normalizedQuery -> 0
                            normalize(card.cardId) == normalizedQuery -> 1
                            normalize(card.name).startsWith(normalizedQuery) -> 2
                            normalize(card.name).contains(normalizedQuery) -> 3
                            else -> 4
                        }
                        card to rank
                    }
                }
            }
            .sortedWith(compareBy<Pair<CatalogCardEntity, Int>> { it.second }
                .thenBy { it.first.name.lowercase(Locale.ROOT) }
                .thenBy { it.first.localId })
            .map { it.first }
            .toList()
    }

    private fun normalize(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
}
