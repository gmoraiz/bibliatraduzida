package com.bibliatraduzida.reader

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.em
import com.bibliatraduzida.R

@Composable
internal fun ReadingText(
    value: RichText,
    style: TextStyle,
    showNote: (String) -> Unit,
    modifier: Modifier = Modifier,
    introduction: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val text = remember(value, colors, showNote, introduction) {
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
                val link = LinkAnnotation.Clickable(
                    tag = call.key,
                    styles = TextLinkStyles(
                        // A chamada editorial explícita segue a linha de base (fn-inline na web).
                        style = SpanStyle(
                            color = if (call.correction) colors.error else colors.primary,
                            textDecoration = if (introduction) TextDecoration.Underline else null,
                        ),
                        focusedStyle = SpanStyle(textDecoration = TextDecoration.Underline),
                        pressedStyle = SpanStyle(background = colors.primaryContainer),
                    ),
                ) { showNote(call.key) }
                addLink(link, call.start, call.end)
            }
        }
    }
    val actions = value.calls.map { call ->
        val sign = value.text.substring(call.start, call.end)
        CustomAccessibilityAction(stringResource(if (introduction) R.string.follow_link else R.string.open_note, sign)) {
            showNote(call.key)
            true
        }
    }
    Text(
        text,
        style = style,
        modifier = if (actions.isEmpty()) modifier else modifier.semantics { customActions = actions },
    )
}
