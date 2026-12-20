package com.bibliatraduzida.reader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

private val photoAddress = Regex("""https://bibliatraduzida\.com/edicoes/[a-z0-9-]+/[a-z0-9-]+/[A-Za-z0-9_-]+\.png""")
private const val MAX_BYTES = 2 * 1024 * 1024

/** Executar em IO. A consulta de um recorte nunca baixa o PDF ou segue um redirecionamento. */
internal suspend fun readCorrectionPhoto(url: String): Bitmap? {
    if (!photoAddress.matches(url)) return null
    return try {
        val connection = URL(url).openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 6_000
            connection.readTimeout = 8_000
            connection.useCaches = false
            if (connection.responseCode != 200 || connection.contentLength > MAX_BYTES) return null
            val output = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (output.size() + count > MAX_BYTES) return null
                    output.write(buffer, 0, count)
                }
            }
            decodePhoto(output.toByteArray())
        } finally {
            connection.disconnect()
        }
    } catch (_: IOException) {
        null
    }
}

internal fun decodePhoto(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outMimeType != "image/png" || bounds.outWidth !in 1..4096 || bounds.outHeight !in 1..4096) return null
    val options = BitmapFactory.Options().apply {
        inSampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize > 2048) inSampleSize *= 2
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}
