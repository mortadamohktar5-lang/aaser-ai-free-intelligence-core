package com.aaserai.core

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.aaserai.core.security.KeyVault
import com.aaserai.core.ui.HomeScreen

private val AaserColors = lightColorScheme(
    primary = Color(0xFF8A642E),
    onPrimary = Color.White,
    secondary = Color(0xFF59616B),
    background = Color(0xFFF5F3EF),
    surface = Color.White,
    onSurface = Color(0xFF25252A)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val vault = KeyVault(applicationContext)
        setContent {
            MaterialTheme(colorScheme = AaserColors) {
                Surface(color = AaserColors.background) {
                    HomeScreen(vault)
                }
            }
        }
    }
}
