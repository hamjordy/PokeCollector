package com.pokecollector.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CollectorNavy = Color(0xFF101827)
private val CollectorPanel = Color(0xFF1B2638)
private val CollectorAccent = Color(0xFF8B7CFF)
private val CollectorMuted = Color(0xFFAAB5C6)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = CollectorAccent,
                background = CollectorNavy,
                surface = CollectorPanel,
                onPrimary = Color.White,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                PokéCollectorHome()
            }
        }
    }
}

@Composable
private fun PokéCollectorHome() {
    Surface(modifier = Modifier.fillMaxSize(), color = CollectorNavy) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("POKÉCOLLECTOR", color = CollectorAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Jouw collectie.", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("Alles overzichtelijk. Elke kaart op de juiste plek.", color = CollectorMuted, fontSize = 14.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                SummaryTile("KAARTEN", "0", Modifier.weight(1f))
                SummaryTile("SETS", "0", Modifier.weight(1f))
            }

            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(CollectorPanel, RoundedCornerShape(22.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Begin met verzamelen", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Text("Voeg je eerste kaart toe via de scanner of zoek handmatig in de kaartencatalogus.", color = CollectorMuted, fontSize = 14.sp, lineHeight = 21.sp)
                Box(
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                        .background(CollectorAccent, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Scanner voorbereiden", fontWeight = FontWeight.Bold, color = Color.White)
                }
                Text("De scanner wordt in een volgende ontwikkelfase gekoppeld. Er wordt nu nog geen kaart herkend.", color = CollectorMuted, fontSize = 12.sp)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("JOUW VERZAMELING", color = CollectorMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Je collectie is nog leeg.", color = Color.White, fontSize = 16.sp)
                Spacer(Modifier.height(2.dp))
                Text("Je kaarten, verlanglijst en setvoortgang komen hier samen.", color = CollectorMuted, fontSize = 13.sp)
            }
        }
    }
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
