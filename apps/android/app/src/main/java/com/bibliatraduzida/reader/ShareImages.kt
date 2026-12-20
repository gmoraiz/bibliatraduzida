package com.bibliatraduzida.reader

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class PassageImageProvider : FileProvider()

private const val DAY_MS = 24 * 60 * 60 * 1000L

internal suspend fun Context.imageIntent(
    artwork: ShareArtwork,
    title: String,
    page: Int? = null,
    progress: (Int) -> Unit,
): Intent {
    val start = page ?: 0
    require(!artwork.pdf && start in 0 until artwork.pageCount)
    val count = if (page == null) artwork.pageCount else 1
    require(count <= 5)
    return fileIntent(title, "image/png", progress) { directory, ready ->
        List(count) { offset ->
            coroutineContext.ensureActive()
            val index = start + offset
            val file = File(directory, "biblia-traduzida-${(index + 1).toString().padStart(3, '0')}.png")
            val bitmap = artwork.render(index)
            try {
                coroutineContext.ensureActive()
                file.outputStream().buffered().use { output ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                        throw IOException("Falha ao gravar a imagem")
                    }
                }
            } finally {
                bitmap.recycle()
            }
            ready(offset + 1)
            file
        }
    }
}

internal suspend fun Context.pdfIntent(
    artwork: ShareArtwork,
    title: String,
    progress: (Int) -> Unit,
): Intent {
    require(artwork.pdf && artwork.pageCount > 0)
    return fileIntent(title, "application/pdf", progress) { directory, ready ->
        val name = title.replace(Regex("[^\\p{L}\\p{N}]+"), "-").take(70).trim('-').ifEmpty { "biblia-traduzida" }
        val file = File(directory, "$name.pdf")
        val document = PdfDocument()
        try {
            repeat(artwork.pageCount) { index ->
                coroutineContext.ensureActive()
                val info = PdfDocument.PageInfo.Builder(595, 842, index + 1).create()
                val page = document.startPage(info)
                try {
                    artwork.drawPdfPage(index, page.canvas)
                } finally {
                    document.finishPage(page)
                }
                ready(index + 1)
            }
            coroutineContext.ensureActive()
            file.outputStream().buffered().use { document.writeTo(it) }
        } finally {
            document.close()
        }
        listOf(file)
    }
}

/** A geração e a escrita ocorrem em IO. O progresso volta à corrotina da interface. */
private suspend fun Context.fileIntent(
    title: String,
    mime: String,
    progress: (Int) -> Unit,
    generate: suspend (File, suspend (Int) -> Unit) -> List<File>,
): Intent {
    val caller = coroutineContext.minusKey(Job)
    val directory = withContext(Dispatchers.IO) {
        // Cada envio preserva os arquivos do seletor anterior.
        val root = File(cacheDir, "shared-passages")
        val cutoff = System.currentTimeMillis() - DAY_MS
        root.listFiles()?.forEach { if (it.lastModified() < cutoff) it.deleteRecursively() }
        File(root, UUID.randomUUID().toString())
    }
    try {
        val pages = withContext(Dispatchers.IO) {
            if (!directory.mkdirs()) throw IOException("Falha ao criar a pasta de compartilhamento")
            val files = generate(directory) { n -> withContext(caller) { progress(n) } }
            files.mapTo(ArrayList<Uri>()) { file ->
                FileProvider.getUriForFile(this@fileIntent, "$packageName.passages", file)
            }
        }
        return Intent().apply {
            type = mime
            putExtra(Intent.EXTRA_TITLE, title)
            if (pages.size == 1) {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_STREAM, pages.single())
            } else {
                action = Intent.ACTION_SEND_MULTIPLE
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, pages)
            }
            clipData = ClipData(title, arrayOf(mime), ClipData.Item(pages.first())).apply {
                for (i in 1 until pages.size) addItem(ClipData.Item(pages[i]))
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } catch (error: Throwable) {
        // Cancelar durante a gravação também descarta as páginas já concluídas.
        withContext(NonCancellable + Dispatchers.IO) { directory.deleteRecursively() }
        throw error
    }
}
