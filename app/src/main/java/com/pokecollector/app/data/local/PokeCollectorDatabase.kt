package com.pokecollector.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        CardPrintingEntity::class,
        CollectionCopyEntity::class,
        WishlistEntryEntity::class,
        MarketPriceEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class PokeCollectorDatabase : RoomDatabase() {
    abstract fun collectorDao(): CollectorDao
}
