package com.pokecollector.app.data

import com.pokecollector.app.data.local.CatalogCardDao
import com.pokecollector.app.data.local.CatalogCardEntity
import com.pokecollector.app.data.local.CatalogSetDao
import com.pokecollector.app.data.local.CatalogSetEntity
import kotlinx.coroutines.flow.Flow

/**
 * Coordinates remote TCGdex catalogue updates and local Room persistence.
 * Existing cached records are retained when a request fails.
 */
class CatalogRepository(
    private val source: TcgDexCatalogSource,
    private val setDao: CatalogSetDao,
    private val cardDao: CatalogCardDao
) {
    val sets: Flow<List<CatalogSetEntity>> = setDao.observeCatalogSets()
    val cards: Flow<List<CatalogCardEntity>> = cardDao.observeCatalogCards()

    suspend fun syncAllSets(): CatalogSetSyncResult {
        val result = source.fetchSetsForAllLanguages()
        result.setsByLanguage.values.filter { it.isNotEmpty() }.forEach { setDao.upsertAll(it) }
        return result
    }

    suspend fun syncSets(languageCode: String): List<CatalogSetEntity> {
        require(TcgDexCatalogSource.isSupportedLanguage(languageCode)) {
            "Unsupported TCGdex language: $languageCode"
        }
        val fetched = source.fetchSets(languageCode)
        if (fetched.isNotEmpty()) setDao.upsertAll(fetched)
        return fetched
    }

    suspend fun syncCardsForSet(languageCode: String, setId: String): List<CatalogCardEntity> {
        require(TcgDexCatalogSource.isSupportedLanguage(languageCode)) {
            "Unsupported TCGdex language: $languageCode"
        }
        require(setId.isNotBlank() && setId.length <= 128) { "Invalid set ID" }
        val fetched = source.fetchCardsForSet(languageCode, setId)
        if (fetched.isNotEmpty()) cardDao.upsertAll(fetched)
        return fetched
    }

    suspend fun saveCardDetails(languageCode: String, cardId: String, setId: String): CatalogCardEntity {
        require(TcgDexCatalogSource.isSupportedLanguage(languageCode)) {
            "Unsupported TCGdex language: $languageCode"
        }
        val details = source.fetchCardDetails(languageCode, cardId, setId)
        cardDao.upsertAll(listOf(details))
        return details
    }

    fun observeCardsForSet(languageCode: String, setId: String): Flow<List<CatalogCardEntity>> {
        require(TcgDexCatalogSource.isSupportedLanguage(languageCode)) {
            "Unsupported TCGdex language: $languageCode"
        }
        require(setId.isNotBlank() && setId.length <= 128) { "Invalid set ID" }
        return cardDao.observeCardsForSet(languageCode, setId)
    }
}
