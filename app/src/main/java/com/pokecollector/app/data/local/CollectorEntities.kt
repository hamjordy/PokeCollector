package com.pokecollector.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.pokecollector.app.domain.model.CardCondition
import com.pokecollector.app.domain.model.CardEdition
import com.pokecollector.app.domain.model.CardFinish
import com.pokecollector.app.domain.model.CardLanguage

@Entity(tableName = "card_printings")
data class CardPrintingEntity(
    @PrimaryKey val id: String,
    val cardName: String,
    val setId: String,
    val setName: String,
    val collectorNumber: String,
    val language: CardLanguage,
    val rarity: String?,
    val finish: CardFinish,
    val edition: CardEdition,
    val sourceIds: Map<String, String>,
    val printingVariant: String? = null
)

@Entity(tableName = "collection_copies")
data class CollectionCopyEntity(
    @PrimaryKey val copyId: String,
    val printingId: String,
    val condition: CardCondition,
    val quantity: Int,
    val isFavorite: Boolean,
    val notes: String?
)

@Entity(tableName = "wishlist_entries")
data class WishlistEntryEntity(
    @PrimaryKey val printingId: String,
    val priority: String,
    val targetQuantity: Int,
    val notes: String?
)

@Entity(tableName = "market_price_observations", primaryKeys = ["printingId", "source", "observedAtEpochMillis"])
data class MarketPriceEntity(
    val printingId: String,
    val amount: Double,
    val currencyCode: String,
    val source: String,
    val observedAtEpochMillis: Long,
    val condition: CardCondition?,
    val variant: String = "MARKET",
    val basis: String = "ASKING",
    val locale: String? = null,
    val printingVariant: String? = null,
    val sampleCount: Int? = null
)
