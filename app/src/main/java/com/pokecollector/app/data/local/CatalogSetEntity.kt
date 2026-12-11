package com.pokecollector.app.data.local

import androidx.room.Entity

@Entity(tableName = "catalog_sets", primaryKeys = ["languageCode", "setId"])
data class CatalogSetEntity(
    val languageCode: String,
    val setId: String,
    val name: String,
    val officialCardCount: Int?,
    val totalCardCount: Int?,
    val releaseDate: String?,
    val source: String = "TCGdex"
)
