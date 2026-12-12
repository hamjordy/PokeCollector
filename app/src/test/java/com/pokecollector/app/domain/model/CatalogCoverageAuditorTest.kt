package com.pokecollector.app.domain.model

import com.pokecollector.app.data.local.CatalogCardEntity
import com.pokecollector.app.data.local.CatalogSetEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogCoverageAuditorTest {
    @Test
    fun distinguishesCompleteIncompleteAndNotYetSyncedSets() {
        val sets = listOf(
            CatalogSetEntity("en", "complete", "Complete", 2, 2, null),
            CatalogSetEntity("en", "partial", "Partial", 3, 4, null),
            CatalogSetEntity("nl", "empty", "Empty", 1, 1, null)
        )
        val cards = listOf(
            CatalogCardEntity("en", "complete-1", "complete", "1", "A", null),
            CatalogCardEntity("en", "complete-2", "complete", "2", "B", null),
            CatalogCardEntity("en", "partial-1", "partial", "1", "C", null)
        )

        val coverage = CatalogCoverageAuditor.audit(sets, cards)

        assertEquals(SetCatalogState.COMPLETE, coverage[0].state)
        assertEquals(SetCatalogState.INCOMPLETE, coverage[1].state)
        assertEquals(SetCatalogState.NOT_SYNCED, coverage[2].state)
    }

    @Test
    fun flagsOverCountAsIncompleteInsteadOfClaimingComplete() {
        val set = CatalogSetEntity("en", "unexpected", "Unexpected", 1, 1, null)
        val cards = listOf(
            CatalogCardEntity("en", "unexpected-1", "unexpected", "1", "A", null),
            CatalogCardEntity("en", "unexpected-2", "unexpected", "2", "B", null)
        )

        val report = CatalogCoverageAuditor.audit(listOf(set), cards).single()

        assertEquals(SetCatalogState.INCOMPLETE, report.state)
    }

    @Test
    fun reportsDetailsAndVariantCoverageSeparately() {
        val set = CatalogSetEntity("en", "base", "Base", 2, 2, null)
        val cards = listOf(
            CatalogCardEntity(
                "en", "base-1", "base", "1", "A", null,
                rarity = "Rare", variantsJson = """{"holo":true}"""
            ),
            CatalogCardEntity("en", "base-2", "base", "2", "B", null)
        )

        val report = CatalogCoverageAuditor.audit(listOf(set), cards).single()

        assertEquals(2, report.cachedCards)
        assertEquals(1, report.detailedCards)
        assertEquals(1, report.cardsWithVariantData)
    }

    @Test
    fun doesNotClaimCompletenessWhenProviderCountIsUnknown() {
        val set = CatalogSetEntity("ja", "legacy", "Legacy", null, null, null)
        val card = CatalogCardEntity("ja", "legacy-1", "legacy", "1", "Card", null)

        val report = CatalogCoverageAuditor.audit(listOf(set), listOf(card)).single()

        assertEquals(SetCatalogState.COUNT_UNKNOWN, report.state)
        assertTrue(report.expectedCards == null)
    }

    @Test
    fun summaryCountsOnlyKnownExpectedCards() {
        val sets = listOf(
            CatalogSetEntity("en", "one", "One", 2, 2, null),
            CatalogSetEntity("en", "two", "Two", 3, 3, null)
        )
        val cards = listOf(
            CatalogCardEntity("en", "one-1", "one", "1", "A", null),
            CatalogCardEntity("en", "one-2", "one", "2", "B", null),
            CatalogCardEntity("en", "two-1", "two", "1", "C", null)
        )

        val summary = CatalogCoverageAuditor.summarize(CatalogCoverageAuditor.audit(sets, cards))

        assertEquals(2, summary.totalSets)
        assertEquals(1, summary.completeSets)
        assertEquals(1, summary.incompleteSets)
        assertEquals(5, summary.totalExpectedCards)
        assertEquals(3, summary.totalCachedCards)
    }
}
