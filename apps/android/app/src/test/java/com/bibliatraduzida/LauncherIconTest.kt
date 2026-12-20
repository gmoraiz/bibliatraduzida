package com.bibliatraduzida

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LauncherIconTest {
    private fun render(drawable: Drawable, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(Canvas(bitmap))
        return bitmap
    }

    @Test
    fun themedIconFitsSafeCircle() {
        val app = RuntimeEnvironment.getApplication()
        for (id in listOf(R.mipmap.ic_launcher, R.mipmap.ic_launcher_round)) {
            val icon = app.getDrawable(id) as AdaptiveIconDrawable
            val mono = render(requireNotNull(icon.monochrome), 108)
            var pixels = 0
            for (y in 0 until 108) for (x in 0 until 108) {
                if (Color.alpha(mono.getPixel(x, y)) < 128) continue
                assertTrue(hypot(x - 53.5, y - 53.5) <= 33)
                pixels++
            }
            assertTrue(pixels > 500)
        }
    }

    @Test
    fun notificationHasTransparentBackgroundAndFace() {
        val app = RuntimeEnvironment.getApplication()
        val icon = render(requireNotNull(app.getDrawable(R.drawable.ic_notification)), 24)
        assertEquals(0, Color.alpha(icon.getPixel(0, 0)))
        assertEquals(0, Color.alpha(icon.getPixel(12, 8)))
        assertEquals(Color.WHITE, icon.getPixel(6, 18))
        assertEquals(Color.WHITE, icon.getPixel(18, 18))
    }
}
