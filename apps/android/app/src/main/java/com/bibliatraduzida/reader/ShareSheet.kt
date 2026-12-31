package com.bibliatraduzida.reader

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bibliatraduzida.R
import com.bibliatraduzida.ui.darkColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ShareFormat(val label: Int, val tag: String, val metric: String) {
    Pdf(R.string.share_pdf, "share-pdf", "pdf"),
    Text(R.string.share_text, "share-text", "texto"),
    Image(R.string.share_picture, "share-image", "imagem"),
    Link(R.string.share_link, "share-link", "link"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShareSheet(
    chapter: Chapter, edition: Edition, location: Location, range: PassageRange?,
    primary: Location = location, compared: List<String> = emptyList(),
    change: (PassageRange) -> Unit, dismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val passage = remember(range, chapter, edition, location, primary, compared) {
        chapter.toSharedPassage(edition, location, range, primary, compared)
    }
    if (passage == null) {
        LaunchedEffect(Unit) { dismiss() }
        return
    }
    PanelView("compartilhar", if (range == null) "capitulo" else "versiculo")
    val canExtend = range != null && range == chapter.fullVerseRange(range.first, range.last)
    val height = LocalWindowInfo.current.containerDpSize.height
    val dark = colors.background == darkColors.background
    val formats = if (passage.wholeChapter) ShareFormat.entries else ShareFormat.entries.drop(1)
    var format by rememberSaveable { mutableStateOf(formats.first()) }
    var includeLink by rememberSaveable { mutableStateOf(true) }
    var allPages by rememberSaveable { mutableStateOf(true) }
    var page by rememberSaveable(range, format) { mutableIntStateOf(0) }
    val images = format == ShareFormat.Image
    val pdf = format == ShareFormat.Pdf
    val file = images || pdf
    val scope = rememberCoroutineScope()
    var completed by remember { mutableIntStateOf(-1) }
    val busy = completed >= 0
    var error by remember(format, range) { mutableStateOf(false) }
    val message = remember(format, includeLink, passage) {
        if (format == ShareFormat.Link) passage.link else if (includeLink) passage.message else passage.citation
    }
    var artwork by remember(passage, dark, format) { mutableStateOf<ShareArtwork?>(null) }
    var preview by remember(passage, dark, format, page) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(passage, format, dark, page) {
        if (!file || preview != null) return@LaunchedEffect
        try {
            val layout = artwork ?: withContext(Dispatchers.Default) { ShareArtwork(context, passage, dark, pdf) }
            artwork = layout
            if (page >= layout.pageCount) page = 0
            else preview = withContext(Dispatchers.Default) { layout.render(page, width = 720) }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            Usage.error("compartilhar", format.metric, "previa")
            error = true
        }
    }
    val count = artwork?.pageCount ?: 1
    val sendCount = if (allPages || pdf) count else 1
    val title = passage.reference
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = dismiss, sheetState = sheetState, sheetMaxWidth = 600.dp,
        containerColor = colors.surface, contentColor = colors.onSurface, tonalElevation = 0.dp,
        modifier = Modifier.semantics { paneTitle = title }.onEscape(dismiss),
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = height * .85f).testTag("share-sheet")
            .padding(horizontal = 20.dp).padding(bottom = 12.dp)) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = type.titleMedium.copy(fontSize = 19.sp, lineHeight = 27.sp),
                            modifier = Modifier.testTag("share-reference").semantics { heading() })
                        Text(passage.edition, style = type.bodySmall, color = colors.secondary)
                    }
                    if (canExtend) {
                        @Composable
                        fun step(by: Int, label: Int, tag: String) {
                            val target = range.last + by
                            val enabled = target in range.first..chapter.verses.lastIndex && !busy
                            val description = stringResource(label)
                            IconButton({ change(chapter.fullVerseRange(range.first, target)) },
                                Modifier.testTag(tag), enabled = enabled) {
                                Text(if (by < 0) "−" else "+", style = type.titleMedium.copy(fontSize = 22.sp),
                                    color = if (enabled) colors.primary else colors.outline,
                                    modifier = Modifier.semantics { contentDescription = description })
                            }
                        }
                        step(-1, R.string.share_less, "share-less")
                        step(1, R.string.share_more, "share-more")
                    }
                    IconButton(dismiss, Modifier.testTag("share-close")) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.share_close), tint = colors.secondary)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Segments(
                    formats.map { stringResource(it.label) }, formats.map { it.tag }, formats.indexOf(format),
                ) {
                    if (!busy) {
                        format = formats[it]
                        Usage.action("compartilhar", "formato", format.metric)
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (file) {
                    val bitmap = preview
                    val art = artwork
                    val notice = art?.continuation
                    if (notice != null) Text(
                        stringResource(if (passage.wholeChapter) R.string.share_image_limit else R.string.share_text_limit, notice),
                        style = type.bodySmall, color = colors.onSurfaceVariant,
                        modifier = Modifier.testTag("share-continuation").padding(bottom = 10.dp),
                    )
                    val proportion = if (notice != null) .34f else .425f
                    Box(Modifier.fillMaxWidth().height((height * proportion).coerceIn(180.dp, 420.dp)),
                        contentAlignment = Alignment.Center) {
                        if (bitmap != null && art != null) {
                            val tag = if (pdf) "share-pdf-preview" else "share-image-preview"
                            key(page, format) {
                                if (bitmap.height > bitmap.width * 1.6f) {
                                    Column(Modifier.fillMaxHeight().verticalScroll(rememberScrollState())) {
                                        Image(bitmap.asImageBitmap(), art.pageText(page),
                                            Modifier.widthIn(max = 368.dp).fillMaxWidth()
                                                .aspectRatio(bitmap.width.toFloat() / bitmap.height).testTag(tag))
                                    }
                                } else {
                                    Image(bitmap.asImageBitmap(), art.pageText(page),
                                        Modifier.fillMaxHeight().aspectRatio(bitmap.width.toFloat() / bitmap.height)
                                            .testTag(tag))
                                }
                            }
                        } else if (!error) CircularProgressIndicator()
                    }
                    if (count > 1) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            IconButton({ page-- }, Modifier.testTag("share-prev"), enabled = !busy && page > 0) {
                                Icon(painterResource(R.drawable.ic_up), stringResource(R.string.share_prev_image),
                                    Modifier.rotate(-90f))
                            }
                            Text(stringResource(R.string.share_page, page + 1, count),
                                style = type.labelLarge, modifier = Modifier.padding(horizontal = 10.dp))
                            IconButton({ page++ }, Modifier.testTag("share-next"), enabled = !busy && page + 1 < count) {
                                Icon(painterResource(R.drawable.ic_up), stringResource(R.string.share_next_image),
                                    Modifier.rotate(90f))
                            }
                        }
                        if (images) Option(allPages, stringResource(R.string.share_all_pages, count),
                            "share-all", !busy) { allPages = it }
                    } else Spacer(Modifier.height(16.dp))
                } else {
                    key(format, range) {
                        LazyColumn(Modifier.fillMaxWidth().heightIn(max = height * .37f),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            contentPadding = PaddingValues(vertical = 6.dp)) {
                            if (format == ShareFormat.Text) {
                                items(passage.parts) { part ->
                                    Column(Modifier.testTag("share-body")) {
                                        if (part.heading.text.isNotBlank()) {
                                            ReadingText(part.heading, type.bodySmall, {}, preview = true)
                                        }
                                        Row {
                                            if (part.number.isNotBlank()) {
                                                Text(part.number, Modifier.alignByBaseline().padding(end = 8.dp),
                                                    style = type.labelLarge, color = colors.primary)
                                            }
                                            ReadingText(part.text, type.bodyMedium, {}, Modifier.alignByBaseline(),
                                                preview = true)
                                        }
                                    }
                                }
                            }
                            if (format == ShareFormat.Link || includeLink) {
                                item {
                                    Text(passage.link, style = if (format == ShareFormat.Link) type.bodyMedium else type.bodySmall,
                                        color = colors.primary, modifier = Modifier.testTag("share-url"))
                                }
                            }
                        }
                    }
                    if (format == ShareFormat.Text) Option(includeLink, stringResource(R.string.share_add_link),
                        "include-link", true) { includeLink = it }
                    else Spacer(Modifier.height(18.dp))
                }
                if (error) Text(stringResource(R.string.share_error), style = type.bodyMedium, color = colors.error)
            }
            if (busy) {
                Text(stringResource(if (pdf) R.string.share_pdf_progress else R.string.share_progress,
                    completed, sendCount), style = type.bodyMedium)
                LinearProgressIndicator(progress = { completed.toFloat() / sendCount },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp))
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!file) {
                        TextButton({
                            context.copyPassage(title, message)
                            Usage.success("compartilhar", format.metric, "copiar")
                            dismiss()
                        }, Modifier.heightIn(min = 48.dp).testTag("share-copy")) {
                            Text(stringResource(R.string.share_copy), style = type.titleMedium)
                        }
                    }
                    Button(
                        onClick = {
                            if (!file) {
                                context.shareText(passage.edition, message, format.metric)
                            } else {
                                val art = artwork ?: return@Button
                                error = false
                                completed = 0
                                scope.launch {
                                    try {
                                        val intent = if (pdf) context.pdfIntent(art, title) { completed = it }
                                        else context.imageIntent(art, title, if (allPages) null else page) { completed = it }
                                        context.startActivity(Intent.createChooser(intent, null))
                                        Usage.success("compartilhar", format.metric, "abrir_seletor")
                                    } catch (cancel: CancellationException) {
                                        throw cancel
                                    } catch (_: Exception) {
                                        Usage.error("compartilhar", format.metric, "exportar")
                                        error = true
                                    } finally {
                                        completed = -1
                                    }
                                }
                            }
                        },
                        enabled = !file || preview != null,
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("share-send"),
                        colors = ButtonDefaults.buttonColors(contentColor = colors.surface),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(if (pdf) stringResource(R.string.share_pdf_send)
                            else if (images) pluralStringResource(R.plurals.share_image_count, sendCount, sendCount)
                            else stringResource(R.string.share_selection),
                            style = type.titleMedium, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun Option(value: Boolean, label: String, tag: String, enabled: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag)
        .toggleable(value = value, role = Role.Checkbox, enabled = enabled, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically) {
        Checkbox(value, onCheckedChange = null, enabled = enabled,
            colors = CheckboxDefaults.colors(checkmarkColor = MaterialTheme.colorScheme.surface))
        Text(label, Modifier.padding(start = 10.dp), style = MaterialTheme.typography.labelLarge)
    }
}
