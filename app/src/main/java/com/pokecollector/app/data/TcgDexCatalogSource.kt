package com.pokecollector.app.data

import com.pokecollector.app.data.local.CatalogSetEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class TcgDexCatalogSource {
    suspend fun fetchSets(languageCode: String = "en"): List<CatalogSetEntity> =
        withContext(Dispatchers.IO) {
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

    private fun JSONObject.nullableInt(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key).takeIf { it >= 0 } else null
}
