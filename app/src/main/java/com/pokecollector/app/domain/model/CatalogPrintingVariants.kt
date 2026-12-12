package com.pokecollector.app.domain.model

import org.json.JSONObject

data class CatalogPrintingVariant(
    val finish: CardFinish,
    val edition: CardEdition,
    val label: String
) {
    val identity: String
        get() = listOf(finish.name, edition.name, label)
            .joinToString("|")
}

object CatalogPrintingVariants {
    fun parse(variantsJson: String?): List<CatalogPrintingVariant> {
        val flags = variantsJson?.let { runCatching { JSONObject(it) }.getOrNull() }
            ?: return listOf(CatalogPrintingVariant(CardFinish.UNKNOWN, CardEdition.UNKNOWN, "Variant onbekend"))

        val finishes = buildList {
            if (flags.optBoolean("normal")) add(CardFinish.NON_HOLO)
            if (flags.optBoolean("holo")) add(CardFinish.HOLO)
            if (flags.optBoolean("reverse")) add(CardFinish.REVERSE_HOLO)
        }.ifEmpty { listOf(CardFinish.UNKNOWN) }

        val editions = if (flags.optBoolean("firstEdition")) {
            listOf(CardEdition.FIRST_EDITION)
        } else {
            listOf(CardEdition.UNKNOWN)
        }

        val labels = buildList {
            if (flags.optBoolean("wPromo")) add("W-Promo")
        }.ifEmpty { listOf("") }

        return finishes.flatMap { finish ->
            editions.flatMap { edition ->
                labels.map { label ->
                    CatalogPrintingVariant(
                        finish = finish,
                        edition = edition,
                        label = label.ifBlank {
                            listOf(finish.label(), edition.label()).filter { it.isNotBlank() }.joinToString(" • ")
                                .ifBlank { "Variant onbekend" }
                        }
                    )
                }
            }
        }.distinctBy { it.identity }
    }

    private fun CardFinish.label(): String = when (this) {
        CardFinish.NON_HOLO -> "Normaal"
        CardFinish.HOLO -> "Holo"
        CardFinish.REVERSE_HOLO -> "Reverse holo"
        CardFinish.COSMOS_HOLO -> "Cosmos holo"
        CardFinish.FULL_ART -> "Full art"
        CardFinish.UNKNOWN -> ""
    }

    private fun CardEdition.label(): String = when (this) {
        CardEdition.FIRST_EDITION -> "1st Edition"
        CardEdition.UNLIMITED -> "Unlimited"
        CardEdition.LIMITED -> "Limited"
        CardEdition.UNKNOWN -> ""
    }
}
