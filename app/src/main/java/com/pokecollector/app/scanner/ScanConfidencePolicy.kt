package com.pokecollector.app.scanner

/**
 * Conservative display policy for raw visual-similarity candidates.
 *
 * Similarity is a ranking signal, not a calibrated probability. Therefore
 * every candidate always requires explicit user confirmation before use.
 */
object ScanConfidencePolicy {
    const val MINIMUM_DISPLAY_SIMILARITY = 0.45f

    fun evaluate(
        candidates: List<CardCandidate>,
        diagnosticMessage: String? = null
    ): ScanResult {
        val ranked = candidates
            .filter { it.similarity >= MINIMUM_DISPLAY_SIMILARITY }
            .sortedByDescending { it.similarity }

        return ScanResult(
            candidates = ranked,
            requiresUserConfirmation = true,
            diagnosticMessage = diagnosticMessage
        )
    }
}
