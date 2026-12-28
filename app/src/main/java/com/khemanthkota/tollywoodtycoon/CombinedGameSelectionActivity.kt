package com.khemanthkota.tollywoodtycoon

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.khemanthkota.tollywoodtycoon.content.*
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
import androidx.compose.runtime.saveable.rememberSaveable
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
                var showTheme by rememberSaveable { mutableStateOf(false) }
                var showModels by rememberSaveable { mutableStateOf(false) }
                val contentStore = remember { ContentPackStore(this@CombinedGameSelectionActivity) }
                val scope = rememberCoroutineScope()
                var contentPack by remember { mutableStateOf<ContentPack?>(null) }
                var packBusy by remember { mutableStateOf(true) }
                var packMessage by remember { mutableStateOf("") }
                var confirmRemove by remember { mutableStateOf(false) }
                var sectionToRemove by remember { mutableStateOf<ContentSection?>(null) }
                var unreadablePack by remember { mutableStateOf(false) }
                var themeToDelete by remember { mutableStateOf<String?>(null) }
                fun selectSavedTheme(id: String?, builtIn: EmpireVisualTheme? = null) {
                    packBusy = true
                    scope.launch {
                        try {
                            if (contentPack?.savedThemes?.isNotEmpty() == true) {
                                contentPack = withContext(Dispatchers.IO) { contentStore.selectTheme(id) }
                            }
                            if (builtIn != null) {
                                theme = builtIn
                                prefs.edit().putString("visualTheme", builtIn.name).apply()
                            }
                            packMessage = ""
                        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                        catch (e: Exception) { packMessage = "Could not switch theme" }
                        finally { packBusy = false }
                    }
                }
                LaunchedEffect(contentStore) {
                    val stored = withContext(Dispatchers.IO) { contentStore.loadWithStatus() }
                    contentPack = stored.pack
                    packMessage = stored.warning.orEmpty()
                    unreadablePack = stored.pack == null && stored.warning != null
                    packBusy = false
                }
                val importPack = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) {
                        packBusy = true
                        scope.launch {
                            try {
                                contentPack = withContext(Dispatchers.IO) {
                                    requireNotNull(contentResolver.openInputStream(uri)) { "Could not open file" }.use(contentStore::install)
                                }
                                unreadablePack = false
                                packMessage = "Content updated and encrypted"
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                packMessage = (e.message ?: "Invalid content pack").take(160)
                            } finally { packBusy = false }
                        }
                    }
                }
                if (confirmRemove) AlertDialog(
                    onDismissRequest = { confirmRemove = false },
                    title = { Text(if (sectionToRemove == ContentSection.THEME) "Remove all saved themes?" else sectionToRemove?.let { "Remove imported ${it.label.lowercase()}?" } ?: "Remove all imported content?") },
                    text = { Text("Only the selected presentation content returns to its built-in version. Games and saves are unchanged.") },
                    confirmButton = { TextButton(onClick = {
                        confirmRemove = false
                        packBusy = true
                        scope.launch {
                            try {
                                val section = sectionToRemove
                                contentPack = withContext(Dispatchers.IO) {
                                    if (section == null) { contentStore.clear(); null }
                                    else contentStore.remove(section)
                                }
                                unreadablePack = false
                                packMessage = "Built-in ${section?.label?.lowercase() ?: "content"} restored"
                            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                            catch (e: Exception) { packMessage = "Could not remove content pack" }
                            finally { packBusy = false }
                        }
                    }) { Text("Remove") } },
                    dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancel") } }
                )
                themeToDelete?.let { id ->
                    AlertDialog(onDismissRequest = { themeToDelete = null },
                        title = { Text("Delete ${contentPack?.savedThemes?.get(id)?.label ?: "saved theme"}?") },
                        text = { Text("Other themes, profiles, artwork and saves will remain unchanged.") },
                        confirmButton = { TextButton(onClick = {
                            themeToDelete = null
                            packBusy = true
                            scope.launch {
                                try {
                                    contentPack = withContext(Dispatchers.IO) { contentStore.deleteTheme(id) }
                                    packMessage = "Theme deleted"
                                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                                catch (e: Exception) { packMessage = "Could not delete theme" }
                                finally { packBusy = false }
                            }
                        }) { Text("Delete") } },
                        dismissButton = { TextButton(onClick = { themeToDelete = null }) { Text("Cancel") } })
                }
                val customTheme = contentPack?.theme
                val customHero = rememberPackImage(customTheme?.heroImage, 1280)
                DisposableEffect(prefs) {
                    val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                        if (key == "visualTheme") theme = readTheme()
                    }
                    prefs.registerOnSharedPreferenceChangeListener(listener)
                    onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
                }
                val backdrop = customTheme?.let { Brush.verticalGradient(it.gradient.map { color -> color.packColor() }) } ?: when (theme) {
                    EmpireVisualTheme.CINEMATIC -> Brush.verticalGradient(listOf(Color(0xFF1798C8), Color(0xFF5B347D), Color(0xFF231641)))
                    EmpireVisualTheme.MIDNIGHT -> Brush.verticalGradient(listOf(Color(0xFF203D61), Color(0xFF101827)))
                    EmpireVisualTheme.GOLDEN -> Brush.verticalGradient(listOf(Color(0xFF674324), Color(0xFF211820)))
                }
                Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
                    BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).background(backdrop)) {
                        val heroHeight = (maxHeight * .2f).coerceIn(110.dp, 240.dp)
                        val tileHeight = (maxHeight * .18f).coerceIn(114.dp, 190.dp)
                        val mysteryHeight = (maxHeight * .15f).coerceIn(104.dp, 170.dp)
                        val compact = maxWidth < 360.dp
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(Modifier.fillMaxWidth().height(heroHeight).clip(RoundedCornerShape(20.dp))
                                .border(2.dp, FrameGold, RoundedCornerShape(20.dp))) {
                                if (customHero != null) Image(customHero, contentDescription = null,
                                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                else Image(painterResource(R.drawable.film_city_city), contentDescription = null,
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
                            PlayHeading("📱 PLAY OFFLINE")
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
                            FilmCityTile(Modifier.fillMaxWidth(), mysteryHeight, R.drawable.film_city_mystery, "Cinema Mystery", "Ten stories. You against computer players.", Color(0xFF3B1F78)) { legacy("mystery.html?solo=1") }
                            PlayHeading("👥 PLAY TOGETHER")
                            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PartyCard(Modifier.weight(1f), "📶", "Wi-Fi / Hotspot / TV Party", "Friends in the same room",
                                    listOf(Color(0xFF0C72C8), Color(0xFF133C9A))) { legacy("party-modes.html") }
                                PartyCard(Modifier.weight(1f), "🌍", "Play Online", "Friends anywhere",
                                    listOf(Color(0xFF0B8A5F), Color(0xFF07553F))) { legacy("party-modes.html?online=1") }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                TextButton(onClick = { legacy("how-to-play.html") }) { Text("How to play", color = FrameGold) }
                                TextButton(onClick = { showTheme = !showTheme }) { Text("Theme", color = FrameGold) }
                                TextButton(onClick = { legacy("privacy.html") }) { Text("Privacy", color = FrameGold) }
                            }
                            if (showTheme) {
                                if (customTheme != null) Text("Active theme: ${customTheme.label}", color = Color.White)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    EmpireVisualTheme.entries.forEach { choice ->
                                        FilterChip(selected = customTheme == null && theme == choice, enabled = !packBusy, onClick = {
                                            selectSavedTheme(null, choice)
                                        }, label = { Text(choice.label) })
                                    }
                                }
                                contentPack?.takeIf { it.savedThemes.isNotEmpty() }?.let { pack ->
                                    Text("Saved themes", color = FrameGold, style = MaterialTheme.typography.titleMedium)
                                    pack.savedThemes.forEach { (id, saved) ->
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            FilterChip(
                                                selected = pack.activeThemeId == id,
                                                enabled = !packBusy,
                                                onClick = { selectSavedTheme(id) },
                                                modifier = Modifier.weight(1f),
                                                label = { Text(saved.label, maxLines = 1) })
                                            TextButton(enabled = !packBusy, onClick = { themeToDelete = id }) {
                                                Text("Delete", color = FrameGold)
                                            }
                                        }
                                    }
                                }
                                Text("Content packs", color = FrameGold, style = MaterialTheme.typography.titleMedium)
                                Text(contentPack?.let { "${it.theme?.label ?: "Built-in theme"} · ${it.profiles.size} profiles · ${it.artwork.size} artwork updates" } ?: "Built-in content", color = Color.White)
                                contentPack?.let { Text(if (it.encryptedAtRest) "Encrypted on this device" else "Previous pack not yet encrypted", color = Color.White, style = MaterialTheme.typography.bodySmall) }
                                Text("Import themes, profiles or artwork separately. New uploads preserve other categories.", color = Color.White, style = MaterialTheme.typography.bodySmall)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    TextButton(enabled = !packBusy, onClick = { importPack.launch(arrayOf("*/*")) }) {
                                        Text("Import pack", color = FrameGold)
                                    }
                                    if (contentPack != null || unreadablePack) TextButton(enabled = !packBusy, onClick = { sectionToRemove = null; confirmRemove = true }) { Text("Remove all", color = FrameGold) }
                                }
                                contentPack?.let { pack ->
                                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                                        ContentSection.entries.filter { section -> when (section) {
                                            ContentSection.THEME -> pack.savedThemes.isNotEmpty()
                                            ContentSection.PROFILES -> pack.profiles.isNotEmpty()
                                            ContentSection.ARTWORK -> pack.artwork.isNotEmpty()
                                        } }.forEach { section ->
                                            TextButton(enabled = !packBusy, onClick = { sectionToRemove = section; confirmRemove = true }) {
                                                Text(if (section == ContentSection.THEME) "Remove saved themes" else "Reset ${section.label.lowercase()}", color = FrameGold)
                                            }
                                        }
                                    }
                                }
                                TextButton(onClick = { showModels = !showModels }) { Text(if (showModels) "Hide 3D model library" else "3D model library", color = FrameGold) }
                                if (showModels) ModelLibraryPanel()
                                if (packBusy) Text("Checking content…", color = Color.White)
                                if (packMessage.isNotEmpty()) Text(packMessage, color = Color.White, style = MaterialTheme.typography.bodySmall)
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
private fun PlayHeading(text: String) {
    Text(text, color = FrameGold, fontWeight = FontWeight.Black, fontSize = 15.sp, modifier = Modifier.padding(top = 2.dp))
}

@Composable
private fun PartyCard(modifier: Modifier, icon: String, title: String, description: String, colors: List<Color>, open: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Card(onClick = open, modifier = modifier.fillMaxHeight().border(2.dp, FrameGold, shape), shape = shape) {
        Column(Modifier.fillMaxWidth().heightIn(min = 104.dp).fillMaxHeight().background(Brush.verticalGradient(colors)).padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(icon, fontSize = 28.sp)
            Text(title, color = Color.White, textAlign = TextAlign.Center, fontWeight = FontWeight.Black, fontSize = 15.sp, lineHeight = 17.sp)
            Text(description, color = Color.White, textAlign = TextAlign.Center, fontSize = 12.sp, lineHeight = 14.sp)
        }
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
