package com.pokecollector.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogCardDao {
    @Query("SELECT * FROM catalog_cards WHERE languageCode = :languageCode AND setId = :setId ORDER BY localId")
    fun observeCardsForSet(languageCode: String, setId: String): Flow<List<CatalogCardEntity>>

    @Query("SELECT * FROM catalog_cards ORDER BY name COLLATE NOCASE")
    fun observeCatalogCards(): Flow<List<CatalogCardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(cards: List<CatalogCardEntity>)

    @Query("SELECT COUNT(*) FROM catalog_cards WHERE languageCode = :languageCode AND setId = :setId")
    suspend fun countForSet(languageCode: String, setId: String): Int
}
