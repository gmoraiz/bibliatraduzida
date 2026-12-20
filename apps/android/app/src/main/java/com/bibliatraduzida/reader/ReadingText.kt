package com.bibliatraduzida.reader

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.bibliatraduzida.R

@Composable
internal fun ReadingText(
    value: RichText,
    style: TextStyle,
    showNote: (String) -> Unit,
    modifier: Modifier = Modifier,
    introduction: Boolean = false,
    lines: ReadingLines? = null,
    preview: Boolean = false,
) {
    if (value.calls.isEmpty() && value.italics.isEmpty() && value.bold.isEmpty() && value.superscript.isEmpty()) {
        Text(value.text, style = style, modifier = modifier, onTextLayout = { lines?.text = it })
        return
    }
    val colors = MaterialTheme.colorScheme
    val text = remember(value, colors, showNote, introduction, preview) {
        buildAnnotatedString {
            // Manter o sinal junto da palavra anterior sem deslocar os intervalos editoriais.
            if (introduction || value.calls.isEmpty()) {
                append(value.text)
            } else {
                val display = StringBuilder(value.text)
                for (call in value.calls) {
                    if (!call.correction && call.start > 0 && display[call.start - 1] == ' ') display[call.start - 1] = '\u00a0'
                }
                append(display)
            }
            for (range in value.italics) {
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), range.first, range.last + 1)
            }
            for (range in value.bold) {
                addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), range.first, range.last + 1)
            }
            for (range in value.superscript) {
                addStyle(SpanStyle(fontSize = .74.em, baselineShift = BaselineShift.Superscript), range.first, range.last + 1)
            }
            for (call in value.calls) {
                val color = if (call.correction) colors.error else colors.primary
                if (preview) {
                    addStyle(SpanStyle(color = color), call.start, call.end)
                    continue
                }
                val link = LinkAnnotation.Clickable(
                    tag = call.target,
                    styles = TextLinkStyles(
                        // A chamada editorial explícita segue a linha de base (fn-inline na web).
                        style = SpanStyle(
                            color = color,
                            textDecoration = if (introduction) TextDecoration.Underline else null,
                        ),
                        focusedStyle = SpanStyle(textDecoration = TextDecoration.Underline),
                        pressedStyle = SpanStyle(background = colors.primaryContainer),
                    ),
                ) { showNote(call.target) }
                addLink(link, call.start, call.end)
            }
        }
    }
    if (preview || value.calls.isEmpty()) {
        Text(text, style = style, modifier = modifier, onTextLayout = { lines?.text = it })
        return
    }
    val action = stringResource(if (introduction) R.string.follow_link else R.string.open_note)
    val correction = stringResource(R.string.open_correction)
    val occurrence = stringResource(R.string.correction_occurrence)
    val actions = remember(value, action, correction, occurrence, showNote, introduction) {
        // Uma mesma nota pode apontar para duas lacunas com o mesmo sinal (Dn 13,17).
        val markers = if (!introduction && value.calls.size > 1 && value.calls.any { it.correction }) {
            value.calls.filter { it.correction }.map { value.text.substring(it.start, it.end) }
        } else emptyList()
        var index = 0
        value.calls.map { call ->
            val sign = value.text.substring(call.start, call.end)
            val label = if (call.correction && !introduction) {
                val total = markers.count { it == sign }
                val n = index++
                val marker = if (total > 1) occurrence.format(sign, markers.take(n + 1).count { it == sign }, total) else sign
                correction.format(marker)
            } else action.format(sign)
            CustomAccessibilityAction(label) {
                showNote(call.target)
                true
            }
        }
    }
    val targets = if (!introduction) remember(value) { NoteTargets() } else null
    val touch = if (targets == null) modifier else modifier.noteTaps(value, targets, showNote)
    Text(
        text, style = style,
        onTextLayout = { result -> lines?.text = result; targets?.layout = result },
        modifier = if (actions.isEmpty()) touch else touch.semantics { customActions = actions },
    )
}

// O LinkAnnotation continua a tratar o glifo, o foco e a ativação por teclado.
// Nos espaços próximos, aceitar apenas um toque curto e escolher o sinal mais próximo.
private class NoteTargets {
    var layout: TextLayoutResult? = null

    fun nearby(point: Offset, calls: List<NoteCall>, radius: Float): NoteCall? {
        val result = layout ?: return null
        var nearest: NoteCall? = null
        var distance = Float.POSITIVE_INFINITY
        for (call in calls) {
            val first = result.getBoundingBox(call.start)
            val last = result.getBoundingBox(call.end - 1)
            if (first.top != last.top) {
                if (result.getOffsetForPosition(point) in call.start until call.end) return null
                continue
            }
            val center = Offset((first.left + last.right) / 2f, first.center.y)
            val delta = point - center
            if (point.x in first.left..last.right && point.y in first.top..first.bottom) return null
            if (kotlin.math.abs(delta.x) <= radius && kotlin.math.abs(delta.y) <= radius &&
                delta.getDistanceSquared() < distance) {
                nearest = call
                distance = delta.getDistanceSquared()
            }
        }
        return nearest
    }
}

private fun Modifier.noteTaps(value: RichText, targets: NoteTargets, open: (String) -> Unit) =
    pointerInput(targets, open) {
        val radius = 24.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val call = targets.nearby(down.position, value.calls, radius) ?: return@awaitEachGesture
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                if (change.id != down.id || change.isConsumed ||
                    change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis ||
                    (change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                if (!change.pressed) {
                    change.consume()
                    open(call.target)
                    break
                }
            }
        }
    }
