package com.pokecollector.app.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

import java.util.Locale

/**
 * Human review surface for parsed scanner candidates.
 * The caller decides what a confirmed candidate does; this component never
 * writes to the collection or treats similarity as a probability.
 */
@Composable
fun CardScanReviewScreen(
    result: ScanResult,
    onCandidateConfirmed: (CardCandidate) -> Unit,
    onManualSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPrintingId by remember(result) {
        mutableStateOf(result.candidates.firstOrNull()?.printingId)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF121629))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("CONTROLEER DE HERKENNING", color = Color(0xFFB9ADFF), style = MaterialTheme.typography.labelLarge)
            Text(
                "Dit zijn mogelijke overeenkomsten, geen zekerheidsscores. Controleer de exacte druk, taal en het kaartnummer.",
                color = Color(0xFFD0D5E4),
                style = MaterialTheme.typography.bodyMedium
            )

            if (result.candidates.isEmpty()) {
                Text(
                    result.diagnosticMessage ?: "Geen kandidaten gevonden. Zoek de kaart handmatig op.",
                    color = Color(0xFFFFC4A8)
                )
            } else {
                result.candidates.forEach { candidate ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedPrintingId == candidate.printingId,
                            onClick = { selectedPrintingId = candidate.printingId }
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(candidate.displayName, color = Color.White)
                            Text(
                                buildString {
                                    append(candidate.printingId)
                                    candidate.languageCode?.let { append(" • ").append(it.uppercase(Locale.ROOT)) }
                                },
                                color = Color(0xFFAAB3C8),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "Gerangschikt op visuele overeenkomst; geen kanspercentage.",
                                color = Color(0xFF9B8CFF),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            Text(
                "Je collectie wordt pas aangepast nadat jij de gekozen kaart op een volgende bevestigingsstap goedkeurt.",
                color = Color(0xFFAAB3C8),
                style = MaterialTheme.typography.bodySmall
            )

            if (result.candidates.isNotEmpty()) {
                Button(
                    onClick = {
                        result.candidates.firstOrNull { it.printingId == selectedPrintingId }
                            ?.let(onCandidateConfirmed)
                    },
                    enabled = selectedPrintingId != null && result.candidates.any { it.printingId == selectedPrintingId },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Bevestig gekozen kaart") }
            }
            TextButton(onClick = onManualSearch, modifier = Modifier.fillMaxWidth()) {
                Text("Niet de juiste kaart? Handmatig zoeken")
            }
        }
    }
}
