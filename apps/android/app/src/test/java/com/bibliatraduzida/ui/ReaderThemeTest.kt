package com.bibliatraduzida.ui

import androidx.compose.ui.graphics.toArgb
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderThemeTest {
    @Test
    fun materialColorsFollowBothSharedPalettes() {
        val theme = JSONObject(File(requireNotNull(System.getProperty("shared.theme"))).readText())
        for ((mode, colors) in mapOf("light" to lightColors, "dark" to darkColors)) {
            val expected = theme.getJSONObject(mode)
            val actual = mapOf(
                "paper" to colors.background,
                "surface" to colors.surface,
                "ink" to colors.onBackground,
                "ink-soft" to colors.onSurfaceVariant,
                "muted" to colors.secondary,
                "rule" to colors.outlineVariant,
                "rule-strong" to colors.outline,
                "accent" to colors.primary,
                "accent-soft" to colors.primaryContainer,
                "verse-marked" to colors.tertiaryContainer,
                "correction" to colors.error,
            )
            assertEquals(expected.keys().asSequence().toSet(), actual.keys)
            for ((role, color) in actual) {
                val argb = "ff" + expected.getString(role).removePrefix("#")
                assertEquals("$mode/$role", argb.toLong(16).toInt(), color.toArgb())
            }
            assertEquals(colors.onBackground, colors.onSurface)
        }
    }
}
