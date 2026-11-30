package com.khemanthkota.tollywoodtycoon.empire

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.khemanthkota.tollywoodtycoon.ui.theme.TollywoodTycoonTheme

class CombinedEmpireActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TollywoodTycoonTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    EmpireCareers(onBack = ::finish, modifier = Modifier.padding(padding).consumeWindowInsets(padding))
                }
            }
        }
    }
}
