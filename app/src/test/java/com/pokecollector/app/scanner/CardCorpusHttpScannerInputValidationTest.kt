package com.pokecollector.app.scanner

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardCorpusHttpScannerInputValidationTest {
    @Test
    fun emptyPhotoIsRejectedBeforeConsent() = runBlocking {
        assertRejectedBeforeConsent(CapturedCardImage(byteArrayOf()))
    }

    @Test
    fun photoLargerThanEightMiBIsRejectedBeforeConsent() = runBlocking {
        assertRejectedBeforeConsent(CapturedCardImage(ByteArray(8 * 1024 * 1024 + 1)))
    }

    @Test
    fun unsupportedMimeTypeIsRejectedBeforeConsent() = runBlocking {
        assertRejectedBeforeConsent(
            CapturedCardImage(byteArrayOf(1, 2, 3), mimeType = "image/webp")
        )
    }

    private suspend fun assertRejectedBeforeConsent(image: CapturedCardImage) {
        var consentRequested = false
        val scanner = CardCorpusHttpScanner(
            endpoint = "https://127.0.0.1:1/scan",
            tokenProvider = { "test-token" },
            uploadConsent = {
                consentRequested = true
                true
            }
        )

        try {
            scanner.scan(image)
            throw AssertionError("Invalid image input must be rejected.")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().isNotBlank())
        }

        assertFalse("Consent must not be requested for invalid image input.", consentRequested)
    }
}
