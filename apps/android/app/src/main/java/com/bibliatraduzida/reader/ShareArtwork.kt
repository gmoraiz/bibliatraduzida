package com.bibliatraduzida.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.MetricAffectingSpan
import android.text.style.RelativeSizeSpan
import android.text.style.SuperscriptSpan
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import com.bibliatraduzida.R
import com.bibliatraduzida.ui.darkColors
import com.bibliatraduzida.ui.lightColors
import kotlin.math.ceil

/**
 * A prévia e o PNG usam a mesma composição em pixels, independente da densidade
 * da tela. Só os layouts ficam em memória. Quem pede uma imagem é dono do bitmap.
 */
internal class ShareArtwork(context: Context, passage: SharedPassage, dark: Boolean, val pdf: Boolean = false) {
    private companion object {
        const val WIDTH = 1080
        const val SHORT = 1350
        const val LONG = 3960
        const val MAX_IMAGES = 5
        const val A4 = 1528
        const val MARGIN = 80
        const val COLUMN = WIDTH - 2 * MARGIN
        const val GAP = 16
        const val BODY = 38
    }

    private val colors = if (dark && !pdf) darkColors else lightColors
    private val accent = colors.primary.toArgb()
    private val muted = colors.secondary.toArgb()
    private val regular = requireNotNull(ResourcesCompat.getFont(context, R.font.literata_regular))
    private val semibold = requireNotNull(ResourcesCompat.getFont(context, R.font.literata_semibold))
    private val italic = requireNotNull(ResourcesCompat.getFont(context, R.font.literata_italic))
    private val title = layout(passage.reference, paint(semibold, if (pdf) 36f else 44f, accent), COLUMN, true)
    private val edition = layout(passage.edition, paint(italic, if (pdf) 26f else 34f, muted), COLUMN, true)
    private val reserved = 248 + title.height + edition.height
    private val single = passage.parts.size == 1 && !passage.wholeChapter
    private val numbers = paint(semibold, if (pdf) 21f else 30f, accent).apply {
        textAlign = Paint.Align.RIGHT
        fontFeatureSettings = "lnum, tnum"
    }
    private val gutter = if (single) 0 else
        ceil(passage.parts.maxOf { numbers.measureText(it.number) }).toInt() + 20

    private class Face(private val font: Typeface) : MetricAffectingSpan() {
        override fun updateMeasureState(text: TextPaint) { text.typeface = font }
        override fun updateDrawState(text: TextPaint) { text.typeface = font }
    }

