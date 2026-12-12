package com.pokecollector.app.scanner

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull

/**
 * Strict decoder for the private CardCorpus HTTP response.
 *
 * It deliberately maps raw similarity into CardCandidate.similarity and never
 * interprets it as a probability. All decoded results require user confirmation.
 */
object CardCorpusResponseParser {
    const val SUPPORTED_SCHEMA_VERSION = "1.0"
    const val SUPPORTED_ENGINE = "cardcorpus"
    const val SUPPORTED_ENGINE_VERSION = "1.2.1"
    private const val MAX_CANDIDATES = 5

    fun parse(payload: String): ScanResult {
        val root = try {
            Json.parseToJsonElement(payload) as? JsonObject
        } catch (_: Exception) {
            null
        } ?: throw IllegalArgumentException("Scanner response is not a valid JSON object.")

        require(root.requiredString("response_schema_version") == SUPPORTED_SCHEMA_VERSION) {
            "Unsupported scanner response schema."
        }
        require(root.requiredString("status") == "ok") {
            "Scanner did not return a successful result."
        }
        require(root.requiredString("engine") == SUPPORTED_ENGINE) {
            "Unexpected scanner engine."
        }
        require(root.requiredString("engine_version") == SUPPORTED_ENGINE_VERSION) {
            "Unsupported CardCorpus engine version."
        }

        val cards = root["cards"] as? JsonArray
            ?: throw IllegalArgumentException("Scanner response is missing its cards array.")
        require(cards.size <= 1) {
            "Scanner response contains multiple cards; scan one card at a time."
        }
        val candidates = cards.flatMap { cardElement ->
            val card = cardElement as? JsonObject
                ?: throw IllegalArgumentException("Scanner response contains an invalid card record.")
            require(card["requires_confirmation"].asBoolean() == true) {
                "Scanner response must require user confirmation."
            }
            val entries = card["candidates"] as? JsonArray
                ?: throw IllegalArgumentException("Scanner card is missing its candidates array.")
            require(entries.size <= MAX_CANDIDATES) {
                "Scanner response contains more than $MAX_CANDIDATES candidates."
            }
            entries.map { entry ->
                val candidate = entry as? JsonObject
                    ?: throw IllegalArgumentException("Scanner response contains an invalid candidate.")
                val printingId = candidate.requiredString("printing_id").trim()
                require(printingId.isNotEmpty()) { "Candidate printing ID is empty." }
                val similarity = candidate["similarity"].asFloat()
                    ?: throw IllegalArgumentException("Candidate similarity is missing or invalid.")
                require(similarity.isFinite() && similarity in 0f..1f) {
                    "Candidate similarity must be finite and between 0 and 1."
                }
                val displayName = candidate["display_name"].asString()?.trim().orEmpty()
                val language = candidate["language_code"].asString()?.trim()?.takeIf { it.isNotEmpty() }
                CardCandidate(
                    printingId = printingId,
                    displayName = displayName.ifEmpty { printingId },
                    languageCode = language,
                    similarity = similarity,
                    evidence = setOf(MatchEvidence.VISUAL_SIMILARITY)
                )
            }
        }

        return ScanConfidencePolicy.evaluate(
            candidates = candidates.distinctBy { it.printingId },
            diagnosticMessage = if (candidates.isEmpty()) {
                "Geen herkenbare kandidaten. Zoek de kaart handmatig op."
            } else {
                null
            }
        ).copy(requiresUserConfirmation = true)
    }

    private fun JsonObject.requiredString(key: String): String =
        this[key].asString()?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Scanner response is missing required field: $key.")

    private fun JsonElement?.asString(): String? {
        val primitive = this as? JsonPrimitive ?: return null
        if (!primitive.isString) return null
        return primitive.contentOrNull
    }

    private fun JsonElement?.asBoolean(): Boolean? =
        (this as? JsonPrimitive)?.booleanOrNull

    private fun JsonElement?.asFloat(): Float? {
        val primitive = this as? JsonPrimitive ?: return null
        if (primitive.isString) return null
        return primitive.floatOrNull
    }
}
