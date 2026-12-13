package com.pokecollector.app.scanner

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CardScanReviewScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyResultsOfferManualSearchAndNeverConfirmCandidate() {
        var confirmed: CardCandidate? = null
        var manualSearchRequested = false

        composeRule.setContent {
            CardScanReviewScreen(
                result = ScanResult(
                    candidates = emptyList(),
                    requiresUserConfirmation = true,
                    diagnosticMessage = "Geen kandidaten gevonden."
                ),
                onCandidateConfirmed = { confirmed = it },
                onManualSearch = { manualSearchRequested = true }
            )
        }

        composeRule.onNodeWithText("Geen kandidaten gevonden.").assertIsDisplayed()
        composeRule.onNodeWithText("Niet de juiste kaart? Handmatig zoeken").assertIsDisplayed()
        composeRule.onNodeWithText("Bevestig gekozen kaart").assertDoesNotExist()
        composeRule.onNodeWithText("Niet de juiste kaart? Handmatig zoeken").performClick()

        composeRule.runOnIdle {
            assertEquals(null, confirmed)
            assertEquals(true, manualSearchRequested)
        }
    }

    @Test
    fun candidateRequiresExplicitTapBeforeConfirmationCallback() {
        val candidate = CardCandidate(
            printingId = "sv1-001",
            displayName = "Test Pokémon",
            languageCode = "en",
            similarity = 0.91f,
            evidence = setOf(MatchEvidence.VISUAL_SIMILARITY)
        )
        var confirmed: CardCandidate? = null

        composeRule.setContent {
            CardScanReviewScreen(
                result = ScanResult(listOf(candidate), requiresUserConfirmation = true),
                onCandidateConfirmed = { confirmed = it },
                onManualSearch = {}
            )
        }

        composeRule.runOnIdle { assertEquals(null, confirmed) }
        composeRule.onNodeWithText("Bevestig gekozen kaart").performClick()
        composeRule.runOnIdle { assertEquals(candidate, confirmed) }
    }
}
