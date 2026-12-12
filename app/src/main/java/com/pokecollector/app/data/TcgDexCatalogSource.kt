package com.pokecollector.app.data

import com.pokecollector.app.data.local.CatalogSetEntity
import com.pokecollector.app.data.local.CatalogCardEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class CatalogSetSyncResult(
    val setsByLanguage: Map<String, List<CatalogSetEntity>>,
    val errorsByLanguage: Map<String, String>
)

class TcgDexCatalogSource {
    companion object {
        // TCGdex accepts these official language/locale codes. Some currently have
        // incomplete or empty datasets; the UI reports that instead of hiding it.
        val supportedLanguageCodes = listOf(
            "en", "fr", "es", "es-mx", "de", "it", "pt", "pt-br", "pt-pt",
            "ja", "ko", "zh-tw", "zh-cn", "id", "th", "nl", "pl", "ru"
        )

        fun isSupportedLanguage(languageCode: String): Boolean =
            languageCode in supportedLanguageCodes
    }

    suspend fun fetchSetsForAllLanguages(): CatalogSetSyncResult {
        val sets = linkedMapOf<String, List<CatalogSetEntity>>()
        val errors = linkedMapOf<String, String>()
        for (languageCode in supportedLanguageCodes) {
            try {
                sets[languageCode] = fetchSets(languageCode)
            } catch (error: Exception) {
                errors[languageCode] = error.message ?: "Onbekende fout"
            }
        }
        return CatalogSetSyncResult(sets, errors)
    }

    suspend fun fetchSets(languageCode: String = "en"): List<CatalogSetEntity> {
        require(isSupportedLanguage(languageCode)) { "Unsupported TCGdex language: $languageCode" }
        return withContext(Dispatchers.IO) {
            val url = URL("https://api.tcgdex.net/v2/$languageCode/sets")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "PokeCollector-Android")
            }
            try {
                if (connection.responseCode !in 200..299) {
                    throw IllegalStateException("TCGdex gaf HTTP ${connection.responseCode}")
                }
                val payload = connection.inputStream.bufferedReader().use { it.readText() }
                val array = JSONArray(payload)
                buildList {
                    for (index in 0 until array.length()) {
                        val item = array.getJSONObject(index)
                        val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val count = item.optJSONObject("cardCount")
                        add(
                            CatalogSetEntity(
                                languageCode = languageCode,
                                setId = id,
                                name = item.optString("name", id),
                                officialCardCount = count?.nullableInt("official"),
                                totalCardCount = count?.nullableInt("total"),
                                releaseDate = item.optString("releaseDate").takeIf { it.isNotBlank() && it != "null" }
                            )
                        )
                    }
                }
            } finally {
                connection.disconnect()
            }
        }
    }

    suspend fun fetchCardsForSet(languageCode: String, setId: String): List<CatalogCardEntity> {
        require(isSupportedLanguage(languageCode)) { "Unsupported TCGdex language: $languageCode" }
        require(setId.isNotBlank() && setId.length <= 128) { "Invalid set ID" }
        return withContext(Dispatchers.IO) {
            val encodedSetId = java.net.URLEncoder.encode(setId, "UTF-8").replace("+", "%20")
            val url = URL("https://api.tcgdex.net/v2/$languageCode/sets/$encodedSetId")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 25_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "PokeCollector-Android")
            }
            try {
                if (connection.responseCode !in 200..299) {
                    throw IllegalStateException("TCGdex gaf HTTP ${connection.responseCode}")
                }
                val payload = connection.inputStream.bufferedReader().use { it.readText() }
                val cards = JSONObject(payload).optJSONArray("cards") ?: JSONArray()
                buildList {
                    for (index in 0 until cards.length()) {
                        val item = cards.getJSONObject(index)
                        val cardId = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                        add(CatalogCardEntity(
                            languageCode = languageCode,
                            cardId = cardId,
                            setId = setId,
                            localId = item.optString("localId"),
                            name = item.optString("name", cardId),
                            imageUrl = item.optString("image").takeIf { it.isNotBlank() && it != "null" }
                        ))
                    }
                }
            } finally {
                connection.disconnect()
            }
        }
    }

    suspend fun fetchCardDetails(languageCode: String, cardId: String, setId: String): CatalogCardEntity {
        require(isSupportedLanguage(languageCode)) { "Unsupported TCGdex language: $languageCode" }
        require(cardId.isNotBlank() && cardId.length <= 160) { "Invalid card ID" }
        require(setId.isNotBlank() && setId.length <= 128) { "Invalid set ID" }
        return withContext(Dispatchers.IO) {
            val encodedCardId = java.net.URLEncoder.encode(cardId, "UTF-8").replace("+", "%20")
            val url = URL("https://api.tcgdex.net/v2/$languageCode/cards/$encodedCardId")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 25_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "PokeCollector-Android")
            }
            try {
                if (connection.responseCode !in 200..299) {
                    throw IllegalStateException("TCGdex gaf HTTP ${connection.responseCode}")
                }
                val card = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                val types = card.optJSONArray("types")?.toStringArray()?.joinToString(", ")
                CatalogCardEntity(
                    languageCode = languageCode,
                    cardId = card.optString("id", cardId),
                    setId = setId,
                    localId = card.optString("localId"),
                    name = card.optString("name", cardId),
                    imageUrl = card.optString("image").takeIf { it.isNotBlank() && it != "null" },
                    category = card.optString("category").takeIf { it.isNotBlank() && it != "null" },
                    rarity = card.optString("rarity").takeIf { it.isNotBlank() && it != "null" },
                    hp = card.optString("hp").takeIf { it.isNotBlank() && it != "null" },
                    types = types,
                    illustrator = card.optString("illustrator").takeIf { it.isNotBlank() && it != "null" },
                    stage = card.optString("stage").takeIf { it.isNotBlank() && it != "null" },
                    suffix = card.optString("suffix").takeIf { it.isNotBlank() && it != "null" },
                    variantsJson = card.optJSONObject("variants")?.toString()
                )
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun JSONArray.toStringArray(): List<String> =
        buildList { for (index in 0 until length()) add(optString(index)) }

    private fun JSONObject.nullableInt(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key).takeIf { it >= 0 } else null
}
