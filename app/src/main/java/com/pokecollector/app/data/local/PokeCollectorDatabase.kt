package com.pokecollector.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [CardPrintingEntity::class, CollectionCopyEntity::class, WishlistEntryEntity::class, MarketPriceEntity::class, CatalogSetEntity::class, CatalogCardEntity::class], version = 7, exportSchema = true)
@TypeConverters(RoomConverters::class)
abstract class PokeCollectorDatabase : RoomDatabase() {
    abstract fun collectorDao(): CollectorDao
    abstract fun catalogSetDao(): CatalogSetDao
    abstract fun catalogCardDao(): CatalogCardDao

    companion object {
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE card_printings ADD COLUMN printingVariant TEXT")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE market_price_observations ADD COLUMN variant TEXT NOT NULL DEFAULT 'MARKET'")
                database.execSQL("ALTER TABLE market_price_observations ADD COLUMN basis TEXT NOT NULL DEFAULT 'ASKING'")
                database.execSQL("ALTER TABLE market_price_observations ADD COLUMN locale TEXT")
                database.execSQL("ALTER TABLE market_price_observations ADD COLUMN printingVariant TEXT")
                database.execSQL("ALTER TABLE market_price_observations ADD COLUMN sampleCount INTEGER")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE catalog_cards ADD COLUMN variantsJson TEXT")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE catalog_cards ADD COLUMN category TEXT")
                database.execSQL("ALTER TABLE catalog_cards ADD COLUMN rarity TEXT")
                database.execSQL("ALTER TABLE catalog_cards ADD COLUMN hp TEXT")
                database.execSQL("ALTER TABLE catalog_cards ADD COLUMN types TEXT")
                database.execSQL("ALTER TABLE catalog_cards ADD COLUMN illustrator TEXT")
                database.execSQL("ALTER TABLE catalog_cards ADD COLUMN stage TEXT")
                database.execSQL("ALTER TABLE catalog_cards ADD COLUMN suffix TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS catalog_cards (languageCode TEXT NOT NULL, cardId TEXT NOT NULL, setId TEXT NOT NULL, localId TEXT NOT NULL, name TEXT NOT NULL, imageUrl TEXT, PRIMARY KEY(languageCode, cardId))")
            }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS catalog_sets (languageCode TEXT NOT NULL, setId TEXT NOT NULL, name TEXT NOT NULL, officialCardCount INTEGER, totalCardCount INTEGER, releaseDate TEXT, source TEXT NOT NULL, PRIMARY KEY(languageCode, setId))")
            }
        }
    }
}
