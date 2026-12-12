package com.pokecollector.app.domain.model

import com.pokecollector.app.data.local.CatalogCardEntity
import com.pokecollector.app.data.local.CatalogSetEntity

enum class SetCatalogState {
    NOT_SYNCED,
    COMPLETE,
    INCOMPLETE,
    COUNT_UNKNOWN
}

data class SetCatalogCoverage(
    val languageCode: String,
    val setId: String,
    val expectedCards: Int?,
    val cachedCards: Int,
    val detailedCards: Int,
    val cardsWithVariantData: Int,
    val state: SetCatalogState
)

data class CatalogueCoverageSummary(
    val totalSets: Int,
    val syncedSets: Int,
    val completeSets: Int,
    val incompleteSets: Int,
    val unknownCountSets: Int,
    val totalExpectedCards: Int,
    val totalCachedCards: Int,
    val detailedCards: Int,
    val cardsWithVariantData: Int
)

object CatalogCoverageAuditor {
    fun audit(
        sets: List<CatalogSetEntity>,
        cards: List<CatalogCardEntity>
    ): List<SetCatalogCoverage> = sets.map { set ->
        val setCards = cards.filter { it.languageCode == set.languageCode && it.setId == set.setId }
        val expected = set.totalCardCount ?: set.officialCardCount
        val detailed = setCards.count {
            it.category != null || it.rarity != null || it.hp != null ||
                it.types != null || it.illustrator != null || it.stage != null
        }
        val withVariants = setCards.count { !it.variantsJson.isNullOrBlank() }
        val state = when {
            setCards.isEmpty() -> SetCatalogState.NOT_SYNCED
            expected == null -> SetCatalogState.COUNT_UNKNOWN
            setCards.size >= expected -> SetCatalogState.COMPLETE
            else -> SetCatalogState.INCOMPLETE
        }
        SetCatalogCoverage(
            languageCode = set.languageCode,
            setId = set.setId,
            expectedCards = expected,
            cachedCards = setCards.size,
            detailedCards = detailed,
            cardsWithVariantData = withVariants,
            state = state
        )
    }

    fun summarize(coverage: List<SetCatalogCoverage>): CatalogueCoverageSummary =
        CatalogueCoverageSummary(
            totalSets = coverage.size,
            syncedSets = coverage.count { it.cachedCards > 0 },
            completeSets = coverage.count { it.state == SetCatalogState.COMPLETE },
            incompleteSets = coverage.count { it.state == SetCatalogState.INCOMPLETE },
            unknownCountSets = coverage.count { it.state == SetCatalogState.COUNT_UNKNOWN },
            totalExpectedCards = coverage.mapNotNull { it.expectedCards }.sum(),
            totalCachedCards = coverage.sumOf { it.cachedCards },
            detailedCards = coverage.sumOf { it.detailedCards },
            cardsWithVariantData = coverage.sumOf { it.cardsWithVariantData }
        )
}
