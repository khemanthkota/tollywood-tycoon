package com.khemanthkota.tollywoodtycoon.empire

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.khemanthkota.tollywoodtycoon.content.ContentPack
import com.khemanthkota.tollywoodtycoon.content.ContentPackStore
import com.khemanthkota.tollywoodtycoon.content.LocalContentPack
import com.khemanthkota.tollywoodtycoon.content.LocalModelPresentation
import com.khemanthkota.tollywoodtycoon.content.LocalPlayerPhotos
import com.khemanthkota.tollywoodtycoon.content.PlayerPhotos
import com.khemanthkota.tollywoodtycoon.content.ModelPresentation
import com.khemanthkota.tollywoodtycoon.content.ModelSlot
import com.khemanthkota.tollywoodtycoon.content.StaticModelPreview
import com.khemanthkota.tollywoodtycoon.useCinemaEdgeToEdge
import com.khemanthkota.tollywoodtycoon.ui.theme.CinemaBidTheme

class CombinedEmpireActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.useCinemaEdgeToEdge()
        val playerPhotos = PlayerPhotos(this, lifecycleScope)
        setContent {
            CinemaBidTheme {
                var contentPack by remember { mutableStateOf<ContentPack?>(null) }
                var models by remember { mutableStateOf<Map<ModelSlot,StaticModelPreview.Mesh>>(emptyMap()) }
                LaunchedEffect(Unit) {
                    val loaded=withContext(Dispatchers.IO) {
                        ContentPackStore(this@CombinedEmpireActivity).load() to ModelPresentation.load(this@CombinedEmpireActivity)
                    }
                    contentPack=loaded.first
                    models=loaded.second
                }
                CompositionLocalProvider(LocalContentPack provides contentPack, LocalModelPresentation provides models, LocalPlayerPhotos provides playerPhotos) {
                    Scaffold(modifier = Modifier.fillMaxSize(), contentWindowInsets = WindowInsets.safeDrawing) { padding ->
                        EmpireCareers(onBack = ::finish, modifier = Modifier.padding(padding).consumeWindowInsets(padding))
                    }
                }
            }
        }
    }
}
