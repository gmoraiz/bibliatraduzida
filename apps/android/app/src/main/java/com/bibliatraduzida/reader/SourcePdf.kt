package com.bibliatraduzida.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import javax.net.ssl.HttpsURLConnection
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val MAX_DOCUMENT = 32 * 1024 * 1024
private const val MAX_CACHE = 64 * 1024 * 1024L
private const val MAX_FILES = 32
private const val MAX_PIXELS = 4 * 1024 * 1024
private const val MAX_EDGE = 4096
private val pdfAddress = Regex(
    """https://bibliatraduzida\.com/edicoes/(figueiredo(?:-original)?)/([a-z0-9-]+)/([a-z0-9-]+\.pdf)""",
)
private val cacheLock = Mutex()

// O fragmento #page pertence à navegação, nunca ao endereço de download.
internal fun cachedPdf(context: Context, url: String): File {
    val match = pdfAddress.matchEntire(url) ?: throw IOException("Endereço de PDF inválido")
    return File(File(context.cacheDir, "source-pdf"), match.groupValues.drop(1).joinToString("_"))
}

private suspend fun downloadPdf(url: String, file: File): Unit = coroutineScope {
    val connection = URL(url).openConnection() as HttpsURLConnection
    connection.instanceFollowRedirects = false
    connection.useCaches = false
    connection.connectTimeout = 8_000
    connection.readTimeout = 12_000
    connection.setRequestProperty("Accept-Encoding", "identity")
    // Também interromper uma leitura de rede bloqueada quando a folha for fechada.
    val disconnect = launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            awaitCancellation()
        } finally {
            connection.disconnect()
        }
    }
    try {
        ensureActive()
        if (connection.responseCode != 200) throw IOException("PDF indisponível (HTTP ${connection.responseCode})")
        val length = connection.contentLength
        if (length > MAX_DOCUMENT) throw IOException("PDF acima do limite")
        connection.inputStream.use { input ->
            file.outputStream().use { output ->
                val buffer = ByteArray(32 * 1024)
                var total = 0
                while (true) {
                    ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_DOCUMENT) throw IOException("PDF acima do limite")
                    output.write(buffer, 0, count)
                }
                if (length >= 0 && length != total) throw IOException("PDF incompleto")
            }
        }
    } finally {
        disconnect.cancel()
    }
}

private fun trimCache(current: File) {
    current.setLastModified(System.currentTimeMillis())
    val older = current.parentFile?.listFiles().orEmpty()
        .filter { it != current && it.extension == "pdf" }.sortedByDescending { it.lastModified() }
    var bytes = current.length()
    var files = 1
    for (file in older) {
        val size = file.length()
        if (files == MAX_FILES || bytes + size > MAX_CACHE) {
            file.delete()
        } else {
            files++
            bytes += size
        }
    }
}

private inline fun <T> pdfOperation(action: () -> T): T = try {
    action()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: RuntimeException) {
    // O renderer também usa exceções não verificadas para PDFs protegidos ou malformados.
    throw IOException("Não foi possível ler o PDF", failure)
}

/** O descritor permanece válido se outro documento expulsar o arquivo do cache. */
internal class SourcePdf private constructor(private val renderer: PdfRenderer) : Closeable {
    val pageCount = renderer.pageCount
    private val closed = AtomicBoolean()

    companion object {
        suspend fun open(context: Context, url: String): SourcePdf = openWithDownload(context, url, ::downloadPdf)

        internal suspend fun openWithDownload(
            context: Context, url: String, download: suspend (String, File) -> Unit,
        ): SourcePdf {
            // Se a tela desaparecer na volta de withContext, o chamador não
            // receberá o documento. Nesse caso ainda precisamos fechá-lo.
            var opened: SourcePdf? = null
            try {
                return withContext(Dispatchers.IO) {
                    val file = cachedPdf(context, url)
                    cacheLock.withLock {
                        val directory = requireNotNull(file.parentFile)
                        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cache indisponível")
                        // Há apenas uma transferência por vez. Descartar também
                        // o resíduo de uma interrupção do processo anterior.
                        val partial = File(directory, "download.part")
                        partial.delete()
                        if (file.isFile) {
                            try {
                                opened = read(file)
                            } catch (_: IOException) {
                                file.delete()
                            }
                        }
                        if (opened == null) {
                            try {
                                download(url, partial)
                                ensureActive()
                                opened = read(partial)
                                ensureActive()
                                if (!partial.renameTo(file)) throw IOException("Falha ao guardar o PDF")
                            } finally {
                                partial.delete()
                            }
                        }
                        trimCache(file)
                        checkNotNull(opened)
                    }
                }
            } catch (failure: Throwable) {
                opened?.close()
                throw failure
            }
        }

        private fun read(file: File): SourcePdf = pdfOperation {
            // Rejeitar respostas HTML e cópias truncadas mesmo se o renderer
            // conseguir reconstruir parte delas. Só publicar após abrir o PDF.
            val length = file.length()
            if (length !in 10L..MAX_DOCUMENT.toLong()) throw IOException("Tamanho do PDF inválido")
            RandomAccessFile(file, "r").use { input ->
                val header = ByteArray(5)
                input.readFully(header)
                val tail = ByteArray(minOf(length, 1024L).toInt())
                input.seek(length - tail.size)
                input.readFully(tail)
                if (String(header, Charsets.US_ASCII) != "%PDF-" ||
                    !String(tail, Charsets.US_ASCII).trimEnd().endsWith("%%EOF")) throw IOException("PDF incompleto")
            }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = try {
                PdfRenderer(descriptor)
            } catch (failure: Throwable) {
                descriptor.close()
                throw failure
            }
            try {
                if (renderer.pageCount < 1) throw IOException("PDF sem páginas")
                SourcePdf(renderer)
            } catch (failure: Throwable) {
                renderer.close()
                throw failure
            }
        }
    }

    // Uma única página nativa por vez, inclusive durante trocas rápidas de escala.
    suspend fun render(index: Int, widthPx: Int): Bitmap {
        if (index !in 0 until pageCount || widthPx < 1) throw IOException("Página ou largura inválida")
        var image: Bitmap? = null
        try {
            return withContext(Dispatchers.IO) {
                synchronized(renderer) {
                    ensureActive()
                    if (closed.get()) throw IOException("PDF fechado")
                    pdfOperation {
                        renderer.openPage(index).use { page ->
                            if (page.width <= 0 || page.height <= 0) throw IOException("Página inválida")
                            val ratio = page.height.toDouble() / page.width
                            val width = minOf(widthPx.toDouble(), MAX_EDGE.toDouble(), MAX_EDGE / ratio,
                                sqrt(MAX_PIXELS / ratio)).toInt().coerceAtLeast(1)
                            val height = (width * ratio).toInt().coerceIn(1, MAX_EDGE)
                            val bitmap = createBitmap(width, height)
                            image = bitmap
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            ensureActive()
                            bitmap
                        }
                    }
                }
            }
        } catch (failure: Throwable) {
            image?.recycle()
            throw failure
        }
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            Dispatchers.IO.asExecutor().execute {
                synchronized(renderer) { renderer.close() }
            }
        }
    }
}
