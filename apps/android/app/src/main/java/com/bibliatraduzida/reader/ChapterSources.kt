package com.bibliatraduzida.reader

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bibliatraduzida.R

internal val printedEditions = listOf("figueiredo", "figueiredo-original")

internal fun Location.chapterPdf(id: String) =
    "https://bibliatraduzida.com/pdfs/$id/$bookId/$number.pdf"

// Os livros já instalados podem manter o caminho editorial. A âncora
// identifica a página na tela e permanece intacta até abrir o documento.
internal fun publicPdfPath(path: String): String =
    if (path.startsWith("/edicoes/") && path.substringBefore('#').endsWith(".pdf"))
        path.replaceFirst("/edicoes/", "/pdfs/") else path

internal fun isSourcePdf(url: String) = url.startsWith("https://bibliatraduzida.com/pdfs/") &&
    url.substringBefore('#').endsWith(".pdf")

internal fun Context.hasNetwork(): Boolean {
    val network = getSystemService(ConnectivityManager::class.java) ?: return true
    return network.getNetworkCapabilities(network.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}

internal fun pdfTitle(url: String) =
    if ("/figueiredo-original/" in url) R.string.source_pdf_original else R.string.source_pdf_1950

// A ordem começa na edição que o leitor abriu. Os dois impressos portugueses
// permitem consultar a mesma passagem, mesmo fora da comparação.
internal fun ReaderState.sourceLinks(): Map<String, String> {
    val ids = listOf(location.editionId) + compared
    val links = linkedMapOf<String, String>()
    for (id in ids) {
        if (id in printedEditions) {
            links[id] = location.chapterPdf(id)
            for (other in printedEditions) if (other != id) links[other] = location.chapterPdf(other)
        } else {
            pages[location.copy(editionId = id)]?.sourceLink?.let { links[id] = it }
        }
    }
    return links
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun chapterSources(state: ReaderState): (() -> Unit)? {
    val links = state.sourceLinks()
    if (links.isEmpty()) return null
    val open = openSource()
    var visible by rememberSaveable { mutableStateOf(false) }
    if (visible) {
        PanelView("fontes", "menu")
        val title = stringResource(R.string.chapter_sources)
        val colors = MaterialTheme.colorScheme
        val type = MaterialTheme.typography
        val book = state.editions.first { it.id == state.location.editionId }.book(state.location.bookId)
        val dismiss = { visible = false }
        ModalBottomSheet(
            onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            sheetMaxWidth = 520.dp, containerColor = colors.surface, contentColor = colors.onSurface,
            tonalElevation = 0.dp, modifier = Modifier.semantics { paneTitle = title }.onEscape(dismiss),
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 20.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(title, Modifier.semantics { heading() }, style = type.bodyLarge)
                        Text(stringResource(R.string.source_passage, book.indexTitle, state.location.number),
                            style = type.labelLarge, color = colors.secondary)
                    }
                    IconButton(dismiss) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.picker_close))
                    }
                }
                Spacer(Modifier.height(12.dp))
                links.forEach { (id, url) ->
                    val pdf = isSourcePdf(url)
                    val label = if (pdf) stringResource(pdfTitle(url)) else {
                        val edition = state.editions.first { it.id == id }
                        stringResource(R.string.source_wiki, edition.name)
                    }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) {
                        dismiss()
                        open(url)
                    }.testTag("source-option-$id").heightIn(min = 60.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(if (pdf) R.drawable.ic_document else R.drawable.ic_external),
                            null, tint = colors.primary)
                        Text(label, Modifier.weight(1f).padding(horizontal = 14.dp), style = type.titleMedium)
                        Icon(painterResource(R.drawable.ic_chevron), null, Modifier.size(18.dp).rotate(-90f), colors.primary)
                    }
                }
                if (links.keys.any { it in printedEditions }) {
                    HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = colors.outlineVariant)
                    Text(stringResource(R.string.source_hint), Modifier.padding(12.dp), style = type.bodySmall,
                        color = colors.secondary)
                }
            }
        }
    }
    return { visible = true }
}

@Composable
internal fun MissingChapter(location: Location, edition: Edition, retry: () -> Unit, index: () -> Unit) {
    val open = openSource()
    Column(Modifier.widthIn(max = 460.dp).verticalScroll(rememberScrollState()).padding(24.dp)
        .testTag("missing-chapter"), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.source_passage, edition.book(location.bookId).indexTitle, location.number),
            style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.source_no_text), style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center)
        if (location.editionId in printedEditions) for (id in printedEditions) {
            val url = location.chapterPdf(id)
            OutlinedButton({ open(url) }, Modifier.heightIn(min = 48.dp).testTag("fallback-$id")) {
                Text(stringResource(pdfTitle(url)), style = MaterialTheme.typography.labelLarge)
            }
        }
        TextButton(retry, Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.retry), style = MaterialTheme.typography.labelLarge)
        }
        TextButton(index, Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.book_index), style = MaterialTheme.typography.labelLarge)
        }
    }
}
