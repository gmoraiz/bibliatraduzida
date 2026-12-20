package com.bibliatraduzida.reader

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CorrectionPhotoTest {
    @Test
    fun onlyLocalEditionPngAddressesCanStartAnImageRequest() = runBlocking {
        val path = "/edicoes/figueiredo-original/romanos/6-nota-f.png"
        assertNull(readCorrectionPhoto("http://bibliatraduzida.com$path"))
        assertNull(readCorrectionPhoto("https://example.invalid$path"))
        assertNull(readCorrectionPhoto("https://bibliatraduzida.com/edicoes/figueiredo-original/romanos/6.pdf"))
    }

    @Test
    fun malformedOrOversizedPhotosAreRejectedAndWidePhotosAreSampled() {
        fun png(width: Int): ByteArray {
            val bitmap = Bitmap.createBitmap(width, 32, Bitmap.Config.ARGB_8888)
            return ByteArrayOutputStream().apply {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, this))
            }.toByteArray()
        }
        assertNull(decodePhoto("<html>".toByteArray()))
        assertNull(decodePhoto(png(4097)))
        val image = checkNotNull(decodePhoto(png(3000)))
        assertEquals(1500, image.width)
        assertEquals(16, image.height)
    }
}
