package com.bibliatraduzida.reader

import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bibliatraduzida.BuildConfig
import com.bibliatraduzida.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class TextMenu(val pending: Boolean, val open: () -> Unit)
internal val LocalTextMenu = staticCompositionLocalOf { TextMenu(false) {} }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TextPanel(
    revision: Long, progress: TextProgress, apply: (TextSnapshot) -> Unit, close: () -> Unit,
) {
    val status = progress.status ?: return
    PanelView("atualizacoes", "menu")
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val title = stringResource(R.string.text_updates)
    val date = remember { SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale.forLanguageTag("pt-BR")) }
    val ready = status.installed.updated && revision != status.installed.revision
    val offer = status.pending != null && !ready && progress.error != R.string.text_missing_book
    val idle = progress.action == null
    val checking = progress.action == TextAction.CHECK
    val transferring = progress.action == TextAction.INSTALL && progress.completed < progress.total
    val remove = if (status.installed.updated) R.string.text_remove else R.string.text_discard
    var confirm by rememberSaveable { mutableStateOf(false) }
    fun start(action: TextAction) = TextUpdates.start(context, action)

    ModalBottomSheet(
        onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = 560.dp, containerColor = colors.surface, contentColor = colors.onSurface,
        tonalElevation = 0.dp, modifier = Modifier.semantics { paneTitle = title }.onEscape(close),
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = LocalWindowInfo.current.containerDpSize.height * .87f)) {
            val scroll = rememberScrollState()
            LaunchedEffect(progress.action, progress.error) { scroll.scrollTo(0) }
            Column(Modifier.weight(1f, fill = false).verticalScroll(scroll)
                .padding(horizontal = 20.dp, vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_update), null, tint = colors.primary)
                    Text(title, Modifier.weight(1f).padding(start = 10.dp).semantics { heading() },
                        style = type.titleMedium.copy(fontSize = 19.sp, lineHeight = 27.sp))
                    if (offer && idle) {
                        IconButton({ start(TextAction.CHECK) }) {
                            Icon(painterResource(R.drawable.ic_refresh), stringResource(R.string.text_check),
                                tint = colors.primary)
                        }
                    }
                }
                Text(stringResource(R.string.text_version, date.format(Date(status.installed.revision * 1000)),
                    BuildConfig.VERSION_NAME), Modifier.padding(top = 6.dp), style = type.bodySmall, color = colors.secondary)
                Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val message = when {
                        checking -> R.string.text_checking
                        progress.action == TextAction.REMOVE -> R.string.text_removing
                        transferring -> R.string.text_transfer
                        progress.action == TextAction.INSTALL -> R.string.text_finishing
                        progress.error != null -> progress.error
                        ready -> R.string.text_ready
                        progress.paused -> R.string.text_paused
                        offer -> null
                        progress.checkedNow -> R.string.text_no_changes
                        else -> R.string.text_info
                    }
                    if (message != null) Text(stringResource(message), style = type.bodyMedium,
                        color = if (progress.error != null) colors.error else colors.onSurface)
                    if (transferring) {
                        LinearProgressIndicator(progress = { progress.completed.toFloat() / progress.total },
                            modifier = Modifier.fillMaxWidth(), color = colors.primary, trackColor = colors.primaryContainer)
                        Text(stringResource(R.string.text_progress, progress.completed, progress.total),
                            style = type.labelLarge)
                    } else if (!idle) {
                        LinearProgressIndicator(Modifier.fillMaxWidth(), color = colors.primary, trackColor = colors.primaryContainer)
                    }
                    if (idle && status.checked > 0) {
                        Text(stringResource(R.string.text_checked, date.format(Date(status.checked))),
                            style = type.bodySmall, color = colors.secondary)
                    }
                }
                if (idle && offer) {
                    PendingBooks(status.remaining)
                    Spacer(Modifier.height(12.dp))
                }
                if (idle && (status.installed.updated || status.validated.isNotEmpty())) {
                    TextButton({ confirm = true }, Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(remove), style = type.labelLarge)
                    }
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = colors.outlineVariant)
            FlowRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(close, Modifier.heightIn(min = 48.dp).testTag("updates-close")) {
                    Text(stringResource(R.string.text_close), style = type.labelLarge)
                }
                if (idle || checking || transferring) {
                    val label = when {
                        transferring -> R.string.text_pause
                        ready -> R.string.text_apply
                        checking || !offer -> R.string.text_check
                        status.remaining.isEmpty() -> R.string.text_finish
                        progress.paused || status.validated.isNotEmpty() -> R.string.text_resume
                        else -> R.string.text_install
                    }
                    Button(onClick = {
                        when {
                            transferring -> TextUpdates.pause(context)
                            ready -> {
                                Usage.action("atualizacoes", "aplicar", "painel")
                                apply(status.installed)
                                close()
                            }
                            offer -> start(TextAction.INSTALL)
                            else -> start(TextAction.CHECK)
                        }
                    }, enabled = !checking, modifier = Modifier.heightIn(min = 48.dp).testTag("updates-primary"),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(contentColor = colors.surface,
                            disabledContainerColor = colors.primaryContainer, disabledContentColor = colors.secondary)) {
                        Text(stringResource(label), style = type.labelLarge, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
    if (confirm) {
        AlertDialog(
            containerColor = colors.surface, onDismissRequest = { confirm = false },
            text = { Text(stringResource(if (status.installed.updated) R.string.text_confirm else R.string.text_discard_confirm),
                style = type.bodyMedium) },
            confirmButton = {
                TextButton({ confirm = false; start(TextAction.REMOVE) }) { Text(stringResource(remove)) }
            },
            dismissButton = {
                TextButton({ confirm = false }) { Text(stringResource(R.string.text_cancel)) }
            },
        )
    }
}

@Composable
private fun PendingBooks(remaining: List<TextPackage>) {
    val context = LocalContext.current
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    if (remaining.isEmpty()) {
        Text(stringResource(R.string.text_local), style = type.bodyMedium)
        return
    }
    val size = Formatter.formatFileSize(context, remaining.sumOf { it.size.toLong() })
    Text(stringResource(R.string.text_total, size), style = type.titleMedium)
    for ((edition, books) in remaining.groupBy { it.editionName }) {
        Text(edition, Modifier.padding(top = 12.dp), style = type.labelLarge, color = colors.secondary)
        for (pack in books) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(pack.book.indexTitle, Modifier.weight(1f).padding(end = 8.dp), style = type.bodyMedium)
                Text(Formatter.formatFileSize(context, pack.size.toLong()), style = type.bodySmall, color = colors.secondary)
            }
        }
    }
}
