package com.khemanthkota.tollywoodtycoon.empire

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import com.khemanthkota.tollywoodtycoon.useCinemaEdgeToEdge
import com.khemanthkota.tollywoodtycoon.ui.theme.CinemaBidTheme

class CombinedEmpireActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.useCinemaEdgeToEdge()
        setContent {
            CinemaBidTheme {
                var contentPack by remember { mutableStateOf<ContentPack?>(null) }
                LaunchedEffect(Unit) { contentPack = withContext(Dispatchers.IO) { ContentPackStore(this@CombinedEmpireActivity).load() } }
                CompositionLocalProvider(LocalContentPack provides contentPack) {
                    Scaffold(modifier = Modifier.fillMaxSize(), contentWindowInsets = WindowInsets.safeDrawing) { padding ->
                        EmpireCareers(onBack = ::finish, modifier = Modifier.padding(padding).consumeWindowInsets(padding))
                    }
                }
            }
        }
    }
}
