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

    /** Search exact printing records locally; no network request is needed. */
    @Query("""
        SELECT * FROM card_printings
        WHERE instr(lower(cardName), lower(:query)) > 0
           OR instr(lower(setName), lower(:query)) > 0
           OR instr(lower(collectorNumber), lower(:query)) > 0
           OR instr(lower(id), lower(:query)) > 0
        ORDER BY cardName COLLATE NOCASE, setName COLLATE NOCASE
        LIMIT 100
    """)
    fun searchPrintings(query: String): Flow<List<CardPrintingEntity>>

    @Query("""
        SELECT p.id AS printingId,
               p.cardName AS cardName,
               p.setName AS setName,
               p.language AS language,
               SUM(c.quantity) AS totalQuantity,
               COUNT(c.copyId) AS copyCount,
               SUM(CASE WHEN c.isFavorite = 1 THEN 1 ELSE 0 END) AS favoriteCopyCount
        FROM card_printings AS p
        INNER JOIN collection_copies AS c ON c.printingId = p.id
        GROUP BY p.id, p.cardName, p.setName, p.language
        ORDER BY p.cardName COLLATE NOCASE, p.setName COLLATE NOCASE
    """)
    fun observeCollectionSummary(): Flow<List<CollectionPrintingSummary>>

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

    /** Persist all known finishes for a card atomically. */
    @Transaction
    suspend fun upsertPrintings(printings: List<CardPrintingEntity>) {
        printings.forEach { upsertPrinting(it) }
    }
}
