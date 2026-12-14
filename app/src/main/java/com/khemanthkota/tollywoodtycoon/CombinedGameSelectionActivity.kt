package com.khemanthkota.tollywoodtycoon

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khemanthkota.tollywoodtycoon.empire.CombinedEmpireActivity
import com.khemanthkota.tollywoodtycoon.ui.theme.CinemaBidTheme

private enum class FilmTheme(val label: String, val sky: Color, val dusk: Color, val panel: Color, val trim: Color) {
    FILM_CITY("Film City", Color(0xFF1676AE), Color(0xFF38215D), Color(0xFF213C72), Color(0xFFFFCC72)),
    ROYAL("Royal Cinema", Color(0xFF3B3330), Color(0xFF100E18), Color(0xFF483623), Color(0xFFF3CC73)),
    RED_CARPET("Red Carpet", Color(0xFF8C243C), Color(0xFF310C25), Color(0xFF6B1731), Color(0xFFFFCB78)),
    MODERN("Modern Studio", Color(0xFF176A82), Color(0xFF182A4A), Color(0xFF24536A), Color(0xFFB6EFFF));
    companion object {
        fun fromStored(value: String?): FilmTheme = values().firstOrNull { it.name == value } ?: FILM_CITY
    }
}

class CombinedGameSelectionActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.useCinemaEdgeToEdge()
        val prefs = getSharedPreferences("cinema_visual_preferences", MODE_PRIVATE)
        setContent {
            CinemaBidTheme {
                var theme by remember { mutableStateOf(FilmTheme.fromStored(prefs.getString("theme", null))) }
                var settings by remember { mutableStateOf(false) }
                var help by remember { mutableStateOf(false) }
                var draft by remember { mutableStateOf(theme) }
                var lighting by remember { mutableStateOf(prefs.getBoolean("dynamic_lighting", true)) }
                var draftLighting by remember { mutableStateOf(lighting) }
                Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
                    Column(
                        Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
                            .background(Brush.verticalGradient(listOf(theme.sky, theme.dusk)))
                            .verticalScroll(rememberScrollState()).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("CINEMA TYCOON BID", color = Color(0xFFFFE3A0), style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                        CampusScene(theme, Modifier.fillMaxWidth().height(126.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GameTile("🔨", "Cinema Auction", "Bid for stars", Color(0xFFC66B16), theme, Modifier.weight(1f)) { legacy("index.html") }
                            GameTile("🎬", "Cinema Empire", "Build your studio", Color(0xFF6B359B), theme, Modifier.weight(1f)) {
                                startActivity(Intent(this@CombinedGameSelectionActivity, CombinedEmpireActivity::class.java))
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GameTile("❓", "Trivia Break", "Test your movie IQ", Color(0xFF087F87), theme, Modifier.weight(1f)) { legacy("trivia.html") }
                            GameTile("🎭", "Cinema Codewords", "Give clues. Guess words.", Color(0xFFAC465F), theme, Modifier.weight(1f)) { legacy("cinema-codewords.html") }
                        }
                        RaisedAction("📺  TV & LAN PARTY PLAY", theme, Modifier.fillMaxWidth()) { legacy("party-modes.html") }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RaisedAction("How to play", theme, Modifier.weight(1f)) { help = true }
                            RaisedAction("Settings", theme, Modifier.weight(1f)) { draft = theme; draftLighting = lighting; settings = true }
                        }
                        TextButton(onClick = { legacy("privacy.html") }) { Text("Privacy policy", color = Color.White) }
                    }
                }
                if (settings) {
                    AlertDialog(onDismissRequest = { settings = false }, title = { Text("Change theme") },
                        text = {
                            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilmTheme.values().forEach { option ->
                                    Card(onClick = { draft = option }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                        Row(Modifier.background(Brush.horizontalGradient(listOf(option.sky, option.dusk))).padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(selected = draft == option, onClick = { draft = option },
                                                colors = RadioButtonDefaults.colors(selectedColor = option.trim, unselectedColor = Color.White))
                                            Text(option.label + if (option == FilmTheme.FILM_CITY) " (Default)" else "",
                                                color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                CampusScene(draft, Modifier.fillMaxWidth().height(92.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Dynamic lighting", Modifier.weight(1f))
                                    Switch(checked = draftLighting, onCheckedChange = { draftLighting = it })
                                }
                                Text("Preview. Theme applies to the main menu and supported bundled game pages. Cinema Empire and external TV devices are not yet themed.")
                            }
                        }, confirmButton = {
                            TextButton(onClick = { theme = draft; lighting = draftLighting; prefs.edit().putString("theme", draft.name).putBoolean("dynamic_lighting", lighting).apply(); settings = false }) { Text("Apply theme") }
                        }, dismissButton = { TextButton(onClick = { settings = false }) { Text("Cancel") } })
                }
                if (help) {
                    AlertDialog(onDismissRequest = { help = false }, title = { Text("Choose a game") },
                        text = { Text("Cinema Auction: bid, cast, produce and win.\n\nCinema Empire: build a studio and make movies.\n\nTrivia Break: answer movie questions.\n\nCinema Codewords: give clues and guess words as a team.\n\nEach game has its own help and rules.") },
                        confirmButton = { TextButton(onClick = { help = false }) { Text("Got it") } })
                }
            }
        }
    }
    private fun legacy(page: String) {
        startActivity(Intent(this, com.cinematycoonbid.game.MainActivity::class.java).putExtra("game_page", page))
    }
}

@Composable
private fun RaisedAction(title: String, theme: FilmTheme, modifier: Modifier = Modifier, open: () -> Unit) {
    Card(onClick = open, modifier = modifier.border(2.dp, theme.trim, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp), elevation = CardDefaults.cardElevation(defaultElevation = 7.dp, pressedElevation = 1.dp)) {
        Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(theme.panel, theme.dusk))).heightIn(min = 52.dp).padding(10.dp),
            contentAlignment = Alignment.Center) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun GameTile(icon: String, title: String, description: String, accent: Color, theme: FilmTheme, modifier: Modifier, open: () -> Unit) {
    val tint = if (theme == FilmTheme.FILM_CITY) accent else theme.panel
    Card(onClick = open, modifier = modifier.border(2.dp, theme.trim, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 1.dp)) {
        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(tint, theme.dusk))).heightIn(min = 126.dp).padding(9.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(icon, style = MaterialTheme.typography.displaySmall)
            Text(title, color = Color.White, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium)
            Text(description, color = Color(0xFFFFF0CF), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun CampusScene(theme: FilmTheme, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(theme.sky, theme.dusk)))
        drawCircle(theme.trim.copy(alpha = .65f), h * .15f, Offset(w * .82f, h * .20f))
        drawRect(theme.dusk, Offset(0f, h * .78f), Size(w, h * .22f))
        for (i in 0..4) {
            val x = w * (.025f + i * .198f)
            val y = h * (if (i == 2) .25f else .43f)
            val bw = w * .17f
            val bh = h * .76f - y
            val front = if (i == 2) theme.trim else Color(0xFFDEB77D)
            drawRect(front, Offset(x, y), Size(bw, bh))
            val roof = Path().apply { moveTo(x, y); lineTo(x + bw * .5f, y - h * .12f); lineTo(x + bw, y); close() }
            drawPath(roof, theme.panel)
            drawRect(theme.panel, Offset(x + bw * .29f, y + bh * .45f), Size(bw * .42f, bh * .55f))
            drawRect(Color(0xFFFFEED0), Offset(x + bw * .14f, y + bh * .17f), Size(bw * .20f, bh * .15f))
            drawRect(Color(0xFFFFEED0), Offset(x + bw * .66f, y + bh * .17f), Size(bw * .20f, bh * .15f))
        }
        val road = Path().apply { moveTo(w*.43f,h*.78f); lineTo(w*.57f,h*.78f); lineTo(w*.72f,h); lineTo(w*.28f,h); close() }
        drawPath(road, Color(0xFF76717D))
    }
}
