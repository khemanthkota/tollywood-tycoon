package com.khemanthkota.tollywoodtycoon

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.khemanthkota.tollywoodtycoon.empire.CombinedEmpireActivity
import com.khemanthkota.tollywoodtycoon.empire.EmpireVisualTheme
import com.khemanthkota.tollywoodtycoon.ui.theme.CinemaBidTheme

private val FrameGold = Color(0xFFFFCF68)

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
                var showTheme by remember { mutableStateOf(false) }
                DisposableEffect(prefs) {
                    val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                        if (key == "visualTheme") theme = readTheme()
                    }
                    prefs.registerOnSharedPreferenceChangeListener(listener)
                    onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
                }
                val backdrop = when (theme) {
                    EmpireVisualTheme.CINEMATIC -> Brush.verticalGradient(listOf(Color(0xFF1798C8), Color(0xFF5B347D), Color(0xFF231641)))
                    EmpireVisualTheme.MIDNIGHT -> Brush.verticalGradient(listOf(Color(0xFF203D61), Color(0xFF101827)))
                    EmpireVisualTheme.GOLDEN -> Brush.verticalGradient(listOf(Color(0xFF674324), Color(0xFF211820)))
                }
                Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
                    BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).background(backdrop)) {
                        val heroHeight = (maxHeight * .27f).coerceIn(138.dp, 240.dp)
                        val tileHeight = (maxHeight * .205f).coerceIn(114.dp, 190.dp)
                        val compact = maxWidth < 360.dp
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(Modifier.fillMaxWidth().height(heroHeight).clip(RoundedCornerShape(20.dp))
                                .border(2.dp, FrameGold, RoundedCornerShape(20.dp))) {
                                Image(painterResource(R.drawable.film_city_city), contentDescription = null,
                                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                                    alignment = Alignment.Center)
                                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                                    Color(0xE6072548), Color.Transparent, Color(0x403B244C)))))
                                Column(Modifier.align(Alignment.TopCenter).padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("CINEMA TYCOON", color = Color.White, fontWeight = FontWeight.Black,
                                        fontSize = if (compact) 24.sp else 30.sp, textAlign = TextAlign.Center)
                                    Text("★  BID  ★", color = FrameGold, fontWeight = FontWeight.Black,
                                        fontSize = 26.sp, textAlign = TextAlign.Center)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilmCityTile(Modifier.weight(1f), tileHeight, R.drawable.film_city_auction, "Cinema Auction", "Bid for stars", Color(0xFFC74F05)) { legacy("index.html") }
                                FilmCityTile(Modifier.weight(1f), tileHeight, R.drawable.film_city_empire, "Cinema Empire", "Build your studio", Color(0xFF7425A5)) {
                                    startActivity(Intent(this@CombinedGameSelectionActivity, CombinedEmpireActivity::class.java))
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilmCityTile(Modifier.weight(1f), tileHeight, R.drawable.film_city_trivia, "Trivia Break", "Test your movie IQ", Color(0xFF007F89)) { legacy("trivia.html") }
                                FilmCityTile(Modifier.weight(1f), tileHeight, R.drawable.film_city_codewords, "Cinema Codewords", "Give clues. Guess words.", Color(0xFFC23750)) { legacy("cinema-codewords.html") }
                            }
                            Card(onClick = { legacy("party-modes.html") }, modifier = Modifier.fillMaxWidth()
                                .border(2.dp, FrameGold, RoundedCornerShape(16.dp)), shape = RoundedCornerShape(16.dp)) {
                                Row(Modifier.fillMaxWidth().height(64.dp)
                                    .background(Brush.horizontalGradient(listOf(Color(0xFF0C72C8), Color(0xFF133C9A)))),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Image(painterResource(R.drawable.film_city_party), contentDescription = null,
                                        modifier = Modifier.size(width = 96.dp, height = 64.dp), contentScale = ContentScale.Crop)
                                    Column(Modifier.weight(1f)) {
                                        Text("Wi-Fi, Hotspot & TV Party", color = Color.White, fontWeight = FontWeight.Black,
                                            style = MaterialTheme.typography.titleMedium)
                                        Text("Play together on phones, with or without TV", color = Color.White, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                TextButton(onClick = { legacy("how-to-play.html") }) { Text("How to play", color = FrameGold) }
                                TextButton(onClick = { showTheme = !showTheme }) { Text("Theme", color = FrameGold) }
                                TextButton(onClick = { legacy("privacy.html") }) { Text("Privacy", color = FrameGold) }
                            }
                            if (showTheme) {
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    EmpireVisualTheme.entries.forEach { choice ->
                                        FilterChip(selected = theme == choice, onClick = {
                                            theme = choice
                                            prefs.edit().putString("visualTheme", choice.name).apply()
                                        }, label = { Text(choice.label) })
                                    }
                                }
                            }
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
private fun FilmCityTile(modifier: Modifier, tileHeight: Dp, artwork: Int, title: String,
    description: String, accent: Color, open: () -> Unit) {
    val shape = RoundedCornerShape(17.dp)
    Card(onClick = open, modifier = modifier.height(tileHeight).border(2.dp, FrameGold, shape), shape = shape) {
        Box(Modifier.fillMaxSize()) {
            Image(painterResource(artwork), contentDescription = null, modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                Color.Transparent, Color.Transparent, accent.copy(alpha = .65f), accent))))
            Column(Modifier.fillMaxWidth().align(Alignment.BottomCenter).background(accent.copy(alpha = .96f))
                .padding(horizontal = 4.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, color = Color.White, textAlign = TextAlign.Center, fontWeight = FontWeight.Black,
                    fontSize = 16.sp, lineHeight = 18.sp)
                Text(description, color = Color.White, textAlign = TextAlign.Center, fontSize = 11.sp, lineHeight = 13.sp)
            }
        }
    }
}
