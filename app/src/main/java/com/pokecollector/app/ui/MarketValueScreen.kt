package com.pokecollector.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokecollector.app.data.CollectorRepository
import com.pokecollector.app.domain.model.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val MarketPanel = Color(0xFF121629)
private val MarketMuted = Color(0xFFAAB3C8)

@Composable
fun MarketValueScreen(
    repository: CollectorRepository,
    copies: List<CollectionCopy>,
    printings: List<CardPrinting>,
    observations: List<MarketPriceObservation>
) {
    val scope = rememberCoroutineScope()
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val latest = MarketValueCalculator.latestExactPrices(copies, observations)
    val total = MarketValueCalculator.estimatedTotal(copies, latest)
    val unvaluedQuantity = MarketValueCalculator.unvaluedQuantity(copies, latest)
    val displayPrices = latest.entries.sortedByDescending { it.value.observedAtEpochMillis }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.fillMaxWidth().background(MarketPanel, RoundedCornerShape(18.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("GESCHATTE COLLECTIEWAARDE", color = Color(0xFFB9ADFF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("€" + String.format(Locale.GERMANY, "%.2f", total), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Text("Op basis van de laatst opgeslagen EUR-vraagprijzen. Geen gegarandeerde verkoopopbrengst.", color = MarketMuted, fontSize = 11.sp)
            Text("Prijzen zijn handmatig ingevoerd; er is nog geen live prijsfeed gekoppeld.", color = Color(0xFFFFD27A), fontSize = 10.sp)
            Text("${unvaluedQuantity} kaarten zonder exacte prijs voor hun conditie zijn niet meegerekend.", color = MarketMuted, fontSize = 10.sp)
        }
        Button(onClick = { showDialog = true }, enabled = printings.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("＋ Prijswaarneming toevoegen") }
        if (displayPrices.isEmpty()) Text("Nog geen exacte prijswaarnemingen voor de conditie van je kaarten. Voeg een prijs toe om de waardeberekening te starten.", color = MarketMuted, fontSize = 12.sp)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(displayPrices, key = { it.key.printingId + ":" + (it.key.condition?.name ?: "UNKNOWN") }) { entry ->
                val price = entry.value
                val card = printings.firstOrNull { it.id == price.printingId }
                Column(Modifier.fillMaxWidth().background(MarketPanel, RoundedCornerShape(14.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(card?.cardName ?: "Onbekende kaart", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("€" + String.format(Locale.GERMANY, "%.2f", price.amount) + " • " + price.source, color = Color(0xFF55D6A5), fontSize = 14.sp)
                    Text((card?.setName ?: "Set onbekend") + " • " + (card?.collectorNumber ?: "—") + " • " + (card?.language?.name ?: "Taal onbekend"), color = MarketMuted, fontSize = 10.sp)
                    Text("Vraagprijs • " + (entry.key.condition?.name ?: "Conditie onbekend") + " • " + SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault()).format(Date(price.observedAtEpochMillis)), color = MarketMuted, fontSize = 10.sp)
                }
            }
        }
    }
    if (showDialog) {
        var selectedId by rememberSaveable { mutableStateOf(printings.firstOrNull()?.id.orEmpty()) }
        var amount by rememberSaveable { mutableStateOf("") }
        var source by rememberSaveable { mutableStateOf("Handmatig ingevoerd") }
        var condition by rememberSaveable { mutableStateOf(CardCondition.NEAR_MINT) }
        var cardMenu by remember { mutableStateOf(false) }
        var conditionMenu by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Prijswaarneming toevoegen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        OutlinedButton(onClick = { cardMenu = true }, modifier = Modifier.fillMaxWidth()) { Text(printings.firstOrNull { it.id == selectedId }?.let { it.cardName + " • " + it.setName } ?: "Kies kaart") }
                        DropdownMenu(expanded = cardMenu, onDismissRequest = { cardMenu = false }) {
                            printings.forEach { card -> DropdownMenuItem(text = { Text(card.cardName + " • " + card.setName + " • " + card.language.name) }, onClick = { selectedId = card.id; cardMenu = false }) }
                        }
                    }
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Prijs in EUR") }, singleLine = true)
                    OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text("Prijsbron") }, singleLine = true)
                    Box {
                        OutlinedButton(onClick = { conditionMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("Conditie: ${condition.name}") }
                        DropdownMenu(expanded = conditionMenu, onDismissRequest = { conditionMenu = false }) {
                            CardCondition.entries.forEach { value -> DropdownMenuItem(text = { Text(value.name) }, onClick = { condition = value; conditionMenu = false }) }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = amount.replace(",", ".").toDoubleOrNull()
                    if (parsed != null && parsed >= 0.0 && selectedId.isNotBlank() && source.isNotBlank()) {
                        scope.launch {
                            repository.addPriceObservation(MarketPriceObservation(
                                printingId = selectedId, amount = parsed, currencyCode = "EUR", source = source.trim(),
                                observedAtEpochMillis = System.currentTimeMillis(), condition = condition, variant = "MARKET", basis = "ASKING"
                            ))
                            showDialog = false
                        }
                    }
                }) { Text("Opslaan") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Annuleren") } }
        )
    }
}