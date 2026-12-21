package com.bibliatraduzida

import android.content.ContextWrapper
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.test.platform.app.InstrumentationRegistry
import com.bibliatraduzida.reader.SourcePdf
import com.bibliatraduzida.reader.cachedPdf
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.UUID
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private fun writeSourcePdfFixture(file: File) {
    val pdf = PdfDocument()
    try {
        for (i in 1..2) {
            val info = if (i == 1) PdfDocument.PageInfo.Builder(200, 300, i)
                else PdfDocument.PageInfo.Builder(300, 200, i)
            val page = pdf.startPage(info.create())
            val ink = Paint().apply { color = if (i == 1) Color.RED else Color.BLUE }
            page.canvas.drawRect(10f, 10f, 180f, 180f, ink)
            pdf.finishPage(page)
        }
        file.outputStream().use { pdf.writeTo(it) }
    } finally {
        pdf.close()
    }
}

// Exercitar o PdfRenderer do sistema sem rede e sem mexer no cache do leitor.
class SourcePdfTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val cache = File(app.cacheDir, "pdf-test-${UUID.randomUUID()}")
    private val context = object : ContextWrapper(app) {
        override fun getCacheDir() = cache
    }
    private val url = "https://bibliatraduzida.com/edicoes/figueiredo/genesis/1.pdf"

    @After
    fun removeTestCache() {
        cache.deleteRecursively()
    }

    private suspend fun expectFailure(action: suspend () -> Unit) {
        try {
            action()
            fail("Esperava falha ao abrir ou ler o PDF")
        } catch (_: IOException) {
            // O leitor poderá oferecer nova tentativa.
        }
    }

    @Test
    fun pageSizesColorsBoundsAndRepeatedOpen() = runBlocking {
        val file = cachedPdf(context, url)
        SourcePdf.openWithDownload(context, url) { address, partial ->
            assertEquals(url, address)
            writeSourcePdfFixture(partial)
            assertFalse(file.exists())
        }.use { source ->
            assertEquals(2, source.pageCount)
            assertTrue(file.isFile)
            val first = async { source.render(0, 400) }
            val second = async { source.render(1, 600) }
            val portrait = first.await()
            val landscape = second.await()
            assertEquals(400, portrait.width)
            assertEquals(600, portrait.height)
            assertEquals(600, landscape.width)
            assertEquals(400, landscape.height)
            assertEquals(Color.WHITE, portrait.getPixel(1, 1))
            assertEquals(Color.RED, portrait.getPixel(90, 90))
            assertEquals(Color.BLUE, landscape.getPixel(90, 90))
            expectFailure { source.render(2, 400) }
            expectFailure { source.render(0, 0) }
        }
        val reopened = SourcePdf.open(context, url)
        reopened.use {
            val page = it.render(0, Int.MAX_VALUE)
            assertTrue(page.width * page.height <= 4 * 1024 * 1024)
            assertTrue(page.height <= 4096)
            page.recycle()
        }
        reopened.close()
        expectFailure { reopened.render(0, 400) }
    }

    @Test
    fun malformedAndCancelledDownloadsNeverBecomeCachedDocuments() = runBlocking {
        val file = cachedPdf(context, url)
        val directory = requireNotNull(file.parentFile)
        directory.mkdirs()
        file.writeText("incompleto")
        for (content in listOf("<html></html>", "%PDF-1.7\n", "%PDF-1.7\ninválido\n%%EOF")) {
            expectFailure {
                SourcePdf.openWithDownload(context, url) { _, out -> out.writeText(content) }.close()
            }
            assertTrue(directory.listFiles().orEmpty().isEmpty())
        }
        val job = launch {
            SourcePdf.openWithDownload(context, url) { _, out ->
                writeSourcePdfFixture(out)
                cancel()
            }.close()
        }
        job.join()
        assertTrue(job.isCancelled)
        assertTrue(directory.listFiles().orEmpty().isEmpty())
        SourcePdf.openWithDownload(context, url) { _, out -> writeSourcePdfFixture(out) }.close()
        assertTrue(file.isFile)
    }

    @Test
    fun cacheLimitsExcludeOldFilesAndKeepTheCurrentDocument() = runBlocking {
        val current = cachedPdf(context, url)
        val directory = requireNotNull(current.parentFile)
        directory.mkdirs()
        repeat(36) { File(directory, "test-$it.pdf").writeText("antigo") }
        val huge = File(directory, "large.pdf")
        RandomAccessFile(huge, "rw").use { it.setLength(64L * 1024 * 1024) }
        SourcePdf.openWithDownload(context, url) { _, out -> writeSourcePdfFixture(out) }.close()
        assertEquals(32, directory.listFiles().orEmpty().size)
        assertFalse(huge.exists())
        assertTrue(current.isFile)
    }

    @Test
    fun onlyCanonicalPortugueseEditionPathsCanStartADownload() = runBlocking {
        val root = "https://bibliatraduzida.com/edicoes/"
        assertEquals("figueiredo_genesis_introducao.pdf",
            cachedPdf(context, root + "figueiredo/genesis/introducao.pdf").name)
        assertEquals("figueiredo-original_romanos_6-indice.pdf",
            cachedPdf(context, root + "figueiredo-original/romanos/6-indice.pdf").name)
        for (invalid in listOf(url.replace("https:", "http:"), url.replace("bibliatraduzida.com", "example.invalid"),
            url.replace("figueiredo", "vulgata"), url.replace("genesis", ".."), "$url#page=1", "$url?x=1")) {
            expectFailure {
                SourcePdf.openWithDownload(context, invalid) { _, _ -> fail("Transferência indevida") }.close()
            }
        }
        assertFalse(cache.exists())
    }
}
