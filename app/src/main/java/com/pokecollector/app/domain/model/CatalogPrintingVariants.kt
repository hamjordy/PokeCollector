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

/**
 * Converts TCGdex variant flags into conservative collection choices.
 *
 * The source exposes finish, first-edition and promo flags independently. It
 * does not establish which finish belongs to which edition/promo combination,
 * so this parser never invents those relationships.
 */
object CatalogPrintingVariants {
    fun parse(variantsJson: String?): List<CatalogPrintingVariant> {
        val json = variantsJson?.takeIf { it.isNotBlank() }
            ?: return unknownVariant()

        val parsed = runCatching { org.json.JSONObject(json) }.getOrNull()
            ?: return unknownVariant()

        fun flag(name: String): Boolean =
            parsed.opt(name) == true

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
            val finishLabel = finish.label()
            val label = (listOf(finishLabel).filter { it.isNotBlank() } + metadata)
                .joinToString(" • ")
                .ifBlank { "Variant onbekend" }

            CatalogPrintingVariant(
                finish = finish,
                // The independent source flags do not prove an exact pairing.
                edition = CardEdition.UNKNOWN,
                label = label
            )
        }.distinctBy { it.identity }
    }

    private fun unknownVariant() =
        listOf(CatalogPrintingVariant(CardFinish.UNKNOWN, CardEdition.UNKNOWN, "Variant onbekend"))

    private fun CardFinish.label(): String = when (this) {
        CardFinish.NON_HOLO -> "Normaal"
        CardFinish.HOLO -> "Holo"
        CardFinish.REVERSE_HOLO -> "Reverse holo"
        CardFinish.COSMOS_HOLO -> "Cosmos holo"
        CardFinish.FULL_ART -> "Full art"
        CardFinish.UNKNOWN -> ""
    }
}
