package com.pokecollector.app.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanConfidencePolicyTest {
    private fun candidate(id: String, confidence: Float) = CardCandidate(
        printingId = id,
        displayName = id,
        languageCode = "en",
        confidence = confidence,
        evidence = setOf(MatchEvidence.VISUAL_SIMILARITY)
    )

    @Test
    fun highConfidenceUniqueMatchCanSkipManualConfirmation() {
        val result = ScanConfidencePolicy.evaluate(listOf(candidate("exact", 0.97f)))
        assertFalse(result.requiresUserConfirmation)
        assertEquals("exact", result.candidates.single().printingId)
    }

    @Test
    fun mediumConfidenceRequiresManualConfirmation() {
        val result = ScanConfidencePolicy.evaluate(listOf(candidate("possible", 0.88f)))
        assertTrue(result.requiresUserConfirmation)
    }

    @Test
    fun closeCandidatesRequireManualConfirmationEvenAtHighConfidence() {
        val result = ScanConfidencePolicy.evaluate(
            listOf(candidate("first", 0.97f), candidate("second", 0.93f))
        )
        assertTrue(result.requiresUserConfirmation)
        assertEquals("first", result.candidates.first().printingId)
    }

    @Test
    fun lowConfidenceCandidatesAreDiscardedAndEmptyResultRequiresManualSearch() {
        val result = ScanConfidencePolicy.evaluate(listOf(candidate("weak", 0.2f)))
        assertTrue(result.requiresUserConfirmation)
        assertTrue(result.candidates.isEmpty())
    }
}
