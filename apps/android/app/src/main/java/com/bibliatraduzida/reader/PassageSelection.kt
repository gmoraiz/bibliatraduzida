package com.bibliatraduzida.reader

import android.graphics.Rect
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.magnifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setSelection
import androidx.compose.ui.semantics.textSelectionRange
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.bibliatraduzida.R
import kotlin.math.roundToInt

// A lista descarta as linhas que saem da tela. Conservar os dois limites no
// capítulo e usar as medidas dos itens visíveis apenas para o gesto e o desenho.
internal class PassageSelection(val list: LazyListState, val turn: PageTurn) {
    private class Row(val lines: ReadingLines) {
        var coords: LayoutCoordinates? = null
    }
    // Uma seleção pertence sempre a uma única edição. O índice no capítulo
    // pode ser diferente do índice da linha na comparação.
    private val rows = mutableMapOf<Pair<String?, Int>, Row>()
    var editionId by mutableStateOf<String?>(null)
        private set
    var range by mutableStateOf<PassageRange?>(null)
        private set
    var dragging by mutableStateOf(Offset.Unspecified)
    var viewport: LayoutCoordinates? = null
    private var fixed: Pair<Int, Int>? = null

    fun clear() {
        range = null
        dragging = Offset.Unspecified
        turn.textSelected = false
    }

    @Composable
    fun Modifier.row(index: Int, lines: ReadingLines, edition: String? = null): Modifier {
        val row = remember(lines) { Row(lines) }
        DisposableEffect(row, edition, index) {
            val key = edition to index
            rows[key] = row
            onDispose { if (rows[key] === row) rows.remove(key) }
        }
        val shade = MaterialTheme.colorScheme.primary.copy(alpha = .23f)
        fun localRange(length: Int): TextRange? {
            val r = range ?: return null
            if (editionId != edition || index !in r.first..r.last) return null
            return TextRange(if (r.first == index) r.start else 0, if (r.last == index) r.end else length)
        }
        return onGloballyPositioned { row.coords = it }.drawBehind {
            val layout = lines.text ?: return@drawBehind
            val part = localRange(layout.layoutInput.text.length) ?: return@drawBehind
            drawPath(layout.getPathForRange(part.start, part.end), shade)
        }.semantics {
            localRange(lines.text?.layoutInput?.text?.length ?: 0)?.let { textSelectionRange = it }
            setSelection { start, end, _ ->
                val length = lines.text?.layoutInput?.text?.length ?: return@setSelection false
                if (start !in 0..length || end !in 0..length) return@setSelection false
                if (start == end) clear() else {
                    editionId = edition
                    range = PassageRange(index, minOf(start, end), index, maxOf(start, end))
                    turn.textSelected = true
                }
                true
            }
        }
    }

    private fun Row.origin(): Offset? {
        val item = coords?.takeIf { it.isAttached } ?: return null
        val parent = viewport?.takeIf { it.isAttached } ?: return null
        return parent.localPositionOf(item, Offset.Zero)
    }

    fun handle(first: Boolean): Offset? {
        val r = range ?: return null
        val row = rows[editionId to (if (first) r.first else r.last)] ?: return null
        val layout = row.lines.text ?: return null
        val origin = row.origin() ?: return null
        val index = (if (first) r.start else r.end - 1).coerceIn(0, layout.layoutInput.text.lastIndex.coerceAtLeast(0))
        val box = layout.getBoundingBox(index)
        return origin + Offset(if (first) box.left else box.right, box.bottom)
    }

