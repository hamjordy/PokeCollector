package com.pokecollector.app.data

import com.pokecollector.app.data.local.CardPrintingEntity
import com.pokecollector.app.data.local.CatalogCardEntity
import com.pokecollector.app.data.local.CatalogSetEntity
import com.pokecollector.app.data.local.CollectorDao
import com.pokecollector.app.data.local.CollectionCopyEntity
import com.pokecollector.app.data.local.MarketPriceEntity
import com.pokecollector.app.data.local.WishlistEntryEntity
import com.pokecollector.app.domain.model.CardPrinting
import com.pokecollector.app.domain.model.CollectionCopy
import com.pokecollector.app.domain.model.MarketPriceObservation
import com.pokecollector.app.domain.model.WishlistEntry
import com.pokecollector.app.domain.model.WishlistPriority
import kotlinx.coroutines.flow.map

class CollectorRepository(private val dao: CollectorDao) {
    val printings = dao.observePrintings().map { rows -> rows.map { it.toDomain() } }
    val collectionSummary = dao.observeCollectionSummary()
    fun searchPrintings(query: String) = dao.searchPrintings(query.trim()).map { rows ->
        rows.map { it.toDomain() }
    }
    val collectionCopies = dao.observeCollectionCopies().map { rows -> rows.map { it.toDomain() } }
    val wishlist = dao.observeWishlist().map { rows -> rows.map { it.toDomain() } }
    val priceObservations = dao.observePriceObservations().map { rows -> rows.map { it.toDomain() } }

    suspend fun addToCollection(printing: CardPrinting, copy: CollectionCopy) {
        require(printing.id == copy.printingId) { "Copy must reference the saved printing." }
        dao.savePrintingAndCopy(printing.toEntity(), copy.toEntity())
    }

    /**
     * Imports one localized catalog card and all finish/edition variants reported
     * by TCGdex into the searchable printing catalog. It does not add a copy
     * to the user's collection.
     */
    suspend fun importCatalogCard(card: CatalogCardEntity, set: CatalogSetEntity): List<CardPrinting> {
        val printings = CatalogPrintingMapper.toPrintings(card, set)
        dao.upsertPrintings(printings.map { it.toEntity() })
        return printings
    }

    suspend fun savePrinting(printing: CardPrinting) = dao.upsertPrinting(printing.toEntity())
    suspend fun saveCopy(copy: CollectionCopy) = dao.upsertCollectionCopy(copy.toEntity())
    suspend fun removeCopy(copyId: String) = dao.deleteCollectionCopy(copyId)
    suspend fun addToWishlist(entry: WishlistEntry) = dao.upsertWishlistEntry(entry.toEntity())
    suspend fun removeFromWishlist(printingId: String) = dao.removeFromWishlist(printingId)
    suspend fun addPriceObservation(value: MarketPriceObservation) = dao.insertPriceObservation(value.toEntity())

    private fun CardPrintingEntity.toDomain() = CardPrinting(id, cardName, setId, setName, collectorNumber, language, rarity, finish, edition, sourceIds, printingVariant)
    private fun CardPrinting.toEntity() = CardPrintingEntity(id, cardName, setId, setName, collectorNumber, language, rarity, finish, edition, sourceIds, printingVariant)
    private fun CollectionCopyEntity.toDomain() = CollectionCopy(copyId, printingId, condition, quantity, isFavorite, notes)
    private fun CollectionCopy.toEntity() = CollectionCopyEntity(copyId, printingId, condition, quantity, isFavorite, notes)
    private fun WishlistEntryEntity.toDomain() = WishlistEntry(printingId, runCatching { WishlistPriority.valueOf(priority) }.getOrDefault(WishlistPriority.NORMAL), targetQuantity, notes)
    private fun WishlistEntry.toEntity() = WishlistEntryEntity(printingId, priority.name, targetQuantity, notes)
    private fun MarketPriceEntity.toDomain() = MarketPriceObservation(printingId, amount, currencyCode, source, observedAtEpochMillis, condition, variant, basis, locale, printingVariant, sampleCount)
    private fun MarketPriceObservation.toEntity() = MarketPriceEntity(printingId, amount, currencyCode, source, observedAtEpochMillis, condition, variant, basis, locale, printingVariant, sampleCount)
}
