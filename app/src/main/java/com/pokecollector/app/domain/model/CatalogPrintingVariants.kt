package com.pokecollector.app.domain.model

data class CatalogPrintingVariant(
    val finish: CardFinish,
    val edition: CardEdition,
    val label: String
) {
    val identity: String
        get() = listOf(finish.name, edition.name, label).joinToString("|")
}

/**
 * TCGdex reports finish and edition/promo flags independently. Preserve that
 * metadata without inventing exact combinations between those dimensions.
 */
object CatalogPrintingVariants {
    fun parse(variantsJson: String?): List<CatalogPrintingVariant> {
        val json = variantsJson?.takeIf { it.isNotBlank() }
            ?: return unknownVariant()

        // Avoid org.json here: Android's local JVM test stubs throw at runtime.
        fun flag(name: String): Boolean {
            val pattern = Regex(
                "\\"" + Regex.escape(name) + "\\"\\s*:\\s*true(?:\\s*[,}])",
                RegexOption.IGNORE_CASE
            )
            return pattern.containsMatchIn(json)
        }

        val finishes = buildList {
            if (flag("normal")) add(CardFinish.NON_HOLO)
            if (flag("holo")) add(CardFinish.HOLO)
            if (flag("reverse")) add(CardFinish.REVERSE_HOLO)
        }.ifEmpty { listOf(CardFinish.UNKNOWN) }

        val metadata = buildList {
            if (flag("firstEdition")) add("1st Edition gemeld")
            if (flag("wPromo")) add("W-Promo gemeld")
        }

        return finishes.map { finish ->
            val label = (listOf(finish.label()).filter { it.isNotBlank() } + metadata)
                .joinToString(" • ")
                .ifBlank { "Variant onbekend" }
            CatalogPrintingVariant(
                finish = finish,
                edition = CardEdition.UNKNOWN,
                label = label
            )
        }.distinctBy { it.identity }
    }

    private fun unknownVariant() = listOf(
        CatalogPrintingVariant(CardFinish.UNKNOWN, CardEdition.UNKNOWN, "Variant onbekend")
    )

    private fun CardFinish.label(): String = when (this) {
        CardFinish.NON_HOLO -> "Normaal"
        CardFinish.HOLO -> "Holo"
        CardFinish.REVERSE_HOLO -> "Reverse holo"
        CardFinish.COSMOS_HOLO -> "Cosmos holo"
        CardFinish.FULL_ART -> "Full art"
        CardFinish.UNKNOWN -> ""
    }
}
