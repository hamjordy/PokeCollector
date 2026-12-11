package com.pokecollector.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [CardPrintingEntity::class, CollectionCopyEntity::class, WishlistEntryEntity::class, MarketPriceEntity::class, CatalogSetEntity::class, CatalogCardEntity::class], version = 3, exportSchema = true)
@TypeConverters(RoomConverters::class)
abstract class PokeCollectorDatabase : RoomDatabase() {
    abstract fun collectorDao(): CollectorDao
    abstract fun catalogSetDao(): CatalogSetDao\n    abstract fun catalogCardDao(): CatalogCardDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {\n            override fun migrate(database: SupportSQLiteDatabase) {\n                database.execSQL("CREATE TABLE IF NOT EXISTS catalog_cards (languageCode TEXT NOT NULL, cardId TEXT NOT NULL, setId TEXT NOT NULL, localId TEXT NOT NULL, name TEXT NOT NULL, imageUrl TEXT, PRIMARY KEY(languageCode, cardId))")\n            }\n        }\n\n        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS catalog_sets (languageCode TEXT NOT NULL, setId TEXT NOT NULL, name TEXT NOT NULL, officialCardCount INTEGER, totalCardCount INTEGER, releaseDate TEXT, source TEXT NOT NULL, PRIMARY KEY(languageCode, setId))")
            }
        }
    }
}
