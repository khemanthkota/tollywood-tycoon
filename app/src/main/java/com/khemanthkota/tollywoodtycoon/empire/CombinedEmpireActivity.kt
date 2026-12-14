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
import com.khemanthkota.tollywoodtycoon.useCinemaEdgeToEdge
import com.khemanthkota.tollywoodtycoon.ui.theme.CinemaBidTheme

class CombinedEmpireActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.useCinemaEdgeToEdge()
        val visualPreferences = getSharedPreferences("cinema_visual_preferences", MODE_PRIVATE)
        val visualTheme = visualPreferences.getString("theme", "FILM_CITY")
        val dynamicLighting = visualPreferences.getBoolean("dynamic_lighting", true)
        setContent {
            CinemaBidTheme(visualTheme, dynamicLighting) {
                Scaffold(modifier = Modifier.fillMaxSize(), contentWindowInsets = WindowInsets.safeDrawing) { padding ->
                    EmpireCareers(onBack = ::finish, modifier = Modifier.padding(padding).consumeWindowInsets(padding))
                }
            }
        }
    }
}
