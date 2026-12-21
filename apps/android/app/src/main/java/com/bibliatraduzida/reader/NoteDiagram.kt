package com.bibliatraduzida.reader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.bibliatraduzida.R
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun IllustratedNote(note: Note, style: TextStyle, open: (String) -> Unit) {
    val body = note.text
    for (index in 0..note.diagrams.size) {
        val previous = note.diagrams.getOrNull(index - 1)
        val diagram = note.diagrams.getOrNull(index)
        // Cada imagem ocupa uma linha própria. O espaçamento entre blocos substitui o <br>.
        val text = remember(note, index) {
            var start = previous?.end ?: 0
            var end = diagram?.start ?: body.text.length
            if (previous != null && body.text.getOrNull(start) == '\n') start++
            if (diagram != null && body.text.getOrNull(end - 1) == '\n') end--
            if (start < end) body.slice(start, end) else null
        }
        if (text != null) {
            SelectionContainer {
                ReadingText(text, style, open, if (index == 0) Modifier.testTag("note-text") else Modifier)
            }
        }
        if (diagram != null) {
            DiagramPreview(index + 1, diagram.asset, body.text.substring(diagram.start, diagram.end), style)
        }
    }
}

@Composable
private fun DiagramPreview(number: Int, path: String, description: String, style: TextStyle) {
    val assets = LocalContext.current.assets
    var image by remember(path) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(path) { mutableStateOf(false) }
    var enlarged by rememberSaveable(path) { mutableStateOf(false) }
    LaunchedEffect(path) {
        image = withContext(Dispatchers.IO) {
            try {
                assets.open(path).use { BitmapFactory.decodeStream(it) }
            } catch (_: IOException) {
                null
            }
        }
        failed = image == null
    }
    if (failed) {
        SelectionContainer { Text(description, Modifier.padding(top = 12.dp), style = style) }
        return
    }

    val bitmap = image
    val colors = MaterialTheme.colorScheme
    val action = stringResource(R.string.diagram_enlarge, number)
    Column(
        Modifier.padding(top = 16.dp).fillMaxWidth()
            .clickable(enabled = bitmap != null, role = Role.Button, onClickLabel = action) { enlarged = true }
            .testTag("note-diagram-$number"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Os dois PNGs em escala de cinza usam a tinta e o fundo da folha na prévia.
        val tint = remember(colors) {
            val ink = colors.onSurface
            val paper = colors.surface
            ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                paper.red - ink.red, 0f, 0f, 0f, 255f * ink.red,
                0f, paper.green - ink.green, 0f, 0f, 255f * ink.green,
                0f, 0f, paper.blue - ink.blue, 0f, 255f * ink.blue,
                0f, 0f, 0f, 1f, 0f,
            )))
        }
        // Reservar a altura durante a decodificação mantém a rolagem ao recriar a folha.
        Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
            if (bitmap != null) Image(bitmap.asImageBitmap(), description, Modifier.fillMaxSize(), colorFilter = tint)
        }
        Text(action, Modifier.padding(vertical = 8.dp), color = colors.primary, style = MaterialTheme.typography.labelLarge)
    }
    if (enlarged && bitmap != null) DiagramViewer(number, bitmap, description) { enlarged = false }
}

@Composable
private fun DiagramViewer(number: Int, bitmap: Bitmap, description: String, close: () -> Unit) {
    PageDialog(close) {
        val title = stringResource(R.string.diagram_title, number)
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        Column(
            Modifier.fillMaxSize()
                .testTag("diagram-viewer").semantics { paneTitle = title }.onEscape(close),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = close, modifier = Modifier.testTag("diagram-close").focusRequester(focus)) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.diagram_close))
                }
            }
            ZoomablePage(bitmap, description, "diagram", Modifier.fillMaxWidth().weight(1f))
        }
    }
}
