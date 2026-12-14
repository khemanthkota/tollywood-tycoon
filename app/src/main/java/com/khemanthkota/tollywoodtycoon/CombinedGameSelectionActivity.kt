package com.khemanthkota.tollywoodtycoon

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
                val art = rememberLauncherArt()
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
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("CINEMA TYCOON BID", color = Color(0xFFFFE3A0), style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                        CampusScene(art[0], theme, Modifier.fillMaxWidth().height(100.dp))
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GameTile(art[1], "Cinema Auction", "Bid for stars", Color(0xFFC66B16), theme, Modifier.weight(1f)) { legacy("index.html") }
                            GameTile(art[2], "Cinema Empire", "Build your studio", Color(0xFF6B359B), theme, Modifier.weight(1f)) {
                                startActivity(Intent(this@CombinedGameSelectionActivity, CombinedEmpireActivity::class.java))
                            }
                        }
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GameTile(art[3], "Trivia Break", "Test your movie IQ", Color(0xFF087F87), theme, Modifier.weight(1f)) { legacy("trivia.html") }
                            GameTile(art[4], "Cinema Codewords", "Guess words", Color(0xFFAC465F), theme, Modifier.weight(1f)) { legacy("cinema-codewords.html") }
                        }
                        RaisedAction("TV & LAN PARTY PLAY", theme, Modifier.fillMaxWidth(), art[5]) { legacy("party-modes.html") }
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
                                        Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(option.sky, option.dusk))).padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(selected = draft == option, onClick = { draft = option },
                                                colors = RadioButtonDefaults.colors(selectedColor = option.trim, unselectedColor = Color.White))
                                            Text(option.label + if (option == FilmTheme.FILM_CITY) " (Default)" else "",
                                                color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                CampusScene(art[0], draft, Modifier.fillMaxWidth().height(92.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Dynamic lighting", Modifier.weight(1f))
                                    Switch(checked = draftLighting, onCheckedChange = { draftLighting = it })
                                }
                                Text("Preview. Theme applies to the main menu, Cinema Empire and supported bundled game pages. External TV devices are not yet themed.")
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
private fun RaisedAction(title: String, theme: FilmTheme, modifier: Modifier = Modifier, art: ImageBitmap? = null, open: () -> Unit) {
    Card(onClick = open, modifier = modifier.border(3.dp, Brush.verticalGradient(listOf(Color(0xFFFFF0BB), theme.trim, Color(0xFF8F581F))), RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp), elevation = CardDefaults.cardElevation(defaultElevation = 7.dp, pressedElevation = 1.dp)) {
        Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(lerp(theme.panel, Color.White, .20f), theme.panel, theme.dusk))).heightIn(min = 52.dp).padding(10.dp),
            contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (art != null) Image(art, null, Modifier.size(42.dp), contentScale = ContentScale.Crop)
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun GameTile(art: ImageBitmap, title: String, description: String, accent: Color, theme: FilmTheme, modifier: Modifier, open: () -> Unit) {
    val tint = if (theme == FilmTheme.FILM_CITY) accent else theme.panel
    Card(onClick = open, modifier = modifier.fillMaxHeight().border(3.dp, Brush.verticalGradient(listOf(Color(0xFFFFF0BB), theme.trim, Color(0xFF8F581F))), RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 1.dp)) {
        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(lerp(tint, Color.White, .20f), tint, theme.dusk))).heightIn(min = 128.dp).fillMaxHeight().padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Image(art, null, Modifier.fillMaxWidth().height(66.dp).clip(RoundedCornerShape(9.dp)), contentScale = ContentScale.Crop)
            Text(title, color = Color.White, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 3.dp))
            Text(description, color = Color(0xFFFFF0CF), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun rememberLauncherArt(): List<ImageBitmap> {
    val resources = LocalContext.current.resources
    return remember(resources) {
        val sheet = BitmapFactory.decodeResource(resources, R.drawable.film_city_launcher_atlas)
        val tileWidth = sheet.width / 3
        val tileHeight = sheet.height / 2
        List(6) { i ->
            Bitmap.createBitmap(sheet, (i % 3) * tileWidth, (i / 3) * tileHeight, tileWidth, tileHeight).asImageBitmap()
        }.also { sheet.recycle() }
    }
}

@Composable
private fun CampusScene(art: ImageBitmap, theme: FilmTheme, modifier: Modifier = Modifier) {
    Box(modifier.border(2.dp, theme.trim, RoundedCornerShape(14.dp))) {
        Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        if (theme != FilmTheme.FILM_CITY) {
            Box(Modifier.fillMaxSize().background(theme.panel.copy(alpha = .28f)))
        }
    }
}
