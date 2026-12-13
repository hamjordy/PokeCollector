package com.pokecollector.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.Room
import com.pokecollector.app.data.CollectorRepository
import com.pokecollector.app.data.CatalogRepository
import com.pokecollector.app.data.TcgDexCatalogSource
import com.pokecollector.app.scanner.ScannerCaptureScreen
import com.pokecollector.app.ui.MarketValueScreen
import com.pokecollector.app.data.local.PokeCollectorDatabase
import com.pokecollector.app.domain.model.CardLanguage
import com.pokecollector.app.domain.model.CardCondition
import com.pokecollector.app.domain.model.CardFinish
import com.pokecollector.app.domain.model.CardEdition
import com.pokecollector.app.domain.model.CardPrinting
import com.pokecollector.app.domain.model.CollectionCopy
import com.pokecollector.app.domain.model.MarketPriceObservation
import com.pokecollector.app.domain.model.WishlistEntry
import com.pokecollector.app.domain.model.CatalogCoverageAuditor
import com.pokecollector.app.domain.model.CatalogPrintingVariants
import kotlinx.coroutines.launch
import java.util.UUID

private val CollectorNavy = Color(0xFF080A14)
private val CollectorPanel = Color(0xFF121629)
private val CollectorAccent = Color(0xFF956BFF)
private val CollectorMuted = Color(0xFFAAB3C8)

private fun CardLanguage.toTcgDexCode(): String? = when (this) {
    CardLanguage.ENGLISH -> "en"
    CardLanguage.JAPANESE -> "ja"
    CardLanguage.SIMPLIFIED_CHINESE -> "zh-cn"
    CardLanguage.TRADITIONAL_CHINESE -> "zh-tw"
    CardLanguage.KOREAN -> "ko"
    CardLanguage.THAI -> "th"
    CardLanguage.INDONESIAN -> "id"
    CardLanguage.FRENCH -> "fr"
    CardLanguage.GERMAN -> "de"
    CardLanguage.ITALIAN -> "it"
    CardLanguage.SPANISH -> "es"
    CardLanguage.LATIN_AMERICAN_SPANISH -> "es-mx"
    CardLanguage.PORTUGUESE -> "pt-br"
    CardLanguage.DUTCH -> "nl"
    CardLanguage.RUSSIAN -> "ru"
    CardLanguage.POLISH -> "pl"
    CardLanguage.UNKNOWN -> null
}

private data class SetSummary(
    val name: String,
    val ownedUnique: Int,
    val copies: Int,
    val languageCode: String?,
    val expectedTotal: Int?,
    val missing: Int?,
    val missingCards: List<Pair<String, String>>
)

class MainActivity : ComponentActivity() {
    private lateinit var repository: CollectorRepository
    private lateinit var catalogDao: com.pokecollector.app.data.local.CatalogSetDao
    private lateinit var catalogCardDao: com.pokecollector.app.data.local.CatalogCardDao
    private lateinit var catalogRepository: CatalogRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = Room.databaseBuilder(
            applicationContext,
            PokeCollectorDatabase::class.java,
            "pokecollector.db"
        ).addMigrations(PokeCollectorDatabase.MIGRATION_1_2, PokeCollectorDatabase.MIGRATION_2_3, PokeCollectorDatabase.MIGRATION_3_4, PokeCollectorDatabase.MIGRATION_4_5, PokeCollectorDatabase.MIGRATION_5_6, PokeCollectorDatabase.MIGRATION_6_7).build()
        repository = CollectorRepository(database.collectorDao())
        catalogDao = database.catalogSetDao()
        catalogCardDao = database.catalogCardDao()
        catalogRepository = CatalogRepository(TcgDexCatalogSource(), catalogDao, catalogCardDao)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = CollectorAccent,
                background = CollectorNavy,
                surface = CollectorPanel,
                onPrimary = Color.White,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                PokéCollectorHome(repository, catalogDao, catalogCardDao, catalogRepository)
            }
        }
    }
}

