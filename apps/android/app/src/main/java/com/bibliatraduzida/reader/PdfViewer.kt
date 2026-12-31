package com.bibliatraduzida.reader

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.bibliatraduzida.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation

internal val LocalOpenPdf = staticCompositionLocalOf<(String) -> Unit> { {} }

// A tela do leitor continua na mesma posição da árvore, mesmo ao dividir a janela.
@Composable
internal fun SourceLayout(visit: Long, location: Location, content: @Composable () -> Unit) {
    val selected = rememberSaveable(visit, location) { mutableStateOf<String?>(null) }
    val open = remember(selected) { { url: String -> selected.value = url } }
    val dismiss = { selected.value = null }
    val url = selected.value
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        val split = url != null && maxWidth >= 768.dp
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxHeight().weight(1f), contentAlignment = Alignment.Center) {
                CompositionLocalProvider(LocalOpenPdf provides open) { content() }
            }
            if (url != null && split) {
                BackHandler(onBack = dismiss)
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(Modifier.fillMaxHeight().weight(1f).testTag("source-panel")) {
                    PdfViewer(url, dismiss)
                }
            }
        }
        if (url != null && !split) PdfDialog(url, dismiss)
    }
}

@Composable
internal fun PdfDialog(url: String, dismiss: () -> Unit) {
    PageDialog(dismiss) { PdfViewer(url, dismiss) }
}

internal fun sourcePage(url: String, count: Int): Int {
    val number = url.substringAfter("#page=", "").toIntOrNull() ?: 1
    return number.coerceIn(1, count) - 1
}

@Composable
private fun PdfViewer(url: String, dismiss: () -> Unit) = key(url) {
    PanelView("pdf")
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val title = stringResource(pdfTitle(url))
    var attempt by remember { mutableIntStateOf(0) }
    var document by remember(attempt) { mutableStateOf<SourcePdf?>(null) }
    var error by remember(attempt) { mutableIntStateOf(0) }
    var measured by rememberSaveable(attempt) { mutableStateOf(false) }
    LaunchedEffect(attempt) {
        try {
            SourcePdf.open(context, url.substringBefore('#')).use {
                document = it
                if (!measured) {
                    measured = true
                    Usage.success("pdf", "fontes")
                }
                awaitCancellation()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            error = if (context.hasNetwork()) R.string.pdf_error else R.string.pdf_offline
            if (!measured) {
                measured = true
                Usage.error("pdf", "fontes", if (error == R.string.pdf_offline) "sem_rede" else "falha")
            }
        }
    }
    val pdf = document
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    val page = if (pdf == null) 0 else if (selected < 0) sourcePage(url, pdf.pageCount) else selected.coerceAtMost(pdf.pageCount - 1)
    Column(Modifier.fillMaxSize().testTag("pdf-viewer").onEscape(dismiss).semantics { paneTitle = title }) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            if (pdf != null && error == 0) {
                PageButtons(page, pdf.pageCount) {
                    Usage.navigate("pdf", if (it > page) "proximo" else "anterior", "barra")
                    selected = it
                }
            }
            IconButton(dismiss, Modifier.testTag("pdf-close")) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.pdf_close), tint = colors.primary)
            }
        }
        HorizontalDivider(color = colors.outlineVariant)
        if (pdf == null || error != 0) {
            PdfStatus(error) {
                Usage.action("pdf", "tentar_novamente", "fontes")
                attempt++
            }
        } else {
            PageContent(pdf, page) {
                Usage.error("pdf", "fontes", "renderizar")
                error = R.string.pdf_error
            }
        }
    }
}

@Composable
private fun PageButtons(index: Int, count: Int, select: (Int) -> Unit) {
    IconButton({ select(index - 1) }, Modifier.testTag("pdf-previous"), enabled = index > 0) {
        Icon(painterResource(R.drawable.ic_chevron), stringResource(R.string.pdf_previous), Modifier.rotate(90f))
    }
    val label = stringResource(R.string.pdf_page, index + 1, count)
    Text(stringResource(R.string.pdf_counter, index + 1, count),
        Modifier.testTag("pdf-page").semantics { contentDescription = label; liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
    IconButton({ select(index + 1) }, Modifier.testTag("pdf-next"), enabled = index + 1 < count) {
        Icon(painterResource(R.drawable.ic_chevron), stringResource(R.string.pdf_next), Modifier.rotate(-90f))
    }
}

@Composable
private fun PageContent(pdf: SourcePdf, index: Int, failed: () -> Unit) = key(index) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth
        var resolution by remember(width) { mutableIntStateOf(width) }
        var image by remember { mutableStateOf<Bitmap?>(null) }
        LaunchedEffect(resolution) {
            if (resolution > 0) try {
                image = pdf.render(index, resolution)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed()
            }
        }
        val page = image
        if (page == null) PdfStatus(0) {} else {
            ZoomablePage(page, stringResource(R.string.pdf_page, index + 1, pdf.pageCount), "pdf",
                Modifier.fillMaxSize()) { requested ->
                if (requested > resolution) resolution = requested
            }
        }
    }
}

@Composable
private fun PdfStatus(error: Int, retry: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (error == 0) CircularProgressIndicator()
            Text(stringResource(if (error == 0) R.string.pdf_loading else error),
                style = MaterialTheme.typography.bodyMedium)
            if (error != 0) TextButton(retry, Modifier.testTag("pdf-retry").heightIn(min = 48.dp)) {
                Text(stringResource(R.string.retry), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
