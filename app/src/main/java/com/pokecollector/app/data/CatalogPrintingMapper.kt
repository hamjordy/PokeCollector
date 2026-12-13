package com.pokecollector.app.data

import com.pokecollector.app.data.local.CatalogCardEntity
import com.pokecollector.app.data.local.CatalogSetEntity
import com.pokecollector.app.domain.model.CardEdition
import com.pokecollector.app.domain.model.CardFinish
import com.pokecollector.app.domain.model.CardLanguage
import com.pokecollector.app.domain.model.CardPrinting
import com.pokecollector.app.domain.model.CatalogPrintingVariants

/**
 * Converts one localized TCGdex card record into its known collectible printings.
 * Unknown metadata is kept unknown; the importer never guesses unlimited edition
 * or a finish that the provider did not report.
 */
object CatalogPrintingMapper {
    fun toPrintings(
        card: CatalogCardEntity,
        set: CatalogSetEntity
    ): List<CardPrinting> {
        require(card.languageCode == set.languageCode) {
            "Card and set must use the same language."
        }
        require(card.setId == set.setId) {
            "Card and set must belong to the same set."
        }

        val language = languageFor(card.languageCode)
        return CatalogPrintingVariants.parse(card.variantsJson).map { variant ->
            CardPrinting(
                id = "tcgdex:${card.languageCode}:${card.cardId}:" + variant.identity.lowercase()
                    .replace(Regex("[^a-z0-9]+"), "-").trim('-'),
                cardName = card.name,
                setId = "${card.languageCode}:${card.setId}",
                setName = set.name,
                collectorNumber = card.localId,
                language = language,
                rarity = card.rarity,
                finish = variant.finish,
                edition = variant.edition,
                sourceIds = mapOf("tcgdex" to card.cardId),
                printingVariant = variant.label
            )
        }
    }

    private fun languageFor(code: String): CardLanguage = when (code) {
        "en" -> CardLanguage.ENGLISH
        "ja" -> CardLanguage.JAPANESE
        "zh-cn" -> CardLanguage.SIMPLIFIED_CHINESE
        "zh-tw" -> CardLanguage.TRADITIONAL_CHINESE
        "ko" -> CardLanguage.KOREAN
        "th" -> CardLanguage.THAI
        "id" -> CardLanguage.INDONESIAN
        "fr" -> CardLanguage.FRENCH
        "de" -> CardLanguage.GERMAN
        "it" -> CardLanguage.ITALIAN
        "es" -> CardLanguage.SPANISH
        "es-mx" -> CardLanguage.LATIN_AMERICAN_SPANISH
        "pt", "pt-br", "pt-pt" -> CardLanguage.PORTUGUESE
        "nl" -> CardLanguage.DUTCH
        "ru" -> CardLanguage.RUSSIAN
        "pl" -> CardLanguage.POLISH
        else -> throw IllegalArgumentException("Unsupported TCGdex language: $code")
    }
}
