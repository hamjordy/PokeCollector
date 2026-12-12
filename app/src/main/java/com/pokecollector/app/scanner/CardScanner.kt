package com.pokecollector.app.scanner

/**
 * Stable boundary around the recognition engine. Implementations may use a
 * local model or a private remote service; callers must preserve manual review.
 */
interface CardScanner {
    suspend fun scan(image: CapturedCardImage): ScanResult
}

data class CapturedCardImage(
    val bytes: ByteArray,
    val mimeType: String = "image/jpeg"
)

data class ScanResult(
    val candidates: List<CardCandidate>,
    val requiresUserConfirmation: Boolean,
    val diagnosticMessage: String? = null
)

data class CardCandidate(
    val printingId: String,
    val displayName: String,
    val languageCode: String?,
    val similarity: Float,
    val evidence: Set<MatchEvidence>
) {
    init {
        require(similarity.isFinite() && similarity in 0f..1f) { "Similarity must be a finite value between 0 and 1." }
    }
}

enum class MatchEvidence {
    VISUAL_SIMILARITY, COLLECTOR_NUMBER, OCR_TEXT, LANGUAGE, SET_SYMBOL, PRINT_VARIANT
}
