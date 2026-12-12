package com.pokecollector.app.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardScanReviewSelectionTest {
    @Test
    fun resultCandidatesAreOnlyOfferedForExplicitSelection() {
        val first = CardCandidate("set/1", "Card One", "en", 0.94f, setOf(MatchEvidence.VISUAL_SIMILARITY))
        val second = CardCandidate("set/2", "Card Two", "ja", 0.89f, setOf(MatchEvidence.VISUAL_SIMILARITY))
        val result = ScanConfidencePolicy.evaluate(listOf(second, first))

        assertEquals("set/1", result.candidates.first().printingId)
        assertTrue(result.requiresUserConfirmation)
    }

    @Test
    fun emptyResultKeepsManualSearchPath() {
        val result = ScanConfidencePolicy.evaluate(emptyList(), "Geen kandidaten")
        assertTrue(result.candidates.isEmpty())
        assertTrue(result.requiresUserConfirmation)
        assertEquals("Geen kandidaten", result.diagnosticMessage)
    }
}
