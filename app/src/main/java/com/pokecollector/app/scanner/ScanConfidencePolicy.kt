package com.pokecollector.app.scanner

/**
 * Conservative decision policy shared by scanner implementations.
 * A high visual score alone never silently adds a card when candidates are tied.
 */
object ScanConfidencePolicy {
    const val AUTO_CONFIRM_THRESHOLD = 0.92f
    const val MINIMUM_DISPLAY_THRESHOLD = 0.45f
    const val AMBIGUITY_MARGIN = 0.08f

    fun evaluate(
        candidates: List<CardCandidate>,
        diagnosticMessage: String? = null
    ): ScanResult {
        val ranked = candidates
            .filter { it.confidence >= MINIMUM_DISPLAY_THRESHOLD }
            .sortedByDescending { it.confidence }

        val best = ranked.firstOrNull()
        val second = ranked.getOrNull(1)
        val ambiguous = best != null && second != null &&
            (best.confidence - second.confidence) < AMBIGUITY_MARGIN
        val confirmationRequired = best == null ||
            best.confidence < AUTO_CONFIRM_THRESHOLD ||
            ambiguous

        return ScanResult(
            candidates = ranked,
            requiresUserConfirmation = confirmationRequired,
            diagnosticMessage = diagnosticMessage
        )
    }
}
