package com.pokecollector.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectorDao {
    @Query("SELECT * FROM card_printings ORDER BY cardName COLLATE NOCASE")
    fun observePrintings(): Flow<List<CardPrintingEntity>>

    @Query("SELECT * FROM collection_copies ORDER BY copyId")
    fun observeCollectionCopies(): Flow<List<CollectionCopyEntity>>

    @Query("SELECT * FROM wishlist_entries ORDER BY priority DESC, printingId")
    fun observeWishlist(): Flow<List<WishlistEntryEntity>>

    @Query("SELECT * FROM market_price_observations ORDER BY observedAtEpochMillis DESC")
    fun observePriceObservations(): Flow<List<MarketPriceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrinting(printing: CardPrintingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollectionCopy(copy: CollectionCopyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWishlistEntry(entry: WishlistEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPriceObservation(observation: MarketPriceEntity)

    @Query("DELETE FROM collection_copies WHERE copyId = :copyId")
    suspend fun deleteCollectionCopy(copyId: String)

    @Query("DELETE FROM wishlist_entries WHERE printingId = :printingId")
    suspend fun removeFromWishlist(printingId: String)

    @Transaction
    suspend fun savePrintingAndCopy(printing: CardPrintingEntity, copy: CollectionCopyEntity) {
        upsertPrinting(printing)
        upsertCollectionCopy(copy)
    }
}
