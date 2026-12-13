package com.pokecollector.app.scanner

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardCorpusHttpScannerConsentTest {
    @Test
    fun deniedConsentStopsBeforeRequestingTokenOrUploadingPhoto() = runBlocking {
        var consentRequested = false
        var tokenRequested = false
        val scanner = CardCorpusHttpScanner(
            endpoint = "https://127.0.0.1:1/scan",
            tokenProvider = {
                tokenRequested = true
                "test-token"
            },
            uploadConsent = {
                consentRequested = true
                false
            }
        )

        val result = scanner.scan(CapturedCardImage(byteArrayOf(1, 2, 3)))

        assertTrue(consentRequested)
        assertFalse(tokenRequested)
        assertTrue(result.candidates.isEmpty())
        assertTrue(result.requiresUserConfirmation)
        assertEquals("Upload geannuleerd: geen toestemming gegeven.", result.diagnosticMessage)
    }

    @Test
    fun insecureEndpointIsRejectedBeforeConsentOrNetworkAccess() = runBlocking {
        var consentRequested = false
        val scanner = CardCorpusHttpScanner(
            endpoint = "http://127.0.0.1:1/scan",
            tokenProvider = { "test-token" },
            uploadConsent = {
                consentRequested = true
                true
            }
        )

        try {
            scanner.scan(CapturedCardImage(byteArrayOf(1, 2, 3)))
            throw AssertionError("An insecure endpoint must be rejected.")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("HTTPS"))
        }

        assertFalse(consentRequested)
    }
}
