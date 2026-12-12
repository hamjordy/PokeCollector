package com.pokecollector.app.domain.model

/**
 * One exact collectible printing. Card identity and physical copy condition are
 * intentionally separate so reprints and languages are never collapsed.
 */
data class CardPrinting(
    val id: String,
    val cardName: String,
    val setId: String,
    val setName: String,
    val collectorNumber: String,
    val language: CardLanguage,
    val rarity: String? = null,
    val finish: CardFinish = CardFinish.UNKNOWN,
    val edition: CardEdition = CardEdition.UNKNOWN,
    val sourceIds: Map<String, String> = emptyMap(),
    val printingVariant: String? = null
)

enum class CardLanguage {
    ENGLISH, JAPANESE, SIMPLIFIED_CHINESE, TRADITIONAL_CHINESE, KOREAN,
    THAI, INDONESIAN, FRENCH, GERMAN, ITALIAN, SPANISH,
    LATIN_AMERICAN_SPANISH, PORTUGUESE, DUTCH, RUSSIAN, POLISH, UNKNOWN
}

enum class CardFinish { NON_HOLO, HOLO, REVERSE_HOLO, COSMOS_HOLO, FULL_ART, UNKNOWN }
enum class CardEdition { FIRST_EDITION, UNLIMITED, LIMITED, UNKNOWN }

enum class CardCondition { DAMAGED, HEAVILY_PLAYED, MODERATELY_PLAYED, LIGHTLY_PLAYED, NEAR_MINT, MINT, UNKNOWN }

data class CollectionCopy(
    val copyId: String,
    val printingId: String,
    val condition: CardCondition = CardCondition.UNKNOWN,
    val quantity: Int = 1,
    val isFavorite: Boolean = false,
    val notes: String? = null
) {
    init {
        require(quantity > 0) { "A collection copy must have a positive quantity." }
    }
}
