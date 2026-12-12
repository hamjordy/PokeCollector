package com.pokecollector.app.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanConfidencePolicyTest {
    private fun candidate(id: String, similarity: Float) = CardCandidate(
        printingId = id,
        displayName = id,
        languageCode = "en",
        similarity = similarity,
        evidence = setOf(MatchEvidence.VISUAL_SIMILARITY)
    )

    @Test
    fun candidatesAreRankedBySimilarityAndAlwaysRequireConfirmation() {
        val result = ScanConfidencePolicy.evaluate(
            listOf(candidate("lower", 0.88f), candidate("highest", 0.97f))
        )
        assertTrue(result.requiresUserConfirmation)
        assertEquals("highest", result.candidates.first().printingId)
    }

    @Test
    fun closeHighSimilarityCandidatesStillRequireConfirmation() {
        val result = ScanConfidencePolicy.evaluate(
            listOf(candidate("first", 0.97f), candidate("second", 0.93f))
        )
        assertTrue(result.requiresUserConfirmation)
        assertEquals("first", result.candidates.first().printingId)
    }

    @Test
    fun lowSimilarityCandidatesAreDiscardedAndManualSearchRemainsRequired() {
        val result = ScanConfidencePolicy.evaluate(listOf(candidate("weak", 0.2f)))
        assertTrue(result.requiresUserConfirmation)
        assertTrue(result.candidates.isEmpty())
    }

    @Test
    fun nonFiniteSimilarityIsRejectedAtCandidateConstruction() {
        val error = runCatching { candidate("invalid", Float.NaN) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }
}