@Composable
private fun PokéCollectorHome(repository: CollectorRepository, catalogDao: com.pokecollector.app.data.local.CatalogSetDao, catalogCardDao: com.pokecollector.app.data.local.CatalogCardDao, catalogRepository: CatalogRepository) {
    val copies by repository.collectionCopies.collectAsState(initial = emptyList())
    val printings by repository.printings.collectAsState(initial = emptyList())
    val collectionSummary by repository.collectionSummary.collectAsState(initial = emptyList())
    val wishlist by repository.wishlist.collectAsState(initial = emptyList())
    val priceObservations by repository.priceObservations.collectAsState(initial = emptyList())
    val catalogSets by catalogDao.observeCatalogSets().collectAsState(initial = emptyList())
    val catalogCards by catalogCardDao.observeCatalogCards().collectAsState(initial = emptyList())
    val printingsById = remember(printings) { printings.associateBy { it.id } }
    val catalogSetsByKey = remember(catalogSets) { catalogSets.associateBy { it.languageCode + "-" + it.setId } }
    val catalogCardsBySet = remember(catalogCards) { catalogCards.groupBy { it.languageCode + "-" + it.setId } }
    val catalogueCoverage = remember(catalogSets, catalogCards) {
        CatalogCoverageAuditor.summarize(CatalogCoverageAuditor.audit(catalogSets, catalogCards))
    }
    val scope = rememberCoroutineScope()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var copyToDelete by remember { mutableStateOf<CollectionCopy?>(null) }
    var copyForNotes by remember { mutableStateOf<CollectionCopy?>(null) }
    var notesDraft by rememberSaveable { mutableStateOf("") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMode by rememberSaveable { mutableStateOf("Alles") }
    var sortMode by rememberSaveable { mutableStateOf("Naam") }
    var activeSection by rememberSaveable { mutableStateOf("Collectie") }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var catalogSyncing by rememberSaveable { mutableStateOf(false) }
    var catalogMessage by rememberSaveable { mutableStateOf("") }
    var selectedCatalogSetId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedCatalogLanguageCode by rememberSaveable { mutableStateOf("en") }
    var expandedMissingSet by rememberSaveable { mutableStateOf<String?>(null) }
    var scanCaptureMessage by rememberSaveable { mutableStateOf("") }

    val filteredCopies = remember(copies, printingsById, searchQuery, filterMode, sortMode) {
        // A printing is a duplicate when the total owned quantity exceeds one,
        // including separate collection rows for the same exact printing.
        val duplicatePrintingIds = copies
            .groupingBy { it.printingId }
            .fold(0) { total, copy -> total + copy.quantity }
            .filterValues { it > 1 }
            .keys
        val matching = copies.filter { copy ->
            val printing = printingsById[copy.printingId]
            val query = searchQuery.trim()
            val matchesSearch = query.isBlank() || printing?.let {
                it.cardName.contains(query, ignoreCase = true) ||
                    it.setName.contains(query, ignoreCase = true) ||
                    it.collectorNumber.contains(query, ignoreCase = true) ||
                    it.language.name.contains(query, ignoreCase = true) ||
                    it.finish.name.contains(query, ignoreCase = true) ||
                    it.edition.name.contains(query, ignoreCase = true) ||
                    it.printingVariant.orEmpty().contains(query, ignoreCase = true) ||
                    copy.condition.name.contains(query, ignoreCase = true) ||
                    copy.notes.orEmpty().contains(query, ignoreCase = true)
            } == true
            val matchesFilter = when (filterMode) {
                "Favorieten" -> copy.isFavorite
                "Met notitie" -> !copy.notes.isNullOrBlank()
                "Zonder notitie" -> copy.notes.isNullOrBlank()
                "Dubbele exemplaren" -> copy.printingId in duplicatePrintingIds
                "Ontbrekende gegevens" -> printing == null ||
                    copy.condition == CardCondition.UNKNOWN ||
                    printing.language == CardLanguage.UNKNOWN ||
                    printing.finish == CardFinish.UNKNOWN ||
                    printing.edition == CardEdition.UNKNOWN ||
                    printing.collectorNumber.isBlank()
                "Volledige kaartgegevens" -> printing != null &&
                    copy.condition != CardCondition.UNKNOWN &&
                    printing.language != CardLanguage.UNKNOWN &&
                    printing.finish != CardFinish.UNKNOWN &&
                    printing.edition != CardEdition.UNKNOWN &&
                    printing.collectorNumber.isNotBlank()
                else -> true
            }
            matchesSearch && matchesFilter
        }
        when (sortMode) {
            "Set" -> matching.sortedWith(compareBy<CollectionCopy> { copy -> printingsById[copy.printingId]?.setName?.lowercase().orEmpty() }.thenBy { copy -> printingsById[copy.printingId]?.cardName?.lowercase().orEmpty() })
            "Kaartnummer" -> matching.sortedWith(
                compareBy<CollectionCopy> { copy -> printingsById[copy.printingId]?.collectorNumber.orEmpty() }
                    .thenBy { copy -> printingsById[copy.printingId]?.cardName?.lowercase().orEmpty() }
            )
            "Aantal (laag-hoog)" -> matching.sortedBy { it.quantity }
            "Aantal (hoog-laag)" -> matching.sortedByDescending { it.quantity }
            else -> matching.sortedBy { copy -> printingsById[copy.printingId]?.cardName?.lowercase().orEmpty() }
        }
    }

    val totalCards = copies.sumOf { it.quantity }
    // Count only exact printings that have at least one owned copy.
    val ownedPrintingIds = collectionSummary.map { it.printingId }.toSet()
    val ownedPrintings = printings.filter { it.id in ownedPrintingIds }
    val uniqueSets = ownedPrintings.map { it.setId }.distinct().size

    Surface(modifier = Modifier.fillMaxSize(), color = CollectorNavy) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("POKÉCOLLECTOR", color = CollectorAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("COLLECTOR EDITION", color = CollectorMuted, fontSize = 9.sp, letterSpacing = 1.8.sp)
                }
                Text("●  PRIVÉCOLLECTIE", color = Color(0xFF55D6A5), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }

            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF292052), Color(0xFF14243B), Color(0xFF101827))),
                        RoundedCornerShape(24.dp)
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("COLLECTOR DASHBOARD", color = Color(0xFFB9ADFF), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
                Text("Jouw collectie.\nJouw verzameling.", color = Color.White, fontSize = 25.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold)
                Text("Elke kaart, print en set overzichtelijk bij elkaar.", color = Color(0xFFD0D5E4), fontSize = 12.sp)
                Text("VERZAMEL  •  ONTDEK  •  BEHEER", color = Color(0xFF9B8CFF), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SummaryTile("KAARTEN IN COLLECTIE", totalCards.toString(), Modifier.weight(1f))
                    SummaryTile("SETS VERZAMELD", uniqueSets.toString(), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SummaryTile("VERLANGLIJST", wishlist.size.toString(), Modifier.weight(1f))
                    SummaryTile("UNIEKE PRINTS IN BEZIT", collectionSummary.size.toString(), Modifier.weight(1f))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("Collectie", "Catalogus", "Sets", "Scanner", "Verlanglijst", "Waarde").forEach { section ->
                    if (activeSection == section) {
                        Button(onClick = { activeSection = section }) { Text(section) }
                    } else {
                        OutlinedButton(onClick = { activeSection = section }) { Text(section) }
                    }
                }
            }

            if (activeSection == "Scanner") {
                ScannerCaptureScreen(
                    onImageCaptured = { image ->
                        scanCaptureMessage = "Foto vastgelegd (${image.bytes.size} bytes). Kaartidentificatie volgt zodra CardCorpus is aangesloten."
                    }
                )
                if (scanCaptureMessage.isNotBlank()) {
                    Text(scanCaptureMessage, color = CollectorAccent, fontSize = 12.sp)
                }
            }

            if (activeSection != "Scanner") {
            if (activeSection == "Collectie") {
                Column(
                    modifier = Modifier.fillMaxWidth().background(
                        Brush.linearGradient(listOf(Color(0xFF211A3F), Color(0xFF151D32))),
                        RoundedCornerShape(18.dp)
                    ).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("MIJN KAARTEN", color = Color(0xFFB9ADFF), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Text("$totalCards kaarten • ${collectionSummary.size} unieke prints", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Beheer je exemplaren, talen, afwerkingen en condities.", color = CollectorMuted, fontSize = 11.sp)
                }
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CollectorAccent)
                ) {
                    Text("＋  Kaart handmatig toevoegen", fontWeight = FontWeight.Bold)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(when (activeSection) { "Collectie" -> "JOUW VERZAMELING"; "Sets" -> "JOUW SETS"; "Catalogus" -> "KAARTENCATALOGUS"; "Waarde" -> "MARKTWAARDE COLLECTIE"; else -> "JOUW VERLANGLIJST" }, color = CollectorMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text(when (activeSection) { "Collectie" -> "${copies.size} vermeldingen"; "Sets" -> "${printings.map { it.setId }.distinct().size} sets"; "Catalogus" -> "${catalogSets.size} sets"; "Waarde" -> "${priceObservations.size} prijswaarnemingen"; else -> "${wishlist.size} kaarten" }, color = CollectorMuted, fontSize = 11.sp)
            }

            if (activeSection == "Waarde") {
                MarketValueScreen(repository, copies, printings, priceObservations)
            }

            if (activeSection == "Collectie") {
                OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Zoek op kaart, set, nummer of taal") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(onClick = { filterMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text("Filter: $filterMode") }
                    DropdownMenu(expanded = filterMenuExpanded, onDismissRequest = { filterMenuExpanded = false }) {
                        listOf("Alles", "Favorieten", "Met notitie", "Zonder notitie", "Dubbele exemplaren", "Ontbrekende gegevens", "Volledige kaartgegevens").forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { filterMode = option; filterMenuExpanded = false }) }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(onClick = { sortMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text("Sorteer: $sortMode") }
                    DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                        listOf("Naam", "Set", "Kaartnummer", "Aantal (laag-hoog)", "Aantal (hoog-laag)").forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { sortMode = option; sortMenuExpanded = false }) }
                    }
                }
            }
            }

            if (activeSection == "Catalogus") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Zoek set, kaart, nummer of taal") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Button(
                    onClick = {
                        scope.launch {
                            catalogSyncing = true
                            catalogMessage = "Setcatalogi in alle ondersteunde talen ophalen…"
                            try {
                                val result = catalogRepository.syncAllSets()
                                val totalSets = result.setsByLanguage.values.sumOf { it.size }
                                val populated = result.setsByLanguage.filterValues { it.isNotEmpty() }.keys
                                val empty = result.setsByLanguage.filterValues { it.isEmpty() }.keys
                                catalogMessage = buildString {
                                    append("$totalSets sets bijgewerkt in ${populated.size} talen: ${populated.joinToString()}.")
                                    if (empty.isNotEmpty()) append(" Geen setdata: ${empty.joinToString()}.")
                                    if (result.errorsByLanguage.isNotEmpty()) append(" Fouten: " + result.errorsByLanguage.keys.joinToString() + ".")
                                }
                            } catch (error: Exception) {
                                catalogMessage = "Synchronisatie mislukt: " + (error.message ?: "onbekende fout")
                            } finally {
                                catalogSyncing = false
                            }
                        }
                    },
                    enabled = !catalogSyncing,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (catalogSyncing) "Bezig met synchroniseren…" else "Synchroniseer alle ondersteunde TCGdex-taal- en regiocatalogi") }
                Column(
                    modifier = Modifier.fillMaxWidth().background(CollectorPanel, RoundedCornerShape(14.dp)).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("CATALOGUSDEKKING", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("${catalogueCoverage.totalSets} sets • ${catalogueCoverage.syncedSets} met kaartdata • ${catalogueCoverage.completeSets} volledig volgens API-telling", color = CollectorMuted, fontSize = 11.sp)
                    Text("${catalogueCoverage.incompleteSets} onvolledig • ${catalogueCoverage.unknownCountSets} zonder verwachte telling • ${catalogueCoverage.totalCachedCards}/${catalogueCoverage.totalExpectedCards} kaarten", color = CollectorMuted, fontSize = 11.sp)
                    Text("Details: ${catalogueCoverage.detailedCards} • variantinformatie: ${catalogueCoverage.cardsWithVariantData}", color = CollectorAccent, fontSize = 11.sp)
                    Text("Volledig betekent: kaartlijst komt overeen met de TCGdex-telling. Dit bewijst niet dat iedere regionale of speciale drukvariant bestaat.", color = CollectorMuted, fontSize = 10.sp)
                }
                var languageMenuExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { languageMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Catalogustaal: ${selectedCatalogLanguageCode.uppercase()}")
                    }
                    DropdownMenu(expanded = languageMenuExpanded, onDismissRequest = { languageMenuExpanded = false }) {
                        catalogSets.map { it.languageCode }.distinct().sorted().forEach { language ->
                            DropdownMenuItem(
                                text = { Text(language.uppercase()) },
                                onClick = { selectedCatalogLanguageCode = language; selectedCatalogSetId = null; languageMenuExpanded = false }
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        scope.launch {
                            catalogSyncing = true
                            val languageSets = catalogSets.filter { it.languageCode == selectedCatalogLanguageCode }
                            var loaded = 0
                            var failed = 0
                            try {
                                languageSets.forEachIndexed { index, set ->
                                    catalogMessage = "Kaartlijsten ophalen: ${index + 1}/${languageSets.size} • ${set.name}"
                                    try {
                                        val cards = catalogRepository.syncCardsForSet(set.languageCode, set.setId)
                                        loaded += cards.size
                                    } catch (_: Exception) {
                                        failed++
                                    }
                                }
                                catalogMessage = "${loaded} kaartvermeldingen opgeslagen voor ${selectedCatalogLanguageCode.uppercase()} • ${failed} sets mislukt."
                            } finally {
                                catalogSyncing = false
                            }
                        }
                    },
                    enabled = !catalogSyncing && catalogSets.any { it.languageCode == selectedCatalogLanguageCode },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (catalogSyncing) "Kaartlijsten synchroniseren…" else "Synchroniseer alle kaartlijsten voor deze taal") }
                if (catalogMessage.isNotBlank()) Text(catalogMessage, color = CollectorMuted, fontSize = 12.sp)
                if (catalogSets.isEmpty()) {
                    Text("Nog geen catalogusdata. Synchroniseer om beschikbare sets op te halen.", color = CollectorMuted, fontSize = 13.sp)
                } else {
                    val matchingSets = catalogSets.filter { set ->
                        val query = searchQuery.trim()
                        query.isBlank() || set.name.contains(query, true) ||
                            set.setId.contains(query, true) || set.languageCode.contains(query, true)
                    }
                    val cachedCardsBySet = remember(catalogCardsBySet) {
                        catalogCardsBySet.mapValues { (_, cards) -> cards.size }
                    }
                    if (matchingSets.isEmpty()) {
                        Text("Geen sets gevonden voor deze zoekopdracht.", color = CollectorMuted, fontSize = 12.sp)
                    }
                    LazyColumn(modifier = Modifier.fillMaxWidth().weight(if (selectedCatalogSetId == null) 1f else 0.45f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(matchingSets, key = { it.languageCode + "-" + it.setId }) { set ->
                            Column(modifier = Modifier.fillMaxWidth().background(CollectorPanel, RoundedCornerShape(14.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(set.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text("TCGdex • " + set.setId + " • " + set.languageCode.uppercase(), color = CollectorMuted, fontSize = 11.sp)
                                Text("Kaarten: " + (set.totalCardCount?.toString() ?: set.officialCardCount?.toString() ?: "onbekend") + " • Release: " + (set.releaseDate ?: "onbekend"), color = CollectorMuted, fontSize = 12.sp)
                                val cachedCount = cachedCardsBySet[set.languageCode + "-" + set.setId] ?: 0
                                Text("Lokaal opgeslagen: $cachedCount kaarten • Taal: ${set.languageCode.uppercase()}", color = CollectorMuted, fontSize = 11.sp)
                                TextButton(onClick = {
                                    scope.launch {
                                        selectedCatalogSetId = set.setId
                                        selectedCatalogLanguageCode = set.languageCode
                                        catalogMessage = "Kaarten van ${set.name} ophalen…"
                                        try {
                                            val cards = catalogRepository.syncCardsForSet(set.languageCode, set.setId)
                                            catalogMessage = "${cards.size} kaarten van ${set.name} lokaal opgeslagen."
                                        } catch (error: Exception) {
                                            catalogMessage = "Kaarten ophalen mislukt: " + (error.message ?: "onbekende fout")
                                        }
                                    }
                                }) { Text(if (selectedCatalogSetId == set.setId) "Kaarten geselecteerd ✓" else "Kaarten laden / bekijken") }
                            }
                        }
                    }
                    val selectedCards = catalogCards.filter { card ->
                        val query = searchQuery.trim()
                        val matchesQuery = query.isNotBlank() && (
                            card.name.contains(query, ignoreCase = true) ||
                                card.localId.contains(query, ignoreCase = true) ||
                                card.cardId.contains(query, ignoreCase = true) ||
                                card.setId.contains(query, ignoreCase = true)
                        )
                        val matchesSelectedSet = selectedCatalogSetId != null &&
                            card.languageCode == selectedCatalogLanguageCode &&
                            card.setId == selectedCatalogSetId
                        (matchesQuery && card.languageCode == selectedCatalogLanguageCode) || matchesSelectedSet
                    }
                    if (selectedCatalogSetId != null || searchQuery.isNotBlank()) {
                        Text(
                            if (searchQuery.isNotBlank() && selectedCatalogSetId == null)
                                "ZOEKRESULTATEN IN ALLE LOKAAL OPGESLAGEN KAARTEN"
                            else "KAARTEN IN GESELECTEERDE SET",
                            color = CollectorMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold
                        )
                        if (selectedCards.isEmpty()) {
                            Text(
                                if (searchQuery.isNotBlank())
                                    "Geen lokaal opgeslagen kaarten gevonden. Laad eerst de kaartlijsten van sets in deze taal."
                                else "Nog geen kaarten geladen voor deze set.",
                                color = CollectorMuted, fontSize = 12.sp
                            )
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(selectedCards, key = { it.languageCode + "-" + it.cardId }) { card ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().background(CollectorPanel, RoundedCornerShape(14.dp)).padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AsyncImage(
                                            model = card.imageUrl?.let { if (it.endsWith(".webp") || it.endsWith(".png")) it else "$it/high.webp" },
                                            contentDescription = "Kaartafbeelding van ${card.name}",
                                            modifier = Modifier.size(width = 76.dp, height = 106.dp).background(Color(0xFF202941), RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Fit
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(card.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            Text("#${card.localId} • ${card.category ?: "Type onbekend"}", color = CollectorMuted, fontSize = 10.sp)
                                            Text(card.rarity ?: "Zeldzaamheid onbekend", color = Color(0xFFD8C17B), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                             card.variantsJson?.let { raw ->
    val flags = runCatching { org.json.JSONObject(raw) }.getOrNull()
    val labels = listOf("firstEdition" to "1st Edition", "normal" to "Normaal", "holo" to "Holo", "reverse" to "Reverse holo", "wPromo" to "W-Promo")
        .filter { (key, _) -> flags?.optBoolean(key, false) == true }.map { it.second }
    if (labels.isNotEmpty()) Text("Prints: " + labels.joinToString(" • "), color = CollectorAccent, fontSize = 9.sp)
}
                                            if (card.hp != null || card.types != null || card.illustrator != null) {
                                                Text(listOfNotNull(card.hp?.let { "HP $it" }, card.types, card.stage, card.illustrator?.let { "Illustrator: $it" }).joinToString(" • "), color = CollectorMuted, fontSize = 9.sp)
                                            }
                                        }
                                        Column {
                                        TextButton(onClick = {
                                            scope.launch {
                                                catalogMessage = "Details van ${card.name} ophalen…"
                                                try {
                                                    val details = catalogRepository.saveCardDetails(card.languageCode, card.cardId, card.setId)
                                                    catalogMessage = "Kaartdetails van ${card.name} opgeslagen."
                                                } catch (error: Exception) {
                                                    catalogMessage = "Details ophalen mislukt: " + (error.message ?: "onbekende fout")
                                                }
                                            }
                                        }) { Text(if (card.rarity != null || card.category != null) "Details" else "Laden") }
                                        CatalogPrintingVariants.parse(card.variantsJson).forEach { catalogVariant ->
                                            TextButton(onClick = {
                                                scope.launch {
                                                    val language = when (card.languageCode.lowercase()) {
                                                        "ja" -> CardLanguage.JAPANESE
                                                        "zh-cn" -> CardLanguage.SIMPLIFIED_CHINESE
                                                        "zh-tw" -> CardLanguage.TRADITIONAL_CHINESE
                                                        "ko" -> CardLanguage.KOREAN
                                                        "th" -> CardLanguage.THAI
                                                        "id" -> CardLanguage.INDONESIAN
                                                        "fr" -> CardLanguage.FRENCH
                                                        "de" -> CardLanguage.GERMAN
                                                        "it" -> CardLanguage.ITALIAN
                                                        "es" -> CardLanguage.SPANISH
                                                        "es-mx" -> CardLanguage.LATIN_AMERICAN_SPANISH
                                                        "pt", "pt-br", "pt-pt" -> CardLanguage.PORTUGUESE
                                                        "nl" -> CardLanguage.DUTCH
                                                        "ru" -> CardLanguage.RUSSIAN
                                                        "pl" -> CardLanguage.POLISH
                                                        else -> CardLanguage.ENGLISH
                                                    }
                                                    val variantId = catalogVariant.identity.lowercase()
                                                        .replace(Regex("[^a-z0-9]+"), "-").trim('-')
                                                    val printingId = "tcgdex:${card.languageCode}:${card.cardId}:$variantId"
                                                    val setName = catalogSetsByKey[card.languageCode + "-" + card.setId]?.name ?: card.setId
                                                    val printing = CardPrinting(
                                                        id = printingId,
                                                        cardName = card.name,
                                                        setId = "${card.languageCode}:${card.setId}",
                                                        setName = setName,
                                                        collectorNumber = card.localId,
                                                        language = language,
                                                        rarity = card.rarity,
                                                        finish = catalogVariant.finish,
                                                        edition = catalogVariant.edition,
                                                        sourceIds = mapOf("tcgdex" to card.cardId),
                                                        printingVariant = catalogVariant.label
                                                    )
                                                    repository.addToCollection(
                                                        printing,
                                                        CollectionCopy(copyId = UUID.randomUUID().toString(), printingId = printingId)
                                                    )
                                                    catalogMessage = "${card.name} (${catalogVariant.label}) toegevoegd aan je collectie."
                                                }
                                            }) { Text("＋ ${catalogVariant.label}") }
                                        }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activeSection == "Sets") {
                val setSummaries = printings.groupBy { "${it.language.toTcgDexCode() ?: "unknown"}:${it.setId}" }.map { (setKey, setPrintings) ->
                    val setId = setPrintings.first().setId
                    val languageCode = setPrintings.first().language.toTcgDexCode()
                    val setPrintingIds = setPrintings.mapTo(mutableSetOf()) { it.id }
                    val setCopies = copies.filter { it.printingId in setPrintingIds }
                    val catalogSet = catalogSetsByKey[(languageCode ?: "unknown") + "-" + setId]
                    val expectedCards = catalogCardsBySet[(languageCode ?: "unknown") + "-" + setId]
                        ?.distinctBy { it.localId }.orEmpty()
                    val ownedNumbers = setPrintings.map { it.collectorNumber }.toSet()
                    val ownedInCatalog = expectedCards.count { it.localId in ownedNumbers }
                    SetSummary(
                        name = setPrintings.first().setName,
                        ownedUnique = if (expectedCards.isNotEmpty()) ownedInCatalog else ownedNumbers.size,
                        copies = setCopies.sumOf { it.quantity },
                        languageCode = catalogSet?.languageCode,
                        expectedTotal = expectedCards.size.takeIf { it > 0 },
                        missing = expectedCards.size.minus(ownedInCatalog).takeIf { expectedCards.isNotEmpty() },
                        missingCards = expectedCards.filter { it.localId !in ownedNumbers }
                            .sortedBy { it.localId.toIntOrNull() ?: Int.MAX_VALUE }
                            .map { it.localId to it.name }
                    )
                }.sortedBy { it.name.lowercase() }
                if (setSummaries.isEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth().background(CollectorPanel, RoundedCornerShape(18.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Nog geen sets in je collectie.", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("Voeg kaarten toe om hier automatisch je sets te verzamelen.", color = CollectorMuted, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(setSummaries, key = { it.name + (it.languageCode ?: "manual") }) { summary ->
                            Column(modifier = Modifier.fillMaxWidth().background(CollectorPanel, RoundedCornerShape(16.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(summary.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    summary.languageCode?.let { Text(it.uppercase(), color = Color(0xFFD8C17B), fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                }
                                if (summary.expectedTotal != null && summary.missing != null) {
                                    val percentage = (summary.ownedUnique * 100) / summary.expectedTotal
                                    Text("$percentage% voltooid", color = CollectorAccent, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                    Text("${summary.ownedUnique} van ${summary.expectedTotal} verschillende cataloguskaarten • nog ${summary.missing} te verzamelen", color = CollectorMuted, fontSize = 12.sp)
                                } else {
                                    Text("${summary.ownedUnique} unieke kaartnummers geregistreerd", color = CollectorMuted, fontSize = 13.sp)
                                    Text("Laad eerst de volledige kaartlijst van deze set in de catalogus om de voortgang betrouwbaar te berekenen.", color = CollectorAccent, fontSize = 11.sp)
                                }
                                Text("${summary.copies} kaarten inclusief dubbele exemplaren", color = CollectorMuted, fontSize = 12.sp)
                                if (summary.missingCards.isNotEmpty()) {
                                    val setKey = summary.name + (summary.languageCode ?: "manual")
                                    TextButton(onClick = {
                                        expandedMissingSet = if (expandedMissingSet == setKey) null else setKey
                                    }) {
                                        Text(if (expandedMissingSet == setKey) "Verberg ontbrekende kaarten" else "Toon ontbrekende kaarten (${summary.missingCards.size})")
                                    }
                                    if (expandedMissingSet == setKey) {
                                        summary.missingCards.forEach { (number, name) ->
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("#$number  $name", color = CollectorMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                                Text("ONTBREEKT", color = Color(0xFFD8C17B), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activeSection == "Verlanglijst") {
                if (wishlist.isEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth().background(CollectorPanel, RoundedCornerShape(18.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Je verlanglijst is nog leeg.", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("Voeg vanuit je collectie kaarten toe die je extra zoekt.", color = CollectorMuted, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(wishlist, key = { it.printingId }) { entry ->
                            val printing = printingsById[entry.printingId]
                            if (printing != null) {
                                Column(modifier = Modifier.fillMaxWidth().background(CollectorPanel, RoundedCornerShape(16.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(printing.cardName, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${printing.setName} • ${printing.collectorNumber} • ${printing.language.name.lowercase().replace('_', ' ')}", color = CollectorMuted, fontSize = 12.sp)
                                    Text("Gewenst aantal: ${entry.targetQuantity} • Prioriteit: ${entry.priority.name.lowercase()}", color = CollectorMuted, fontSize = 12.sp)
                                    TextButton(onClick = { scope.launch { repository.removeFromWishlist(entry.printingId) } }) { Text("Verwijderen van verlanglijst") }
                                }
                            }
                        }
                    }
                }
            } else if (copies.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().background(CollectorPanel, RoundedCornerShape(18.dp)).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Je collectie is nog leeg.", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("Voeg je eerste kaart toe. Je gegevens worden lokaal op dit toestel opgeslagen.", color = CollectorMuted, fontSize = 13.sp)
                }
            } else if (filteredCopies.isEmpty()) {
                Column(modifier = Modifier.fillMaxWidth().background(CollectorPanel, RoundedCornerShape(18.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Geen kaarten gevonden.", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Pas je zoekopdracht of filter aan.", color = CollectorMuted, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredCopies, key = { it.copyId }) { copy ->
                        val printing = printingsById[copy.printingId]
                        if (printing != null) {
                            Column(
                                modifier = Modifier.fillMaxWidth().background(CollectorPanel, RoundedCornerShape(16.dp)).padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(printing.cardName, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                        Text("${printing.setName}  •  ${printing.collectorNumber}", color = CollectorMuted, fontSize = 12.sp)
                                        printing.printingVariant?.let { Text("Variant: $it", color = CollectorAccent, fontSize = 11.sp) }
                                    }
                                    Text("×${copy.quantity}", color = Color(0xFFD8C17B), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    InfoChip(printing.language.name.lowercase().replace('_', ' '))
                                    InfoChip(printing.finish.name.lowercase().replace('_', ' '))
                                    InfoChip(copy.condition.name.lowercase().replace('_', ' '))
                                }
                                Text("Editie: ${printing.edition.name.lowercase().replace('_', ' ')}", color = CollectorMuted, fontSize = 11.sp)
                                if (!copy.notes.isNullOrBlank()) {
                                    Text("Notitie: ${copy.notes}", color = Color(0xFFC5B8F4), fontSize = 11.sp)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { scope.launch { repository.saveCopy(copy.copy(isFavorite = !copy.isFavorite)) } }) {
                                        Text(if (copy.isFavorite) "★ Favoriet" else "☆ Favoriet")
                                    }
                                    TextButton(onClick = { if (copy.quantity > 1) scope.launch { repository.saveCopy(copy.copy(quantity = copy.quantity - 1)) } }) { Text("−") }
                                    TextButton(onClick = { copyToDelete = copy }) { Text("Verwijder exemplaar") }
                                    TextButton(onClick = { copyForNotes = copy; notesDraft = copy.notes.orEmpty() }) { Text(if (copy.notes.isNullOrBlank()) "＋ Notitie" else "Notitie bewerken") }
                                    TextButton(onClick = { scope.launch { repository.saveCopy(copy.copy(quantity = copy.quantity + 1)) } }) { Text("+") }
                                    TextButton(onClick = {
                                        scope.launch {
                                            if (wishlist.any { it.printingId == printing.id }) repository.removeFromWishlist(printing.id)
                                            else repository.addToWishlist(WishlistEntry(printingId = printing.id))
                                        }
                                    }) {
                                        Text(if (wishlist.any { it.printingId == printing.id }) "Op verlanglijst ✓" else "＋ Verlanglijst")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

            }

    if (copyForNotes != null) {
        val editingCopy = copyForNotes!!
        AlertDialog(
            onDismissRequest = { copyForNotes = null },
            title = { Text("Notitie bij exemplaar") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bewaar bijvoorbeeld aankoopdatum, winkel, kaartfoutje of extra conditiedetails.")
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Persoonlijke notitie") },
                        minLines = 3,
                        maxLines = 5
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        repository.saveCopy(editingCopy.copy(notes = notesDraft.trim()))
                        copyForNotes = null
                    }
                }) { Text("Notitie opslaan") }
            },
            dismissButton = {
                TextButton(onClick = { copyForNotes = null }) { Text("Annuleren") }
            }
        )
    }

    if (copyToDelete != null) {
        val deletingCopy = copyToDelete!!
        AlertDialog(
            onDismissRequest = { copyToDelete = null },
            title = { Text("Exemplaar verwijderen?") },
            text = { Text("Dit exemplaar wordt definitief uit je collectie verwijderd. Andere exemplaren van dezelfde print blijven behouden.") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            repository.removeCopy(deletingCopy.copyId)
                            copyToDelete = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB94B63))
                ) { Text("Verwijderen") }
            },
            dismissButton = {
                TextButton(onClick = { copyToDelete = null }) { Text("Annuleren") }
            }
        )
    }

    if (showAddDialog) {
        AddCardDialog(
            onDismiss = { showAddDialog = false },
            onSave = { cardName, setName, collectorNumber, variant, language, finish, edition, condition, quantity ->
                val setId = setName.trim().lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
                // Reuse an existing exact printing so adding another copy does not
                // create a duplicate catalogue identity.
                val existingPrinting = printings.firstOrNull { existing ->
                    existing.cardName.trim().equals(cardName.trim(), ignoreCase = true) &&
                        existing.setId.trim().equals(setId, ignoreCase = true) &&
                        existing.collectorNumber.trim().equals(collectorNumber.trim(), ignoreCase = true) &&
                        existing.language == language &&
                        existing.finish == finish &&
                        existing.edition == edition &&
                        existing.printingVariant.orEmpty().trim().equals(variant.trim(), ignoreCase = true)
                }
                val printingId = existingPrinting?.id ?: UUID.randomUUID().toString()
                val printing = existingPrinting ?: CardPrinting(
                    id = printingId,
                    cardName = cardName.trim(),
                    setId = setId,
                    setName = setName.trim(),
                    collectorNumber = collectorNumber.trim(),
                    language = language,
                    finish = finish,
                    edition = edition,
                    printingVariant = variant.trim().ifBlank { null }
                )
                val copy = CollectionCopy(
                    copyId = UUID.randomUUID().toString(),
                    printingId = printingId,
                    quantity = quantity,
                    condition = condition
                )
                scope.launch {
                    repository.addToCollection(printing, copy)
                    showAddDialog = false
                }
            }
        )
    }
}

@Composable
private fun AddCardDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, CardLanguage, CardFinish, CardEdition, CardCondition, Int) -> Unit
) {
    var cardName by rememberSaveable { mutableStateOf("") }
    var setName by rememberSaveable { mutableStateOf("") }
    var collectorNumber by rememberSaveable { mutableStateOf("") }
    var printingVariant by rememberSaveable { mutableStateOf("") }
    var quantityText by rememberSaveable { mutableStateOf("1") }
    var languageName by rememberSaveable { mutableStateOf(CardLanguage.ENGLISH.name) }
    var languageMenuExpanded by remember { mutableStateOf(false) }
    var finishName by rememberSaveable { mutableStateOf(CardFinish.UNKNOWN.name) }
    var editionName by rememberSaveable { mutableStateOf(CardEdition.UNKNOWN.name) }
    var conditionName by rememberSaveable { mutableStateOf(CardCondition.UNKNOWN.name) }
    var finishMenuExpanded by remember { mutableStateOf(false) }
    var editionMenuExpanded by remember { mutableStateOf(false) }
    var conditionMenuExpanded by remember { mutableStateOf(false) }
    val selectedLanguage = CardLanguage.valueOf(languageName)
    val selectedFinish = CardFinish.valueOf(finishName)
    val selectedEdition = CardEdition.valueOf(editionName)
    val selectedCondition = CardCondition.valueOf(conditionName)
    val quantity = quantityText.toIntOrNull()
    val canSave = cardName.isNotBlank() && setName.isNotBlank() &&
        collectorNumber.isNotBlank() && quantity != null && quantity > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kaart toevoegen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Vul de exacte kaartgegevens in.", color = CollectorMuted, fontSize = 12.sp)
                OutlinedTextField(value = cardName, onValueChange = { cardName = it }, label = { Text("Kaartnaam") }, singleLine = true)
                OutlinedTextField(value = setName, onValueChange = { setName = it }, label = { Text("Setnaam") }, singleLine = true)
                OutlinedTextField(value = collectorNumber, onValueChange = { collectorNumber = it }, label = { Text("Kaartnummer") }, singleLine = true)
                OutlinedTextField(value = printingVariant, onValueChange = { printingVariant = it }, label = { Text("Variant (optioneel, bijv. promo of stamped)") }, singleLine = true)
                Box {
                    OutlinedButton(onClick = { languageMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Taal: ${selectedLanguage.name.lowercase().replace('_', ' ')}")
                    }
                    DropdownMenu(expanded = languageMenuExpanded, onDismissRequest = { languageMenuExpanded = false }) {
                        CardLanguage.entries.filter { it != CardLanguage.UNKNOWN }.forEach { language ->
                            DropdownMenuItem(
                                text = { Text(language.name.lowercase().replace('_', ' ')) },
                                onClick = { languageName = language.name; languageMenuExpanded = false }
                            )
                        }
                    }
                }

                EnumPicker(
                    label = "Afwerking",
                    selected = selectedFinish.name,
                    options = CardFinish.entries.map { it.name },
                    expanded = finishMenuExpanded,
                    onExpand = { finishMenuExpanded = true },
                    onDismiss = { finishMenuExpanded = false },
                    onSelect = { finishName = it; finishMenuExpanded = false }
                )
                EnumPicker(
                    label = "Editie",
                    selected = selectedEdition.name,
                    options = CardEdition.entries.map { it.name },
                    expanded = editionMenuExpanded,
                    onExpand = { editionMenuExpanded = true },
                    onDismiss = { editionMenuExpanded = false },
                    onSelect = { editionName = it; editionMenuExpanded = false }
                )
                EnumPicker(
                    label = "Conditie",
                    selected = selectedCondition.name,
                    options = CardCondition.entries.map { it.name },
                    expanded = conditionMenuExpanded,
                    onExpand = { conditionMenuExpanded = true },
                    onDismiss = { conditionMenuExpanded = false },
                    onSelect = { conditionName = it; conditionMenuExpanded = false }
                )
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it.filter(Char::isDigit) },
                    label = { Text("Aantal") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(cardName, setName, collectorNumber, printingVariant, selectedLanguage, selectedFinish, selectedEdition, selectedCondition, quantity ?: 1) }, enabled = canSave) {
                Text("Opslaan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuleren") }
        }
    )
}

@Composable
private fun EnumPicker(
    label: String,
    selected: String,
    options: List<String>,
    expanded: Boolean,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    Box {
        OutlinedButton(onClick = onExpand, modifier = Modifier.fillMaxWidth()) {
            Text("$label: ${selected.lowercase().replace('_', ' ')}")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.lowercase().replace('_', ' ')) },
                    onClick = { onSelect(option) }
                )
            }
        }
    }
}

@Composable
private fun InfoChip(value: String) {
    Text(
        value.replace('_', ' '),
        color = Color(0xFFC9C0FF),
        fontSize = 9.sp,
        modifier = Modifier.background(Color(0xFF292342), RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 5.dp)
    )
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.background(CollectorPanel, RoundedCornerShape(18.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, color = CollectorMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(value, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    }
}
