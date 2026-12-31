package com.bibliatraduzida.reader

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bibliatraduzida.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun CorrectionDetail(item: Correction, context: RichText?, body: TextStyle) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val caption = type.bodySmall.copy(fontSize = 14.sp, lineHeight = 21.sp, color = colors.secondary)
    Column(Modifier.testTag("correction-detail")) {
        if (item.suggestion.isNotEmpty()) {
            Text(item.marker, Modifier.padding(bottom = 6.dp).semantics { heading() },
                style = type.titleMedium.copy(fontSize = 19.sp, lineHeight = 28.sp), color = colors.error)
        }
        if (item.location.isNotEmpty()) Text(item.location, style = caption)
        SelectionContainer {
            Column {
                if (context != null && context.text.isNotBlank() && context.text != item.explanation) {
                    ReadingText(context, body, {}, Modifier.padding(top = 12.dp))
                }
                if (item.explanation.isNotEmpty()) {
                    Text(item.explanation, Modifier.padding(top = 12.dp), style = body)
                }
            }
        }
        if (item.sourceTitle.isNotEmpty()) {
            if (item.sourceUrl.isEmpty()) {
                Text(item.sourceTitle, Modifier.padding(top = 8.dp), style = type.bodyMedium)
            } else {
                EvidenceLink(item.sourceTitle, item.sourceUrl)
            }
        }
        if (item.description.isNotEmpty()) {
            Text(item.description, Modifier.padding(top = 12.dp), style = caption)
        }
        if (item.image.isNotEmpty()) CorrectionPhoto(item.image)
        if (item.pdf.isNotEmpty()) EvidenceLink(stringResource(R.string.open_page), item.pdf)
        if (item.image.isNotEmpty()) EvidenceLink(stringResource(R.string.open_photo), item.image)
    }
}

@Composable
private fun EvidenceLink(title: String, url: String) {
    val open = openSource()
    val pdf = isSourcePdf(url)
    // O rodapé é uma janela própria. Manter a nota e sua rolagem sob o PDF.
    var show by rememberSaveable(url) { mutableStateOf(false) }
    if (show) PdfDialog(url) { show = false }
    val colors = MaterialTheme.colorScheme
    Row(Modifier.clickable(role = Role.Button, onClickLabel = if (pdf) title else stringResource(R.string.web_source)) {
        if (pdf) show = true else open(url)
    }
        .heightIn(min = 48.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyMedium, color = colors.primary)
        Icon(painterResource(if (pdf) R.drawable.ic_document else R.drawable.ic_external), null,
            Modifier.padding(start = 6.dp).size(18.dp), colors.primary)
    }
}

@Composable
private fun CorrectionPhoto(url: String) {
    val scope = rememberCoroutineScope()
    var photo by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    var loading by remember(url) { mutableStateOf(false) }
    var failed by remember(url) { mutableStateOf(false) }
    val image = photo
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        when {
            image != null -> {
                // A descrição já aparece na legenda, inclusive quando a foto não está disponível.
                Image(image, null, Modifier.fillMaxWidth().padding(vertical = 12.dp).testTag("photo"),
                    contentScale = ContentScale.FillWidth)
            }
            loading -> Text(stringResource(R.string.photo_loading), Modifier.padding(vertical = 12.dp),
                style = type.bodyMedium, color = colors.secondary)
            else -> {
                if (failed) {
                    Text(stringResource(R.string.photo_unavailable), Modifier.padding(top = 8.dp),
                        style = type.bodyMedium, color = colors.error)
                }
                Box(
                    Modifier.testTag("show-photo")
                        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.photo_request)) {
                            loading = true
                            Usage.action("foto", "abrir", "correcao")
                            scope.launch {
                                photo = withContext(Dispatchers.IO) { readCorrectionPhoto(url)?.asImageBitmap() }
                                failed = photo == null
                                if (failed) Usage.error("foto", "correcao") else Usage.success("foto", "correcao")
                                loading = false
                            }
                        }
                        .heightIn(min = 48.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(stringResource(if (failed) R.string.retry else R.string.show_photo),
                        style = type.titleMedium, color = colors.primary)
                }
            }
        }
    }
}
