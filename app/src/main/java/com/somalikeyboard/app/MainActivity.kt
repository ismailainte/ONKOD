package com.somalikeyboard.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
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
    private val imagePermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestImagePermissionIfNeeded()
        setContent {
            MaterialTheme(colorScheme = OnkodBlueColorScheme) {
                PreviewScreen()
            }
        }
    }

    private fun requestImagePermissionIfNeeded() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            imagePermissionRequest.launch(permission)
        }
    }
}