    private fun SpannableStringBuilder.appendRich(value: RichText) {
        val offset = length
        append(value.text)
        // Como no leitor, a chamada não deve cair sozinha na próxima linha.
        for (call in value.calls) {
            if (!call.correction && call.start > 0 && value.text[call.start - 1] == ' ') {
                replace(offset + call.start - 1, offset + call.start, "\u00a0")
            }
        }
        fun span(style: Any, range: IntRange) {
            setSpan(style, offset + range.first, offset + range.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        for (range in value.italics) span(Face(italic), range)
        for (range in value.bold) span(Face(semibold), range)
        for (range in value.superscript) {
            span(RelativeSizeSpan(.70f), range)
            span(SuperscriptSpan(), range)
        }
        for (call in value.calls) {
            val color = if (call.correction) colors.error.toArgb() else accent
            val range = call.start until call.end
            span(ForegroundColorSpan(color), range)
            if (!call.correction && value.superscript.none { it.first < call.end && it.last >= call.start }) {
                span(RelativeSizeSpan(.64f), range)
                span(SuperscriptSpan(), range)
            }
        }
    }

    private fun paint(face: Typeface, size: Float, ink: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = face
        color = ink
        textSize = size
    }

    private fun layout(text: CharSequence, paint: TextPaint, width: Int, center: Boolean): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setIncludePad(false)
            .setAlignment(if (center) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL)
            .apply {
                if (center && android.os.Build.VERSION.SDK_INT >= 29) {
                    setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED)
                }
            }
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
            .build()

    // Os limites são linhas do mesmo StaticLayout. Assim uma página nunca
    // remede a continuação alterando a quebra ou perdendo um estilo no corte.
    private class Lines(
        val text: StaticLayout,
        val original: String,
        val start: Int,
        val end: Int,
        val number: String,
        val numberLine: Int,
    ) {
        val top = text.getLineTop(start)
        val height = text.getLineTop(end) - top
        val numbered = number.isNotEmpty() && numberLine in start until end
    }

    private class Page {
        val blocks = mutableListOf<Lines>()
        var height = 0
        fun add(lines: Lines) {
            if (blocks.isNotEmpty()) height += GAP
            blocks += lines
            height += lines.height
        }
    }

    // Aumentar a altura da imagem antes de dividir o trecho. O PDF mantém
    // o papel A4 e leva o capítulo até o fim, independentemente da extensão.
    private val pages: List<Page> = run {
        val sizes = when {
            pdf -> listOf(26)
            passage.parts.sumOf { it.text.text.length } > 650 -> listOf(BODY)
            single -> listOf(84, 74, 64, 56, 48, 44, BODY)
            else -> listOf(56, 50, 44, BODY)
        }
        sizes.firstNotNullOf { size -> paginate(passage.parts, size) }
    }
    val pageCount = if (pdf) pages.size else minOf(pages.size, MAX_IMAGES)
    val continuation: String? = pages.getOrNull(pageCount)?.blocks?.first()?.let { next ->
        when {
            next.number.isBlank() -> context.getString(R.string.share_continue)
            next.start > 0 -> context.getString(R.string.share_continue_same, next.number)
            else -> context.getString(R.string.share_continue_at, next.number)
        }
    }

    private fun paginate(parts: List<SharePart>, size: Int): List<Page>? {
        val body = paint(regular, size.toFloat(), colors.onBackground.toArgb())
        val capacity = (if (pdf) A4 else if (size > BODY) SHORT else LONG) - reserved
        val pages = mutableListOf(Page())
        for (part in parts) {
            val styled = SpannableStringBuilder()
            if (part.heading.text.isNotBlank()) {
                styled.appendRich(part.heading)
                styled.setSpan(RelativeSizeSpan(.86f), 0, styled.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                styled.append('\n')
            }
            val numberAt = styled.length
            styled.appendRich(part.text)
            val original = if (numberAt == 0) part.text.text else part.heading.text + "\n" + part.text.text
            val text = layout(styled, body, COLUMN - gutter, single && size > BODY)
            val number = if (single) "" else part.number
            val numberLine = text.getLineForOffset(numberAt)
            val gap = if (pages.last().height == 0) 0 else GAP
            if (pages.last().height + gap + text.height > capacity) {
                if (size > BODY) return null
                if (pages.last().height > 0) pages += Page()
            }
            // Preservar o versículo inteiro se ele cabe numa folha nova. Quando
            // excede a folha, deixar pelo menos duas linhas para a continuação.
            var start = 0
            while (start < text.lineCount) {
                var end = start + 1
                while (end < text.lineCount && text.getLineTop(end + 1) - text.getLineTop(start) <= capacity) end++
                if (text.lineCount - end == 1 && end - start > 2) end--
                pages.last().add(Lines(text, original, start, end, number, numberLine))
                // Só o primeiro bloco excedente é necessário para indicar a continuação.
                if (!pdf && pages.size > MAX_IMAGES) return pages
                start = end
                if (start < text.lineCount) pages += Page()
            }
        }
        return pages
    }

    fun pageText(page: Int): String = pages[page].blocks.joinToString("\n") { block ->
        val text = block.text
        val start = text.getLineStart(block.start)
        val end = text.getLineEnd(block.end - 1)
        val value = block.original.substring(start, end)
        if (!block.numbered) value else {
            val at = text.getLineStart(block.numberLine) - start
            value.take(at) + block.number + " " + value.drop(at)
        }
    }

    @Synchronized
    fun render(page: Int, width: Int = WIDTH): Bitmap {
        require(page in 0 until pageCount)
        val extra = if (page == pageCount - 1 && continuation != null) 112 else 0
        val height = if (pdf) A4 else maxOf(SHORT, reserved + pages[page].height + extra)
        val bitmap = createBitmap(width, (height * width + WIDTH - 1) / WIDTH)
        val canvas = Canvas(bitmap)
        canvas.scale(width.toFloat() / WIDTH, width.toFloat() / WIDTH)
        draw(page, canvas, height)
        return bitmap
    }

    @Synchronized
    fun drawPdfPage(page: Int, canvas: Canvas) {
        require(pdf && page in 0 until pageCount)
        canvas.withSave {
            scale(595f / WIDTH, 842f / A4)
            draw(page, this, A4)
        }
    }

    private fun draw(page: Int, canvas: Canvas, height: Int) {
        val sheet = pages[page]
        canvas.drawColor((if (pdf) colors.surface else colors.background).toArgb())
        val shortQuote = !pdf && pageCount == 1 && height == SHORT
        var y = if (shortQuote) {
            // No excerto a assinatura vem após a citação. Em uma série, a
            // referência permanece no mesmo lugar no alto de todas as folhas.
            val top = 60 + (height - reserved - sheet.height) / 2
            caption(canvas, top + sheet.height + 66)
            ornament(canvas, top + sheet.height + 38)
            top
        } else {
            val bottom = caption(canvas, 40)
            ornament(canvas, bottom + 28)
            bottom + 56
        }
        val x = MARGIN + gutter
        for (block in sheet.blocks) {
            if (block.numbered) {
                val baseline = y + block.text.getLineBaseline(block.numberLine) - block.top
                canvas.drawText(block.number, x - 20f, baseline.toFloat(), numbers)
            }
            canvas.withSave {
                clipRect(0, y, WIDTH, y + block.height)
                translate(x.toFloat(), (y - block.top).toFloat())
                block.text.draw(this)
            }
            y += block.height + GAP
        }
        if (page == pageCount - 1 && continuation != null) {
            val notice = paint(semibold, 35f, accent).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText(continuation, WIDTH / 2f, height - 182f, notice)
        }
        val footer = paint(regular, if (pdf) 22f else 30f, muted).apply { letterSpacing = .045f }
        if (pageCount == 1) {
            footer.textAlign = Paint.Align.CENTER
        } else {
            footer.strokeWidth = 2f
            footer.color = colors.outline.toArgb()
            canvas.drawLine(MARGIN.toFloat(), height - 124f, (WIDTH - MARGIN).toFloat(), height - 124f, footer)
            footer.color = muted
            canvas.drawText("${page + 1} / $pageCount", (WIDTH - MARGIN).toFloat(), height - 68f, numbers)
        }
        val left = if (pageCount == 1) WIDTH / 2 else MARGIN
        canvas.drawText("bibliatraduzida.com", left.toFloat(), height - 68f, footer)
    }

    private fun caption(canvas: Canvas, y: Int): Int {
        canvas.withSave {
            translate(MARGIN.toFloat(), y.toFloat())
            title.draw(this)
            translate(0f, title.height.toFloat())
            edition.draw(this)
        }
        return y + title.height + edition.height
    }

    private fun ornament(canvas: Canvas, y: Int) {
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; strokeWidth = 3f }
        canvas.withSave {
            translate(WIDTH / 2f, y.toFloat())
            drawLine(-96f, 0f, -26f, 0f, ink)
            drawLine(26f, 0f, 96f, 0f, ink)
            rotate(45f)
            drawRect(-7f, -7f, 7f, 7f, ink)
        }
    }
}
