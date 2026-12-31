package com.bibliatraduzida

import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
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
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bibliatraduzida.reader.Library
import com.bibliatraduzida.reader.ReaderViewModel
import com.bibliatraduzida.ui.ReaderTheme

class MainActivity : ComponentActivity() {
    private val reader by viewModels<ReaderViewModel>()
    private var returningFromBackground = false

    // Só a mesma Activity voltando do segundo plano conta como nova abertura.
    // Aguardar onResume para que um link recebido por onNewIntent tenha prioridade.
    override fun onStop() {
        super.onStop()
        returningFromBackground = true
    }

    override fun onResume() {
        super.onResume()
        if (returningFromBackground) reader.resumeInvitation()
        returningFromBackground = false
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openLink(intent)
    }

    private fun openLink(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) {
            returningFromBackground = false
            intent.dataString?.let(reader::openLink)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Reservar a URL para o leitor. Os callbacks de criação da Activity não
        // precisam da passagem nem de parâmetros de campanha do link externo.
        val incoming = intent
        if (incoming.action == Intent.ACTION_VIEW) setIntent(Intent(incoming).setData(null))
        super.onCreate(savedInstanceState)
        Estatisticas.preparar(applicationContext)
        // A recriação conserva a rolagem atual, mesmo que a entrada original tenha sido um link.
        if (savedInstanceState == null) openLink(incoming)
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
                // O modo automático sobrepõe uma camada de contraste ao fundo nos três botões.
                val navigation = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, 0x66000000)
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, 0x66000000) { dark },
                    navigationBarStyle = navigation,
                )
            }
            ReaderTheme(dark) {
                ComEstatisticas(Estatisticas.consentimento) {
                    key(state.linkId) { Library(reader, state, dark) }
                }
            }
        }
    }
}
