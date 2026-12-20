package com.bibliatraduzida

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.bibliatraduzida.reader.Location
import com.bibliatraduzida.reader.RichText
import com.bibliatraduzida.reader.ShareArtwork
import com.bibliatraduzida.reader.SharePart
import com.bibliatraduzida.reader.SharedPassage
import com.bibliatraduzida.reader.imageIntent
import com.bibliatraduzida.reader.parseChapter
import com.bibliatraduzida.reader.parseNavigation
import com.bibliatraduzida.reader.pdfIntent
import com.bibliatraduzida.reader.toSharedPassage
import java.io.File
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

// FileProvider compara caminhos canônicos do Android, inclusive o separador "/".
// Conferir o provedor instalado e a leitura pelo ContentResolver do aparelho.
class ShareImagesTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val cache = File(app.cacheDir, "shared-passages")
    private val existing = cache.listFiles().orEmpty().toSet()

    private fun newDirectories() = cache.listFiles().orEmpty().filterNot { it in existing }

    @After
    fun discardTestImages() {
        newDirectories().forEach { it.deleteRecursively() }
    }

    private fun artwork(verses: Int): ShareArtwork {
        val parts = List(verses) { i ->
            SharePart((i + 1).toString(), RichText("Trecho de teste para a página. ".repeat(4)), RichText(""))
        }
        val passage = SharedPassage("Livro 1", "Edição", "https://bibliatraduzida.com/", parts, verses > 1)
        return ShareArtwork(app, passage, false)
    }

    private fun psalm(): SharedPassage {
        fun read(path: String) = app.assets.open(path).bufferedReader().use { it.readText() }
        val location = Location("figueiredo", "salmos", 118)
        val edition = parseNavigation(read("navegacao.json")).first { it.id == location.editionId }
        return requireNotNull(parseChapter(read(location.path)).toSharedPassage(edition, location))
    }

    private fun assertReadablePng(uri: Uri) {
        val dimensions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        app.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, dimensions) }
        assertEquals("image/png", dimensions.outMimeType)
        assertEquals(1080, dimensions.outWidth)
        assertTrue(dimensions.outHeight in 1350..4096)
    }

    @Test
    fun singleImageIsAReadablePngAndOtherCacheFilesStayPrivate() = runBlocking<Unit> {
        val stale = File(cache, "teste-${System.nanoTime()}")
        assertTrue(stale.mkdirs())
        File(stale, "anterior.png").writeText("teste")
        assertTrue(stale.setLastModified(System.currentTimeMillis() - 48 * 60 * 60 * 1000L))
        val intent = app.imageIntent(artwork(1), "Livro 1,1") {}
        assertFalse(stale.exists())
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("image/png", intent.type)
        assertEquals("Livro 1,1", intent.getStringExtra(Intent.EXTRA_TITLE))
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, intent.flags)
        val uri = requireNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
        assertEquals("content", uri.scheme)
        assertEquals(uri, intent.clipData!!.getItemAt(0).uri)
        assertReadablePng(uri)
        assertThrows(IllegalArgumentException::class.java) {
            FileProvider.getUriForFile(app, uri.authority!!, File(app.cacheDir, "outro.png"))
        }
    }

    @Test
    fun longChapterSendsAtMostFiveImagesAndOnePageRetainsItsNumber() = runBlocking {
        val art = ShareArtwork(app, psalm(), dark = false)
        assertEquals(5, art.pageCount)
        val progress = mutableListOf<Int>()
        val all = app.imageIntent(art, "Salmos 118") { progress += it }
        assertEquals((1..art.pageCount).toList(), progress)
        assertEquals(Intent.ACTION_SEND_MULTIPLE, all.action)
        val pages = IntentCompat.getParcelableArrayListExtra(all, Intent.EXTRA_STREAM, Uri::class.java)!!
        assertEquals(art.pageCount, pages.size)
        assertEquals(pages, (0 until all.clipData!!.itemCount).map { all.clipData!!.getItemAt(it).uri })
        assertEquals(pages.size, pages.distinct().size)
        pages.forEach(::assertReadablePng)
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, all.flags)
        progress.clear()
        val one = app.imageIntent(art, "Salmos 118", page = 1) { progress += it }
        assertEquals(listOf(1), progress)
        assertEquals(Intent.ACTION_SEND, one.action)
        assertEquals("biblia-traduzida-002.png", one.clipData!!.getItemAt(0).uri!!.lastPathSegment)
        assertEquals(2, newDirectories().size)
    }

    @Test
    fun wholeChapterIsOneReadablePdfWithAllA4Pages() = runBlocking {
        val art = ShareArtwork(app, psalm(), dark = false, pdf = true)
        assertTrue(art.pageCount > 1)
        val progress = mutableListOf<Int>()
        val intent = app.pdfIntent(art, "Salmos 118 / 1950") { progress += it }
        assertEquals((1..art.pageCount).toList(), progress)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("application/pdf", intent.type)
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, intent.flags)
        val uri = requireNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
        assertEquals("content", uri.scheme)
        assertEquals("Salmos-118-1950.pdf", uri.lastPathSegment)
        assertEquals("application/pdf", app.contentResolver.getType(uri))
        assertEquals(1, intent.clipData!!.itemCount)
        assertEquals(uri, intent.clipData!!.getItemAt(0).uri)
        val descriptor = requireNotNull(app.contentResolver.openFileDescriptor(uri, "r"))
        PdfRenderer(descriptor).use { pdf ->
            assertEquals(art.pageCount, pdf.pageCount)
            repeat(pdf.pageCount) { index ->
                pdf.openPage(index).use {
                    assertEquals(595, it.width)
                    assertEquals(842, it.height)
                }
            }
        }
    }

    @Test
    fun cancelledPdfLeavesNoPartialDocument() = runBlocking {
        val art = ShareArtwork(app, psalm(), dark = false, pdf = true)
        val progress = mutableListOf<Int>()
        val job = launch {
            app.pdfIntent(art, "Salmos 118") {
                progress += it
                cancel()
            }
        }
        job.join()
        assertTrue(job.isCancelled)
        assertEquals(listOf(1), progress)
        assertTrue(newDirectories().isEmpty())
    }

    @Test
    fun cancellationDropsPartialOutput() = runBlocking {
        val progress = mutableListOf<Int>()
        val job = launch {
            app.imageIntent(artwork(24), "Livro 1") {
                progress += it
                cancel()
            }
        }
        job.join()
        assertTrue(job.isCancelled)
        assertEquals(listOf(1), progress)
        assertTrue(newDirectories().isEmpty())
    }
}
