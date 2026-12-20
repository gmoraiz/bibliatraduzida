package com.bibliatraduzida

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ShareUiTest {
    private val compose = createEmptyComposeRule()
    @get:Rule val reader = isolatedReader(compose)

    private fun launch(path: String = "genesis/2/?v=4") = ActivityScenario.launch<MainActivity>(
        Intent(Intent.ACTION_VIEW, Uri.parse("https://bibliatraduzida.com/figueiredo/$path"),
            InstrumentationRegistry.getInstrumentation().targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )

    private fun tap(tag: String) {
        compose.waitForTag(tag)
        compose.onNodeWithTag(tag).performClick()
    }

    private fun reference(title: String) {
        compose.waitForTag("share-sheet")
        compose.onNodeWithTag("share-reference", useUnmergedTree = true).assertTextEquals(title)
    }

    private fun verse(number: Int) = compose.onNodeWithTag("verse-$number", useUnmergedTree = true)

    @Test
    fun sharingByNumberLeavesNoHighlight() {
        launch("genesis/1/").use {
            compose.waitForTag("number-1/1")
            val top = verse(1).getUnclippedBoundsInRoot().top
            compose.onNodeWithTag("number-1/1").performTouchInput { click() }
            reference("Gênesis 1, 1")
            tap("share-close")
            compose.onNodeWithTag("share-sheet").assertDoesNotExist()
            compose.capture("31-after-close")
            compose.onNode(isSelected()).assertDoesNotExist()
            assertEquals(top, verse(1).getUnclippedBoundsInRoot().top)
        }
    }

    @Test
    fun tapOnTextDismissesLinkHighlight() {
        launch("genesis/1/?v=1").use {
            compose.waitForTag("number-1/1")
            compose.onNodeWithTag("number-1/1").assertIsSelected()
            compose.capture("31-link-highlight")
            verse(2).performTouchInput { click() }
            compose.onNode(isSelected()).assertDoesNotExist()
            compose.onNodeWithTag("share-sheet").assertDoesNotExist()
        }
    }

    @Test
    fun numberOpensAnAdjustableRangeAndMenuOffersTheEntireChapter() {
        launch().use {
            compose.waitForTag("number-4/1")
            val top = verse(4).getUnclippedBoundsInRoot().top
            tap("number-4/1")
            reference("Gênesis 2, 4")
            compose.onNodeWithTag("share-pdf").assertDoesNotExist()
            compose.capture("31-versiculo")
            tap("share-more")
            reference("Gênesis 2, 4–5")
            tap("share-more")
            reference("Gênesis 2, 4–6")
            compose.capture("31-intervalo")
            tap("include-link")
            compose.onNodeWithTag("share-url").assertDoesNotExist()
            tap("share-link")
            reference("Gênesis 2, 4–6")
            compose.onNodeWithTag("share-url").assertTextEquals("https://bibliatraduzida.com/figueiredo/genesis/2/?v=4")
            compose.onNodeWithTag("share-body").assertDoesNotExist()
            compose.capture("31-link")
            tap("share-image")
            compose.waitForTag("share-image-preview")
            compose.capture("31-imagem")
            tap("share-text")
            compose.onNodeWithTag("include-link").assertIsOff()
            tap("share-less")
            reference("Gênesis 2, 4–5")
            tap("share-close")
            compose.onNodeWithTag("share-sheet").assertDoesNotExist()
            compose.onNode(isSelected()).assertDoesNotExist()
            assertEquals(top, verse(4).getUnclippedBoundsInRoot().top)
            tap("open-menu")
            tap("share-chapter")
            reference("Gênesis 2")
            compose.onNodeWithTag("share-pdf").assertIsSelected()
            tap("share-text")
            compose.onNodeWithTag("share-text").assertIsSelected()
            compose.capture("31-capitulo")
            tap("share-link")
            compose.onNodeWithTag("share-url").assertTextEquals("https://bibliatraduzida.com/figueiredo/genesis/2/")
            tap("share-close")
            assertEquals(top, verse(4).getUnclippedBoundsInRoot().top)
        }
    }

    @Test
    fun chapterDefaultsToPdfWithForwardAndBackNavigation() {
        launch("salmos/118/").use {
            compose.waitForTag("chapter")
            tap("open-menu")
            tap("share-chapter")
            reference("Livro dos Salmos 118")
            compose.onNodeWithTag("share-pdf").assertIsSelected()
            compose.waitForTag("share-pdf-preview")
            compose.onNodeWithTag("share-continuation").assertDoesNotExist()
            compose.onNodeWithTag("share-prev").assertIsNotEnabled()
            compose.onNodeWithTag("share-next").assertIsEnabled()
            compose.capture("31-pdf")
            tap("share-next")
            compose.waitForTag("share-pdf-preview")
            compose.onNodeWithTag("share-prev").assertIsEnabled()
            tap("share-prev")
            compose.waitForTag("share-pdf-preview")
            compose.onNodeWithTag("share-prev").assertIsNotEnabled()
            tap("share-close")
            compose.onNodeWithTag("chapter").assertIsDisplayed()
        }
    }

    @Test
    fun longPsalmImagePreviewStopsAtFiveAndAlwaysShowsContinuation() {
        launch("salmos/118/").use {
            compose.waitForTag("chapter")
            tap("open-menu")
            tap("share-chapter")
            reference("Livro dos Salmos 118")
            tap("share-image")
            fun imagePage(): String {
                compose.waitForTag("share-image-preview")
                compose.onNodeWithTag("share-continuation").assertIsDisplayed()
                return compose.onNodeWithTag("share-image-preview")
                    .fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
            }
            val pages = mutableListOf(imagePage())
            compose.onNodeWithTag("share-prev").assertIsNotEnabled()
            compose.onNodeWithTag("share-next").assertIsEnabled()
            compose.onNodeWithTag("share-all").assertIsOn()
            compose.capture("31-salmo118-1")
            tap("share-next")
            pages += imagePage()
            compose.onNodeWithTag("share-prev").assertIsEnabled()
            tap("share-all")
            compose.onNodeWithTag("share-all").assertIsOff()
            compose.capture("31-salmo118-2")
            repeat(3) {
                compose.onNodeWithTag("share-next").assertIsEnabled()
                tap("share-next")
                pages += imagePage()
            }
            assertEquals(5, pages.distinct().size)
            compose.onNodeWithTag("share-next").assertIsNotEnabled()
            compose.capture("31-salmo-limite")
            tap("share-prev")
            assertEquals(pages[3], imagePage())
            compose.onNodeWithTag("share-next").assertIsEnabled()
            tap("share-close")
            compose.onNodeWithTag("chapter").assertIsDisplayed()
        }
    }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return layouts.single()
    }

    private fun SemanticsNodeInteraction.selection() = fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]

    @Test
    fun accessibilitySelectionCanBeUpdatedAndClearedWithoutOpeningTheSheet() {
        launch().use {
            compose.waitForTag("number-4/1")
            val row = verse(4)
            row.performSemanticsAction(SemanticsActions.SetSelection) { assertTrue(it(10, 16, false)) }
            assertEquals(TextRange(10, 16), row.selection())
            row.performSemanticsAction(SemanticsActions.SetSelection) { assertTrue(it(4, 16, false)) }
            assertEquals(TextRange(4, 16), row.selection())
            row.performSemanticsAction(SemanticsActions.SetSelection) { assertTrue(it(4, 4, false)) }
            assertFalse(SemanticsProperties.TextSelectionRange in row.fetchSemanticsNode().config)
            compose.onNodeWithTag("share-sheet").assertDoesNotExist()
        }
    }

    // Medir as alças e os caracteres no próprio layout, sem depender da posição da barra.
    private fun dragHandle(start: Boolean, from: Int, to: Int, offset: Int) {
        val list = compose.onNodeWithTag("chapter")
        val origin = list.fetchSemanticsNode().boundsInRoot.topLeft
        val source = verse(from)
        val target = verse(to)
        val range = source.selection()
        val box = source.layout().getBoundingBox(if (start) range.start else range.end - 1)
        val handle = Offset(if (start) box.left else box.right, box.bottom)
        val grip = with(compose.density) { 10.dp.toPx() }
        val finger = Offset(if (start) -grip else grip, grip)
        val point = source.fetchSemanticsNode().boundsInRoot.topLeft - origin + handle + finger
        val end = target.fetchSemanticsNode().boundsInRoot.topLeft - origin +
            target.layout().getCursorRect(offset).center + finger + Offset(0f, grip)
        list.performTouchInput { swipe(point, end, 460) }
    }

    @Test
    fun longPressAndBothHandlesCanSpanThreeVerses() {
        launch().use {
            compose.waitForTag("number-4/1")
            val middle = verse(5)
            val layout = middle.layout()
            val word = layout.layoutInput.text.text.indexOf("plantas")
            middle.performTouchInput { longClick(layout.getBoundingBox(word + 2).center) }
            assertEquals(TextRange(word, word + "plantas".length), middle.selection())
            dragHandle(start = false, from = 5, to = 6, offset = 12)
            assertEquals(TextRange(0, 12), verse(6).selection())
            dragHandle(start = true, from = 5, to = 4, offset = 10)
            assertEquals(TextRange(10, verse(4).layout().layoutInput.text.length), verse(4).selection())
            assertEquals(TextRange(0, layout.layoutInput.text.length), middle.selection())
            assertEquals(TextRange(0, 12), verse(6).selection())
            compose.onNodeWithTag("share-sheet").assertDoesNotExist()
            compose.capture("31-selecao")
        }
    }
}
