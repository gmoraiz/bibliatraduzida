package com.bibliatraduzida.reader

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/** Só as linhas dos itens compostos. O resultado do layout nunca vai para as preferências. */
internal class ReadingLines {
    var headingHeight = 0
    var text: TextLayoutResult? = null

    fun anchor(y: Int, hash: Int, previous: LineAnchor?): LineAnchor? {
        val result = text ?: return null
        if (y < headingHeight) return null
        val height = (y - headingHeight).toFloat()
        val line = result.getLineForVerticalPosition(height)
        val top = result.getLineTop(line)
        val fraction = (height - top) / (result.getLineBottom(line) - top).coerceAtLeast(1f)
        // Conservar a palavra também no caminho de volta. Tomar sempre a primeira
        // letra da nova linha faria a leitura recuar a cada mudança de largura.
        val retained = previous?.takeIf {
            it.textHash == hash && it.character <= result.layoutInput.text.length &&
                result.getLineForOffset(it.character) == line
        }
        // Se o usuário não rolou, evitar arredondar novamente a fração ao voltar à fonte anterior.
        if (retained != null && offset(retained) == y) return retained
        val character = retained?.character ?: result.getLineStart(line)
        return LineAnchor(character, hash, fraction.coerceIn(0f, 1f))
    }

    fun offset(anchor: LineAnchor): Int {
        val result = text ?: return 0
        val line = result.getLineForOffset(anchor.character.coerceAtMost(result.layoutInput.text.length))
        val top = result.getLineTop(line)
        return headingHeight + (top + (result.getLineBottom(line) - top) * anchor.fraction).roundToInt()
    }
}

internal class ReadingScroll(
    private val chapter: Chapter,
    private val width: ReadingWidth,
    private val saved: ReadingPosition?,
    anchor: VerseAnchor?,
    anchorOffset: Int,
    private val comparison: Comparison?,
) {
    private val compared = comparison?.editions?.drop(1)?.map { it.id }.orEmpty()
    private val rows = comparison?.rows
    private val last = if (comparison == null) chapter.verses.size + chapter.bios.size + 1
        else comparison.rows.size + comparison.bioCount + 1

    // Em paralelo o índice pertence à união. Uma lacuna na principal não
    // remove a linha que outra edição traz para a mesma passagem.
    fun verseAt(item: Int): VerseAnchor? = if (rows != null) rows.getOrNull(item - 1)?.anchor
        else chapter.verses.getOrNull(item - 1)?.let { VerseAnchor(it.number, it.occurrence) }

    private fun indexOf(verse: VerseAnchor): Int {
        if (rows == null) return verse.listIndex(chapter)
        val index = rows.indexOfFirst { it.anchor.number > verse.number ||
            (it.anchor.number == verse.number && it.anchor.occurrence >= verse.occurrence) }
        return if (index < 0) rows.size else index + 1
    }

    val resized = saved?.width != null && saved.width != width
    private val matches = saved != null && saved.compared == compared &&
        (if (rows == null) saved.sameVerse(chapter) else saved.verse == null || saved.verse == verseAt(saved.item))
    private val end = matches && saved?.atEnd == true
    private val line = saved?.line?.takeIf { rows == null && matches && resized && !end }
    private val index = if (end) last else if (saved != null)
        saved.verse?.let(::indexOf) ?: saved.item.coerceIn(0, last)
        else anchor?.let(::indexOf) ?: 0
    // Em outra largura, medir o versículo a partir do início antes de ir à linha.
    val list = LazyListState(index, when {
        matches && !end && !resized && saved != null -> saved.offset
        resized && rows != null && !end && index > 0 -> anchorOffset
        saved == null && anchor != null -> anchorOffset
        else -> 0
    })
    val barOffset = saved?.barOffset ?: 0f
    private val layouts = mutableMapOf<Int, ReadingLines>()
    private var ready = line == null

    @Composable
    fun lines(item: Int): ReadingLines {
        val lines = remember(this, item) { ReadingLines() }
        DisposableEffect(this, item) {
            layouts[item] = lines
            onDispose { layouts.remove(item) }
        }
        return lines
    }

    @Composable
    fun Track(location: Location, bar: () -> Float, moving: () -> Boolean, save: (ReadingPosition) -> Unit) {
        fun position(): ReadingPosition? {
            if (!ready || list.layoutInfo.totalItemsCount == 0) return null
            val item = list.firstVisibleItemIndex
            val offset = list.firstVisibleItemScrollOffset
            val text = if (rows != null) null else chapter.readingText(item)?.let {
                layouts[item]?.anchor(
                    offset - list.layoutInfo.beforeContentPadding, it.text.hashCode(),
                    saved?.line?.takeIf { item == index && matches },
                )
            }
            if (matches && saved?.line != null && item == index && offset == saved.offset && text == null) return null
            return ReadingPosition(
                location, item, offset, bar(), verseAt(item),
                width, text, list.canScrollBackward && !list.canScrollForward, compared,
            )
        }
        LaunchedEffect(this) {
            if (line != null) {
                snapshotFlow { list.layoutInfo.totalItemsCount }.first { it > 0 }
                if (layouts[index]?.text == null) withFrameNanos { }
                layouts[index]?.let {
                    list.scrollToItem(index, list.layoutInfo.beforeContentPadding + it.offset(line))
                }
                ready = true
            }
            snapshotFlow { if (list.isScrollInProgress || moving()) null else position() }.filterNotNull().collect(save)
        }
        LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { position()?.let(save) }
    }
}

@Composable
internal fun rememberReadingScroll(
    chapter: Chapter, saved: () -> ReadingPosition?, anchor: VerseAnchor?, widthPx: Int, heightPx: Int,
    comparison: Comparison?,
): ReadingScroll {
    val density = LocalDensity.current
    // Em janela dividida, o tamanho da janela pode mudar um quadro antes das restrições
    // de medida. Usar a largura entregue à própria página, já sem as barras do sistema.
    val width = ReadingWidth(widthPx, density.density, density.fontScale)
    // O ViewModel fornece a última posição inclusive depois de visitar um índice.
    // Não restaurar uma segunda cópia de pixels pelo Saver padrão da lista.
    return remember(width, heightPx, comparison) {
        // A lista tem 20 dp de margem e 8 dp entre itens. Ao abrir um link,
        // deixar os 8 dp visíveis sem trazer a última linha cortada do verso anterior.
        ReadingScroll(chapter, width, saved(), anchor, with(density) { 12.dp.roundToPx() }, comparison)
    }
}
