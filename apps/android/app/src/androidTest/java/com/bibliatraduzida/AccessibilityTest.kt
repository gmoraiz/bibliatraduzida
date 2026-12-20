package com.bibliatraduzida

import android.view.KeyEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.Constraints
import com.bibliatraduzida.reader.ReadingLines
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class AccessibilityTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    @get:Rule val reader = isolatedReader(compose)

    @Before
    fun start() {
        compose.waitForTag("chapter")
    }

    private fun visible(text: String) {
        compose.waitUntil(15_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(text).assertIsDisplayed()
    }

    private fun key(code: Int) {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(code)
        compose.waitForIdle()
    }

    private fun SemanticsNodeInteraction.actions() = fetchSemanticsNode().config[SemanticsActions.CustomActions]

    private fun SemanticsNodeInteraction.activate(label: String) {
        val action = actions().single { it.label == label }
        compose.runOnIdle { assertTrue(action.action()) }
    }

    private fun samuel(number: Int): SemanticsNodeInteraction {
        compose.onNodeWithTag("open-books").performClick()
        compose.choose("book-list", "book-1-samuel")
        compose.choose("chapter-grid", "chapter-$number")
        visible("PRIMEIRO LIVRO DE SAMUEL")
        visible("Capítulo $number")
        compose.onNodeWithTag("chapter").performScrollToIndex(1)
        return compose.onNodeWithTag("verse-1", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun eachSamuelCallOpensItsOwnNoteAndKeepsTheVerseInPlace() {
        compose.onNodeWithTag("open-editions").performClick()
        compose.onNodeWithTag("edition-figueiredo-original").performClick()
        visible("Pe. Figueiredo (original)")
        val verse = samuel(13)
        val position = verse.getUnclippedBoundsInRoot().top
        for ((sign, title) in listOf(
            "(a)" to "(a) Era Saul filho d’hum anno, &c.",
            "(b)" to "(b) E reinou dous annos sobre Israel.",
        )) {
            verse.activate("Abrir nota $sign")
            compose.waitForTag("noteBody")
            visible(title)
            key(KeyEvent.KEYCODE_BACK)
            compose.onNodeWithTag("noteBody").assertDoesNotExist()
            assertEquals(position, verse.getUnclippedBoundsInRoot().top)
        }
    }

    @Test
    fun keyboardOpensFirstGenesisNoteAndEscapeReturnsFocusToTheCall() {
        val link = hasAnyAncestor(hasTestTag("verse-1")) and hasClickAction()
        val focused = compose.onAllNodes(link and isFocused(), useUnmergedTree = true)
        // A ordem da barra pode variar. Percorrer com Tab até a chamada do primeiro versículo.
        for (step in 1..16) {
            if (focused.fetchSemanticsNodes().isNotEmpty()) break
            key(KeyEvent.KEYCODE_TAB)
        }
        val call = compose.onNode(link, useUnmergedTree = true).assertIsFocused()
        key(KeyEvent.KEYCODE_ENTER)
        compose.waitForTag("noteBody")
        visible("(1) NO PRINCÍPIO")
        val close = compose.onAllNodes(hasContentDescription("Fechar nota") and isFocused())
        compose.waitUntil(5_000) { close.fetchSemanticsNodes().isNotEmpty() }
        key(KeyEvent.KEYCODE_ESCAPE)
        compose.onNodeWithTag("noteBody").assertDoesNotExist()
        compose.waitUntil(5_000) { focused.fetchSemanticsNodes().isNotEmpty() }
        call.assertIsFocused()
    }

    @Test
    fun tapJustOutsideTheSuperscriptOpensItsNote() {
        val verse = samuel(1)
        val layouts = mutableListOf<TextLayoutResult>()
        verse.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val text = layout.layoutInput.text
        val start = text.text.indexOf("[1]")
        assertTrue(start >= 0 && text.spanStyles.any {
            it.start == start && it.end == start + 3 && it.item.baselineShift == BaselineShift.Superscript
        })
        // Medir a chamada na fonte e largura reais. Tocar fora do glifo, ainda dentro do texto.
        val bounds = layout.getPathForRange(start, start + 3).getBounds()
        val gap = with(compose.density) { 2.dp.toPx() }
        val x = if (bounds.right + gap < layout.size.width) bounds.right + gap else bounds.left - gap
        verse.performTouchInput { click(Offset(x, bounds.center.y)) }
        compose.waitForTag("noteBody")
        visible("EFRATEU")
    }

    @Test
    fun changingLineBreaksAndBackDoesNotLoseAWordsPosition() {
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithTag("verse-2", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val initial = layouts.single()
        val input = initial.layoutInput
        val measure = TextMeasurer(input.fontFamilyResolver, input.density, input.layoutDirection)
        val hash = input.text.text.hashCode()
        val lines = ReadingLines().apply { text = initial }
        val y = initial.getLineTop(1).toInt() + 7
        val first = checkNotNull(lines.anchor(y, hash, null))
        assertTrue(first.character > 0)
        for (width in listOf(initial.size.width / 2, initial.size.width * 2, initial.size.width)) {
            lines.text = measure.measure(input.text, input.style, constraints = Constraints(maxWidth = width))
            val restored = checkNotNull(lines.anchor(lines.offset(first), hash, first))
            assertEquals(first.character, restored.character)
            assertEquals(y, ReadingLines().apply { text = initial }.offset(restored))
        }
    }

    @Test
    fun chapterActionsTurnPagesWithoutSwipingAndRespectTheFirstPage() {
        val chapter = compose.onNodeWithTag("chapter")
        assertTrue(chapter.actions().none { it.label == "Capítulo anterior" })
        chapter.activate("Próximo capítulo")
        visible("Capítulo 2")
        chapter.activate("Capítulo anterior")
        visible("Capítulo 1")
        assertTrue(chapter.actions().none { it.label == "Capítulo anterior" })
    }
}
