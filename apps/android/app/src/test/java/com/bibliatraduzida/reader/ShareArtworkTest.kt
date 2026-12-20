package com.bibliatraduzida.reader

import android.graphics.Bitmap
import androidx.compose.ui.graphics.toArgb
import com.bibliatraduzida.ui.darkColors
import com.bibliatraduzida.ui.lightColors
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareArtworkTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val assets = File(requireNotNull(System.getProperty("reader.assets")))

    private fun passage(book: String, number: Int, range: IntRange? = null): SharedPassage {
        val edition = parseNavigation(File(assets, "navegacao.json").readText()).first { it.id == "figueiredo" }
        val location = Location(edition.id, book, number)
        val chapter = parseChapter(File(assets, location.path).readText())
        return requireNotNull(chapter.toSharedPassage(edition, location, range?.let {
            chapter.fullVerseRange(it.first - 1, it.last - 1)
        }))
    }

    private fun capture(artwork: ShareArtwork, page: Int, name: String, dark: Boolean) {
        val bitmap = artwork.render(page)
        try {
            assertEquals(1080, bitmap.width)
            assertTrue(bitmap.height in 1350..4096)
            val palette = if (dark) darkColors else lightColors
            assertEquals((if (artwork.pdf) palette.surface else palette.background).toArgb(), bitmap.getPixel(0, 0))
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            assertTrue(palette.onBackground.toArgb() in pixels)
            assertTrue(palette.primary.toArgb() in pixels)
            val folder = File(requireNotNull(System.getProperty("reader.screenshots"))).apply { mkdirs() }
            File(folder, "share-$name.png").outputStream().use {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun oneVerseAndASelectionFitOnSingleSheetsInBothThemes() {
        for (dark in listOf(false, true)) {
            val theme = if (dark) "dark" else "light"
            val verse = passage("genesis", 1, 1..1)
            val single = ShareArtwork(context, verse, dark)
            assertEquals(1, single.pageCount)
            assertEquals(verse.text, single.pageText(0))
            capture(single, 0, "genesis-1-$theme", dark)

            val several = passage("genesis", 1, 4..6)
            val group = ShareArtwork(context, several, dark)
            assertEquals(1, group.pageCount)
            assertEquals(several.parts.joinToString("\n") { it.number + " " + it.text.text }, group.pageText(0))
            capture(group, 0, "genesis-4-6-$theme", dark)
        }
    }

    @Test
    fun longPsalmShowsWhereTheFiveImagesStopAndKeepsTheWholeChapterInPdf() {
        val chapter = passage("salmos", 118)
        val artwork = ShareArtwork(context, chapter, dark = false)
        assertEquals(5, artwork.pageCount)
        val pages = List(artwork.pageCount) { artwork.pageText(it) }
        assertTrue(pages.all { it.isNotBlank() })
        val shown = pages.joinToString("\n")
        assertTrue(chapter.text.startsWith(shown))
        val next = chapter.parts.first { part -> part.text.text !in shown }
        assertEquals("Continua no versículo " + next.number, artwork.continuation)
        capture(artwork, 0, "salmos-118-first", false)
        capture(artwork, pages.lastIndex, "salmos-118-last", false)
        val pdf = ShareArtwork(context, chapter, dark = true, pdf = true)
        assertTrue(pdf.pageCount > 5)
        assertEquals(null, pdf.continuation)
        assertEquals(chapter.text, (0 until pdf.pageCount).joinToString("\n") { pdf.pageText(it) })
        capture(pdf, 0, "salmos-118-pdf", false)
    }

    @Test
    fun aTallerImageIsPreferredToSplittingAnInterval() {
        val selection = passage("genesis", 2, 4..11)
        val art = ShareArtwork(context, selection, dark = false)
        assertEquals(1, art.pageCount)
        assertEquals(null, art.continuation)
        assertEquals(selection.parts.joinToString("\n") { it.number + " " + it.text.text }, art.pageText(0))
        capture(art, 0, "genesis-2-long", false)
    }

    @Test
    fun aSingleVerseLongerThanAPageContinuesWithoutDroppingOrRepeatingText() {
        val original = passage("genesis", 1, 2..2)
        val long = List(48) { original.text }.joinToString(" ")
        val part = original.parts.single().copy(text = RichText(long, italics = listOf(long.indices)))
        val artwork = ShareArtwork(context, original.copy(parts = listOf(part)), dark = true)
        assertTrue(artwork.pageCount in 2..5)
        assertEquals(long, (0 until artwork.pageCount).joinToString("") { artwork.pageText(it) })
        capture(artwork, 1, "continuation", true)
    }
}