    private fun hit(position: Offset, strict: Boolean, action: (Int, TextLayoutResult, Int) -> Unit) {
        var distance = Float.MAX_VALUE
        var best: Row? = null
        var index = 0
        var point = Offset.Zero
        for ((key, row) in rows) {
            if (!strict && key.first != editionId) continue
            val origin = row.origin() ?: continue
            val layout = row.lines.text ?: continue
            if (origin.y + layout.size.height < 0 || origin.y > list.layoutInfo.viewportSize.height) continue
            val local = position - origin
            val gap = maxOf(-local.y, local.y - layout.size.height, 0f)
            if (strict && (gap > 0 || local.x !in 0f..layout.size.width.toFloat())) continue
            if (gap < distance) {
                best = row
                if (strict) editionId = key.first
                index = key.second
                distance = gap
                point = local
            }
        }
        val layout = best?.lines?.text ?: return
        val length = layout.layoutInput.text.length
        if (length == 0) return
        val offset = when {
            point.y < 0 -> 0
            point.y > layout.size.height -> length
            else -> layout.getOffsetForPosition(point)
        }
        action(index, layout, offset)
    }

    fun selectWord(point: Offset) {
        hit(point, true) { index, layout, offset ->
            val word = layout.getWordBoundary(offset.coerceAtMost(layout.layoutInput.text.lastIndex))
            if (!word.collapsed) {
                range = PassageRange(index, word.min, index, word.max)
                fixed = null
                turn.textSelected = true
            }
        }
    }

    fun begin(first: Boolean) {
        val r = range ?: return
        fixed = if (first) r.last to r.end else r.first to r.start
        turn.textSelected = true
    }

    fun extend(point: Offset) {
        val current = range ?: return
        hit(point, false) { index, _, offset ->
            val before = index < current.first || index == current.first && offset < current.start
            if (fixed == null) {
                if (!before && (index < current.last || index == current.last && offset <= current.end)) return@hit
                begin(before)
            }
            val (other, anchor) = fixed ?: return@hit
            if (index == other && offset == anchor) return@hit
            val beforeAnchor = index < other || index == other && offset < anchor
            range = if (beforeAnchor) PassageRange(index, offset, other, anchor)
                else PassageRange(other, anchor, index, offset)
        }
    }

    fun bounds(view: View, rect: Rect) {
        val parent = viewport?.takeIf { it.isAttached } ?: return
        val loc = IntArray(2)
        view.getLocationInWindow(loc)
        val origin = parent.positionInWindow() - Offset(loc[0].toFloat(), loc[1].toFloat())
        val edge = parent.size.height.toFloat()
        val start = handle(true) ?: Offset.Zero
        val end = handle(false) ?: Offset(parent.size.width.toFloat(), edge)
        val line = 32 * view.resources.displayMetrics.density
        rect.set((origin.x + minOf(start.x, end.x)).roundToInt(),
            (origin.y + (start.y - line).coerceIn(0f, edge)).roundToInt(),
            (origin.x + maxOf(start.x, end.x) + 1).roundToInt(),
            (origin.y + end.y.coerceIn(0f, edge)).roundToInt())
    }
}

