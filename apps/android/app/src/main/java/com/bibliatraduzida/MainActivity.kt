package com.bibliatraduzida

import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bibliatraduzida.reader.Library
import com.bibliatraduzida.reader.ReaderViewModel
import com.bibliatraduzida.ui.ReaderTheme

class MainActivity : ComponentActivity() {
    private val reader by viewModels<ReaderViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Usar a tela inteira para que um tablet em janela dividida continue a girar.
        val shortestSide = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.maximumWindowMetrics.bounds
            minOf(bounds.width(), bounds.height()) / resources.displayMetrics.density
        } else resources.configuration.smallestScreenWidthDp.toFloat()
        requestedOrientation = if (shortestSide < 600f) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        enableEdgeToEdge()
        setContent {
            val state by reader.state.collectAsStateWithLifecycle()
            val dark = state.dark ?: isSystemInDarkTheme()
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(0x00000000, 0x66000000) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            ReaderTheme(dark) {
                Library(reader, state, dark)
            }
        }
    }
}
