package com.pokecollector.app.domain.model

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
        val json = variantsJson?.takeIf { it.isNotBlank() }
            ?: return listOf(CatalogPrintingVariant(CardFinish.UNKNOWN, CardEdition.UNKNOWN, "Variant onbekend"))
        fun flag(name: String): Boolean {
            val pattern = Regex("[\\\"]${Regex.escape(name)}[\\\"]\\s*:\\s*(true|false)", RegexOption.IGNORE_CASE)
            return pattern.find(json)?.groupValues?.getOrNull(1)?.equals("true", ignoreCase = true) == true
        }

        val finishes = buildList {
            if (flag("normal")) add(CardFinish.NON_HOLO)
            if (flag("holo")) add(CardFinish.HOLO)
            if (flag("reverse")) add(CardFinish.REVERSE_HOLO)
        }.ifEmpty { listOf(CardFinish.UNKNOWN) }

        val editions = if (flag("firstEdition")) {
            listOf(CardEdition.FIRST_EDITION)
        } else {
            listOf(CardEdition.UNKNOWN)
        }

        val labels = buildList {
            if (flag("wPromo")) add("W-Promo")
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
