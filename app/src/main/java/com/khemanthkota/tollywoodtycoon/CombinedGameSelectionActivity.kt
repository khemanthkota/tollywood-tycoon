package com.khemanthkota.tollywoodtycoon

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.horizontalScroll
import android.content.SharedPreferences
import com.khemanthkota.tollywoodtycoon.empire.EmpireVisualTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.empire.CombinedEmpireActivity
import com.khemanthkota.tollywoodtycoon.ui.theme.CinemaBidTheme
import com.khemanthkota.tollywoodtycoon.ui.theme.CinemaPalette

class CombinedGameSelectionActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.useCinemaEdgeToEdge()
        setContent {
            CinemaBidTheme {
                val prefs = remember { getSharedPreferences("empire_audio", MODE_PRIVATE) }
                fun readTheme() = EmpireVisualTheme.entries.firstOrNull {
                    it.name == prefs.getString("visualTheme", "CINEMATIC")
                } ?: EmpireVisualTheme.CINEMATIC
                var theme by remember { mutableStateOf(readTheme()) }
                DisposableEffect(prefs) {
                    val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                        if (key == "visualTheme") theme = readTheme()
                    }
                    prefs.registerOnSharedPreferenceChangeListener(listener)
                    onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
                }
                val backdrop = when (theme) {
                    EmpireVisualTheme.CINEMATIC -> CinemaPalette.BackgroundBrush
                    EmpireVisualTheme.MIDNIGHT -> Brush.verticalGradient(listOf(Color(0xFF203D61), Color(0xFF101827)))
                    EmpireVisualTheme.GOLDEN -> Brush.verticalGradient(listOf(Color(0xFF674324), Color(0xFF211820)))
                }
                Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).background(backdrop)) {
                    Image(painterResource(R.drawable.empire_stage_planning), contentDescription = null,
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = .36f)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                        Color(0x99101A2C), Color(0x40151929), Color(0xCC1C1420)))))
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("THE CINEMA COLLECTION", color = CinemaPalette.Gold, style = MaterialTheme.typography.labelMedium)
                        Text("Cinema Tycoon Bid", color = CinemaPalette.Gold, style = MaterialTheme.typography.headlineMedium)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            EmpireVisualTheme.entries.forEach { choice ->
                                FilterChip(selected = theme == choice, onClick = {
                                    theme = choice
                                    prefs.edit().putString("visualTheme", choice.name).apply()
                                }, label = { Text(choice.label) })
                            }
                        }
                        GameTile("🔨", R.drawable.empire_stage_premiere, "Cinema Auction", "Bid for stars and build a cast.", Color(0xFF664720)) { legacy("index.html") }
                        GameTile("🎬", R.drawable.empire_stage_shooting, "Cinema Empire", "Run a studio and make movies.", Color(0xFF254D7C)) {
                            startActivity(Intent(this@CombinedGameSelectionActivity, CombinedEmpireActivity::class.java))
                        }
                        GameTile("✦", R.drawable.empire_stage_editing, "Trivia Break", "Answer questions about movies.", Color(0xFF295955)) { legacy("trivia.html") }
                        GameTile("◆", R.drawable.empire_poster_market, "Cinema Codewords", "Give clues and guess as a team.", Color(0xFF633A6B)) { legacy("cinema-codewords.html") }
                        GameTile("▣", R.drawable.empire_poster_city, "TV Party Play", "Play together on phones and TV.", Color(0xFF735033)) { legacy("party-modes.html") }
                        TextButton(onClick = { legacy("privacy.html") }) { Text("Privacy policy", color = CinemaPalette.Gold) }
                    }
                    }
                }
            }
        }
    }

    private fun legacy(page: String) {
        startActivity(Intent(this, com.cinematycoonbid.game.MainActivity::class.java).putExtra("game_page", page))
    }
}

@Composable
private fun GameTile(icon: String, artwork: Int, title: String, description: String, accent: Color, open: () -> Unit) {
    Card(onClick = open, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFF17283D), accent, Color(0xFF302336))))
                .padding(7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(width = 84.dp, height = 54.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF151D2C), RoundedCornerShape(14.dp))
                .border(1.dp, CinemaPalette.Gold.copy(alpha = .45f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center) {
                Image(painterResource(artwork), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .26f)))
                Text(icon, color = CinemaPalette.Gold, style = MaterialTheme.typography.headlineMedium)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(description, color = CinemaPalette.Text, style = MaterialTheme.typography.bodySmall)
            }
            Text("›", color = CinemaPalette.Gold, style = MaterialTheme.typography.headlineSmall)
        }
    }
}
