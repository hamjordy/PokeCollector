package com.pokecollector.app.domain.model

data class SetCompletion(
    val ownedUniquePrintings: Int,
    val totalPrintings: Int
) {
    init {
        require(ownedUniquePrintings >= 0)
        require(totalPrintings >= 0)
    }

    val percentage: Int
        get() = if (totalPrintings == 0) 0
        else ((ownedUniquePrintings.coerceAtMost(totalPrintings) * 100.0) / totalPrintings).toInt()
}
