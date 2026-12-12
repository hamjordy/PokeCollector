package com.pokecollector.app.scanner

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * HTTPS transport for the private CardCorpus service.
 *
 * The endpoint and short-lived token are injected by the host application;
 * never place a permanent scanner secret in BuildConfig or the APK.
 * The consent callback must represent an explicit user decision for this scan.
 */
class CardCorpusHttpScanner(
    private val endpoint: String,
    private val tokenProvider: suspend () -> String?,
    private val uploadConsent: suspend () -> Boolean,
    private val connectTimeoutMillis: Int = 10_000,
    private val readTimeoutMillis: Int = 30_000
) : CardScanner {

    override suspend fun scan(image: CapturedCardImage): ScanResult {
        require(endpoint.startsWith("https://", ignoreCase = true)) {
            "CardCorpus vereist een beveiligde HTTPS-verbinding."
        }
        require(image.bytes.isNotEmpty()) { "De kaartfoto is leeg." }
        require(image.bytes.size <= MAX_IMAGE_BYTES) { "De kaartfoto is groter dan 8 MiB." }
        require(image.mimeType == "image/jpeg" || image.mimeType == "image/png") {
            "Alleen JPEG- en PNG-foto's worden ondersteund."
        }

        if (!uploadConsent()) {
            return ScanResult(
                candidates = emptyList(),
                requiresUserConfirmation = true,
                diagnosticMessage = "Upload geannuleerd: geen toestemming gegeven."
            )
        }

        val token = tokenProvider()?.takeIf { it.isNotBlank() }
            ?: return unavailable("Geen geldige scanner-toegang beschikbaar.")

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = connectTimeoutMillis
                    readTimeout = readTimeoutMillis
                    doOutput = true
                    instanceFollowRedirects = false
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Cache-Control", "no-store")
                }

                val payload = JSONObject()
                    .put("mime_type", image.mimeType)
                    .put("image_base64", Base64.encodeToString(image.bytes, Base64.NO_WRAP))
                    .toString()
                    .toByteArray(Charsets.UTF_8)

                connection.setFixedLengthStreamingMode(payload.size)
                connection.outputStream.use { it.write(payload) }

                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (status !in 200..299) {
                    return@withContext unavailable(
                        when (status) {
                            401, 403 -> "Geen toegang tot de scanner. Probeer later opnieuw."
                            429 -> "De scanner is tijdelijk te vaak aangeroepen. Probeer later opnieuw."
                            503 -> "AI-herkenning is momenteel niet beschikbaar."
                            else -> "De scanner-server gaf een fout ($status)."
                        }
                    )
                }
                CardCorpusResponseParser.parse(response)
            } catch (_: Exception) {
                unavailable("De scanner kon niet worden bereikt. Zoek de kaart handmatig op.")
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun unavailable(message: String) = ScanResult(
        candidates = emptyList(),
        requiresUserConfirmation = true,
        diagnosticMessage = message
    )

    private companion object {
        const val MAX_IMAGE_BYTES = 8 * 1024 * 1024
    }
}