@Composable
internal fun Modifier.selectionViewport(selection: PassageSelection?): Modifier {
    if (selection == null) return this
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val color = MaterialTheme.colorScheme.primary.toArgb()
    val density = LocalDensity.current
    val handles = remember(view, color) {
        val attrs = view.context.obtainStyledAttributes(intArrayOf(
            android.R.attr.textSelectHandleLeft, android.R.attr.textSelectHandleRight))
        try { List(2) { attrs.getDrawable(it)?.mutate()?.apply { setTint(color) } } }
        finally { attrs.recycle() }
    }
    val active = selection.dragging.isSpecified
    LaunchedEffect(selection, active, density) {
        if (!active) return@LaunchedEffect
        val edge = with(density) { 54.dp.toPx() }
        var last = withFrameMillis { it }
        while (selection.dragging.isSpecified) {
            val now = withFrameMillis { it }
            val elapsed = (now - last).coerceIn(1, 45)
            last = now
            val pointer = selection.dragging
            if (!pointer.isSpecified) break
            val height = selection.viewport?.size?.height ?: continue
            val speed = ((pointer.y - height + edge).coerceAtLeast(0f) +
                (pointer.y - edge).coerceAtMost(0f)).coerceIn(-edge, edge)
            if (speed != 0f && selection.list.scrollBy(speed * elapsed / 72f) != 0f) {
                selection.extend(pointer)
            }
        }
    }
    return onGloballyPositioned { selection.viewport = it }
        .magnifier(sourceCenter = { selection.dragging })
        .drawWithContent {
            drawContent()
            if (selection.range != null) {
                // A rolagem também pode mudar as coordenadas sem trocar o texto.
                selection.list.firstVisibleItemScrollOffset
                drawIntoCanvas { canvas ->
                    handles.forEachIndexed { index, drawable ->
                        val p = selection.handle(index == 0) ?: return@forEachIndexed
                        if (p.y !in 0f..size.height) return@forEachIndexed
                        // As alças do Android incluem espaço transparente para o dedo.
                        // A ponta fica a 3/4 da largura na esquerda e 1/4 na direita.
                        val icon = drawable ?: return@forEachIndexed
                        val w = icon.intrinsicWidth.coerceAtLeast(24.dp.roundToPx())
                        val h = icon.intrinsicHeight.coerceAtLeast(24.dp.roundToPx())
                        val x = p.x.roundToInt() - if (index == 0) w * 3 / 4 else w / 4
                        val y = p.y.roundToInt()
                        icon.setBounds(x, y, x + w, y + h)
                        icon.draw(canvas.nativeCanvas)
                    }
                }
            }
        }.pointerInput(selection) {
            val radius = 26.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var correction = Offset.Zero
                if (selection.range != null) {
                    val nearest = listOf(true, false).mapNotNull { first ->
                        selection.handle(first)?.let { first to it }
                    }.minByOrNull { (first, p) ->
                        (p + Offset(radius * (if (first) -.45f else .45f), radius * .45f) - down.position).getDistance()
                    }
                    if (nearest == null || (nearest.second - down.position).getDistance() > radius * 1.55f) {
                        selection.clear()
                        return@awaitEachGesture
                    }
                    selection.begin(nearest.first)
                    correction = nearest.second - down.position - Offset(0f, 10.dp.toPx())
                    down.consume()
                } else {
                    val press = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                    selection.selectWord(press.position)
                    if (selection.range == null) return@awaitEachGesture
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    press.consume()
                }
                try {
                    while (true) {
                        val pointer = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                        if (pointer.id != down.id) break
                        pointer.consume()
                        if (!pointer.pressed) break
                        if ((pointer.position - down.position).getDistance() < viewConfiguration.touchSlop &&
                            !selection.dragging.isSpecified) continue
                        val point = pointer.position + correction
                        selection.dragging = point
                        selection.extend(point)
                    }
                } finally {
                    selection.dragging = Offset.Unspecified
                }
            }
        }
}

@Composable
internal fun SelectionActions(
    selection: PassageSelection,
    copy: (PassageRange, Boolean) -> Unit,
    share: (PassageRange) -> Unit,
) {
    val view = LocalView.current
    BackHandler(selection.range != null) { selection.clear() }
    if (selection.range == null || selection.dragging.isSpecified) return
    DisposableEffect(view, selection) {
        var disposing = false
        val callback = object : ActionMode.Callback2() {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                for (label in listOf(R.string.share_copy, R.string.share_selection, R.string.copy_reference)) {
                    menu.add(Menu.NONE, label, Menu.NONE, label).setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
                }
                return true
            }
            override fun onPrepareActionMode(mode: ActionMode, menu: Menu) = false
            override fun onGetContentRect(mode: ActionMode, view: View, outRect: Rect) =
                selection.bounds(view, outRect)
            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                val range = selection.range ?: return false
                if (item.itemId == R.string.share_selection) share(range)
                else copy(range, item.itemId == R.string.copy_reference)
                selection.clear()
                return true
            }
            override fun onDestroyActionMode(mode: ActionMode) {
                if (!disposing) selection.clear()
            }
        }
        val mode = view.startActionMode(callback, ActionMode.TYPE_FLOATING)
        onDispose { disposing = true; mode?.finish() }
    }
}
