package com.bibliatraduzida

import android.content.Intent
import android.net.Uri
import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NoteDiagramUiTest {
    private val compose = createEmptyComposeRule()
    @get:Rule val reader = isolatedReader(compose)
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    private fun launch(query: String) = ActivityScenario.launch<MainActivity>(
        Intent(Intent.ACTION_VIEW, Uri.parse("https://bibliatraduzida.com/figueiredo/lucas/3/?$query"),
            instrumentation.targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )

    private fun openNote() {
        compose.waitForTag("number-23/1")
        compose.onNodeWithTag("verse-23", useUnmergedTree = true).performFirstLinkClick()
        compose.waitForTag("noteBody")
        compose.waitUntil(10_000) {
            (1..2).all { number ->
                compose.onAllNodes(hasTestTag("note-diagram-$number") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    @Test
    fun bothDiagramsOpenAndReturnToTheSamePlaceInTheNote() {
        launch("v=23").use {
            openNote()
            compose.capture("51-lucas-nota")
            val body = compose.onNodeWithTag("noteBody")
            fun offset() = body.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
            for (i in 1..2) {
                val preview = compose.onNodeWithTag("note-diagram-$i").performScrollTo().assertIsDisplayed()
                val description = preview.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
                assertTrue(description.startsWith(if (i == 1) "Primeiro esquema" else "Segundo esquema"))
                val before = offset()
                compose.capture("51-lucas-$i")
                preview.performClick()
                compose.waitForTag("diagram-viewer")
                compose.onNodeWithTag("diagram-image").assertContentDescriptionEquals(description)
                val zoom = compose.onNodeWithTag("diagram-percent")
                zoom.assertTextEquals("100%")
                compose.onNodeWithTag("diagram-zoom-in").performClick()
                zoom.assertTextEquals("125%")
                if (i == 1) compose.capture("51-lucas-zoom")
                compose.onNodeWithTag("diagram-zoom-out").performClick()
                zoom.assertTextEquals("100%")
                compose.onNodeWithTag("diagram-zoom-out").performClick()
                zoom.assertTextEquals("75%")
                compose.onNodeWithTag("diagram-fit").performClick()
                zoom.assertTextEquals("100%")
                if (i == 1) instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                else compose.onNodeWithTag("diagram-close").performClick()
                compose.onNodeWithTag("diagram-viewer").assertDoesNotExist()
                assertEquals(before, offset(), 1f)
            }
        }
    }

    @Test
    fun comparisonKeepsTheSelectedVerseAfterClosingTheNote() {
        launch("compare=vulgata&v=23").use {
            compose.waitForTag("comparison-23/1")
            openNote()
            compose.onNodeWithTag("note-diagram-2").performScrollTo().performClick()
            compose.waitForTag("diagram-viewer")
            compose.capture("51-lucas-comparacao")
            compose.onNodeWithTag("diagram-close").performClick()
            compose.waitForTag("noteBody")
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            compose.waitForTag("comparison-23/1")
            compose.onNodeWithTag("number-23/1").assertIsSelected()
        }
    }
}
