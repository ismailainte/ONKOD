package com.somalikeyboard.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.somalikeyboard.app.preview.PreviewScreen

private val OnkodBlueColorScheme = darkColorScheme(
    primary = Color(0xFF4B8CF7),
    onPrimary = Color.White,
    secondary = Color(0xFF4B8CF7),
    onSecondary = Color.White,
    tertiary = Color(0xFF4B8CF7),
    onTertiary = Color.White,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = OnkodBlueColorScheme) {
                PreviewScreen()
            }
        }
    }
}
