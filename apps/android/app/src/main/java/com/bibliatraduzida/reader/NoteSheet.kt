package com.bibliatraduzida.reader

import androidx.activity.addCallback
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bibliatraduzida.R
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteSheet(note: Note, editionName: String? = null, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val height = LocalWindowInfo.current.containerDpSize.height
    var detail by rememberSaveable(note) { mutableStateOf<Int?>(null) }
    val correction = (note.initialCorrection ?: detail)?.let { note.corrections.getOrNull(it) }
    val nested = note.initialCorrection == null && correction != null
    if (note.initialCorrection == null) PanelView("nota")
    if (correction != null) PanelView("correcao", if (nested) "nota" else LocalUsageScreen.current)
    val label = if (correction == null) note.label else RichText(
        stringResource(if (correction.suggestion.isEmpty()) R.string.erased_passage else R.string.editorial_suggestion),
    )
    val open: (String) -> Unit = remember(note) {
        { target -> detail = target.toIntOrNull()?.takeIf { it in note.corrections.indices } }
    }
    val back = { detail = null }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = colors.surface,
        contentColor = colors.onSurface,
        tonalElevation = 0.dp,
        sheetMaxWidth = 640.dp,
        modifier = Modifier.semantics { paneTitle = label.text }.onEscape(if (nested) back else onDismiss),
    ) {
        if (nested) {
            // Como na grade de capítulos, a janela da folha recebe Voltar antes da atividade.
            val dispatcher = LocalView.current.findViewTreeOnBackPressedDispatcherOwner()?.onBackPressedDispatcher
            DisposableEffect(dispatcher) {
                val callback = dispatcher?.addCallback { back() }
                onDispose { callback?.remove() }
            }
        }
        val close = remember { FocusRequester() }
        val returnToNote = remember { FocusRequester() }
        val panel = remember { FocusRequester() }
        val window = LocalWindowInfo.current
        val keyboard = LocalInputModeManager.current.inputMode == InputMode.Keyboard
        LaunchedEffect(window.isWindowFocused, keyboard, nested) {
            // Esc também precisa alcançar a folha depois de um toque, quando nenhum
            // botão recebeu foco de teclado. O alvo neutro não adiciona outro controle.
            if (window.isWindowFocused) {
                val target = if (!keyboard) panel else if (nested) returnToNote else close
                target.requestFocus()
            }
        }
        BoxWithConstraints(Modifier.focusRequester(panel).focusTarget()
            .fillMaxWidth().heightIn(max = height * if (height < 500.dp) .9f else .72f)) {
            val labelStyle = MaterialTheme.typography.titleMedium.copy(
                color = colors.primary, fontStyle = FontStyle.Italic,
            )
            // Reservar espaço para as margens e o botão. Títulos grandes acompanham o corpo.
            val controls = if (nested) 116.dp else 82.dp
            val moveLabel = rememberTextMeasurer().measure(
                label.text, labelStyle, maxLines = 2,
                constraints = Constraints(maxWidth = (constraints.maxWidth - with(LocalDensity.current) { controls.roundToPx() }).coerceAtLeast(1)),
            ).hasVisualOverflow
            Column {
                if (editionName != null) {
                    Text(editionName, Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.bodySmall,
                        color = colors.secondary)
                }
                Row(
                    Modifier.fillMaxWidth().padding(start = if (nested) 10.dp else 24.dp, end = 10.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (nested) {
                        IconButton(onClick = back, modifier = Modifier.focusRequester(returnToNote)) {
                            Icon(painterResource(R.drawable.ic_up), stringResource(R.string.back_to_note),
                                Modifier.rotate(-90f), colors.primary)
                        }
                    }
                    ReadingText(
                        if (moveLabel) RichText(stringResource(R.string.note)) else label,
                        labelStyle,
                        showNote = open,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    IconButton(modifier = Modifier.focusRequester(close), onClick = {
                        scope.launch {
                            state.hide()
                            if (!state.isVisible) onDismiss()
                        }
                    }) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close_note))
                    }
                }
                HorizontalDivider(color = colors.outlineVariant)
                // A nota mantém seu deslocamento enquanto o detalhe ocupa a mesma folha.
                val noteScroll = rememberScrollState()
                val modifier = Modifier.weight(1f, fill = false)
                key(correction) {
                    val scroll = if (correction == null) noteScroll else rememberScrollState()
                    Box(modifier) {
                        Column(
                            Modifier.fillMaxWidth().testTag("noteBody")
                                .scrollIndicator(scroll).verticalScroll(scroll)
                                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 32.dp),
                        ) {
                            if (moveLabel) {
                                ReadingText(label, labelStyle, open, Modifier.padding(bottom = 12.dp).semantics { heading() })
                            }
                            val body = MaterialTheme.typography.bodyMedium.copy(fontSize = 17.sp, lineHeight = 27.sp)
                            if (correction != null) {
                                CorrectionDetail(correction, if (nested) null else note.text, body)
                            } else if (note.diagrams.isNotEmpty()) {
                                IllustratedNote(note, body, open)
                            } else {
                                SelectionContainer { ReadingText(note.text, body, open, Modifier.testTag("note-text")) }
                            }
                        }
                        if (scroll.canScrollForward) {
                            Box(
                                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(36.dp)
                                    .background(Brush.verticalGradient(listOf(colors.surface.copy(alpha = 0f), colors.surface))),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.scrollIndicator(scroll: ScrollState): Modifier {
    val color = MaterialTheme.colorScheme.secondary
    return drawWithContent {
        drawContent()
        val maximum = scroll.maxValue
        if (maximum > 0 && maximum != Int.MAX_VALUE) {
            val height = size.height * size.height / (size.height + maximum)
            val y = (size.height - height) * scroll.value / maximum
            drawRoundRect(color, Offset(size.width - 8.dp.toPx(), y), Size(3.dp.toPx(), height), CornerRadius(2.dp.toPx()))
        }
    }
}
