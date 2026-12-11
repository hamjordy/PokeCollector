package com.pokecollector.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogSetDao {
    @Query("SELECT * FROM catalog_sets ORDER BY releaseDate DESC, name COLLATE NOCASE")
    fun observeCatalogSets(): Flow<List<CatalogSetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sets: List<CatalogSetEntity>)

    @Query("SELECT COUNT(*) FROM catalog_sets")
    suspend fun count(): Int
}
