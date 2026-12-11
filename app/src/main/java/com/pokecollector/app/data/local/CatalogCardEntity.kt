package com.pokecollector.app.data.local

import androidx.room.Entity

@Entity(tableName = "catalog_cards", primaryKeys = ["languageCode", "cardId"])
data class CatalogCardEntity(
    val languageCode: String,
    val cardId: String,
    val setId: String,
    val localId: String,
    val name: String,
    val imageUrl: String?,
    val category: String? = null,
    val rarity: String? = null,
    val hp: String? = null,
    val types: String? = null,
    val illustrator: String? = null,
    val stage: String? = null,
    val suffix: String? = null,
    val variantsJson: String? = null
)
