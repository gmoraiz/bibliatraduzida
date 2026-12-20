package com.bibliatraduzida.reader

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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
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
internal fun NoteSheet(note: Note, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val height = LocalWindowInfo.current.containerDpSize.height
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = colors.surface,
        contentColor = colors.onSurface,
        tonalElevation = 0.dp,
        sheetMaxWidth = 640.dp,
        modifier = Modifier.semantics { paneTitle = note.label.text },
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().heightIn(max = height * if (height < 500.dp) .9f else .72f)) {
            val labelStyle = MaterialTheme.typography.titleMedium.copy(
                color = colors.primary, fontStyle = FontStyle.Italic,
            )
            // Reservar espaço para as margens e o botão. Títulos grandes acompanham o corpo.
            val moveLabel = rememberTextMeasurer().measure(
                note.label.text, labelStyle, maxLines = 2,
                constraints = Constraints(maxWidth = (constraints.maxWidth - with(LocalDensity.current) { 82.dp.roundToPx() }).coerceAtLeast(1)),
            ).hasVisualOverflow
            Column {
                Row(
                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 10.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReadingText(
                        if (moveLabel) RichText(stringResource(R.string.note)) else note.label,
                        labelStyle,
                        showNote = {},
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    IconButton(onClick = {
                        scope.launch {
                            state.hide()
                            if (!state.isVisible) onDismiss()
                        }
                    }) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close_note))
                    }
                }
                HorizontalDivider(color = colors.outlineVariant)
                val scroll = rememberScrollState()
                Box(Modifier.weight(1f, fill = false)) {
                    Column(
                        Modifier.fillMaxWidth().testTag("noteBody")
                            .scrollIndicator(scroll).verticalScroll(scroll)
                            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 32.dp),
                    ) {
                        if (moveLabel) {
                            ReadingText(note.label, labelStyle, {}, Modifier.padding(bottom = 12.dp).semantics { heading() })
                        }
                        SelectionContainer {
                            ReadingText(
                                note.text,
                                MaterialTheme.typography.bodyMedium.copy(fontSize = 17.sp, lineHeight = 27.sp),
                                showNote = {},
                            )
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

@Composable
private fun Modifier.scrollIndicator(scroll: ScrollState): Modifier {
    val color = MaterialTheme.colorScheme.outline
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
