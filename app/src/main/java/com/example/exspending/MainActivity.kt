package com.example.exspending

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.exspending.ui.ExspendingNav
import com.example.exspending.ui.theme.ExspendingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always dark, so the status bar icons stay white when the phone is in light mode.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        val app = application as ExspendingApp
        setContent {
            ExspendingTheme {
                ExspendingNav(repository = app.repository)
            }
        }
    }
}
