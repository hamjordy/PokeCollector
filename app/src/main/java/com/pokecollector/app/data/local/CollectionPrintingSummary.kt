package com.pokecollector.app.data.local

import com.pokecollector.app.domain.model.CardLanguage

/** Aggregated local collection row for one exact card printing. */
data class CollectionPrintingSummary(
    val printingId: String,
    val cardName: String,
    val setName: String,
    val language: CardLanguage,
    val totalQuantity: Int,
    val copyCount: Int,
    val favoriteCopyCount: Int
)
