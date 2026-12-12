package com.pokecollector.app.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardCorpusResponseParserTest {
    private fun response(
        schema: String = "1.0",
        engineVersion: String = "1.2.1",
        candidates: String = """{"printing_id":"base-set/4","display_name":"Charizard","language_code":"en","similarity":0.97}""",
        confirmation: Boolean = true
    ) = """
        {
          "response_schema_version":"$schema",
          "status":"ok",
          "engine":"cardcorpus",
          "engine_version":"$engineVersion",
          "cards":[{"requires_confirmation":$confirmation,"candidates":[$candidates]}]
        }
    """.trimIndent()

    @Test
    fun parsesVersionedResponseAndKeepsSimilaritySeparateFromConfidence() {
        val result = CardCorpusResponseParser.parse(response())
        assertEquals("base-set/4", result.candidates.single().printingId)
        assertEquals(0.97f, result.candidates.single().similarity)
        assertTrue(result.requiresUserConfirmation)
    }

    @Test
    fun rejectsUnsupportedSchemaAndEngineVersion() {
        assertTrue(runCatching { CardCorpusResponseParser.parse(response(schema = "2.0")) }.isFailure)
        assertTrue(runCatching { CardCorpusResponseParser.parse(response(engineVersion = "9.9")) }.isFailure)
    }

    @Test
    fun rejectsMissingPrintingIdAndInvalidSimilarity() {
        assertTrue(runCatching {
            CardCorpusResponseParser.parse(response(candidates = """{"display_name":"Unknown","similarity":0.9}"""))
        }.isFailure)
        assertTrue(runCatching {
            CardCorpusResponseParser.parse(response(candidates = """{"printing_id":"x","similarity":1.5}"""))
        }.isFailure)
    }

    @Test
    fun rejectsResponseThatDoesNotRequireConfirmation() {
        assertTrue(runCatching { CardCorpusResponseParser.parse(response(confirmation = false)) }.isFailure)
    }

    @Test
    fun emptyCandidateListReturnsManualSearchFallback() {
        val result = CardCorpusResponseParser.parse(response(candidates = ""))
        assertTrue(result.candidates.isEmpty())
        assertTrue(result.requiresUserConfirmation)
        assertTrue(result.diagnosticMessage!!.contains("handmatig"))
    }
}
