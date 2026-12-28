package com.bibliatraduzida

import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.LinkAnnotation
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ReaderTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    @get:Rule val reader = isolatedReader(compose)

    @Before
    fun waitForChapter() {
        compose.waitForTag("chapter")
        compose.onNodeWithText("Capítulo 1").assertIsDisplayed()
    }

    @Test
    fun firstNoteScrollsSeparatelyAndBothDismissalsPreservePosition() {
        // Começar fora do topo também em janelas baixas ou com texto ampliado.
        compose.onNodeWithTag("chapter").performScrollToIndex(1)
        val verse = compose.onNodeWithTag("verse-1", useUnmergedTree = true)
        val position = verse.assertIsDisplayed().getUnclippedBoundsInRoot().top
        val body = compose.onNodeWithTag("noteBody")
        fun openNote() {
            verse.performFirstLinkClick { (it.item as? LinkAnnotation.Clickable)?.tag == "fn1_1" }
            compose.onNodeWithText("(1) NO PRINCÍPIO", substring = true).assertIsDisplayed()
            body.assertIsDisplayed()
        }
        fun scrollRange() = body.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]

        openNote()
        assertEquals(0f, scrollRange().value(), 0f)
        // Em uma janela ampla a nota inteira pode caber sem rolagem.
        if (scrollRange().maxValue() > 0f) {
            body.performTouchInput { swipeUp() }
            assertTrue(scrollRange().value() > 0f)
        }
        compose.onNodeWithContentDescription("Fechar nota").performClick()
        body.assertDoesNotExist()
        assertEquals(position, verse.getUnclippedBoundsInRoot().top)

        openNote()
        assertEquals(0f, scrollRange().value(), 0f)
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        body.assertDoesNotExist()
        assertEquals(position, verse.getUnclippedBoundsInRoot().top)
    }

    @Test
    fun themeCanBeChangedAndRestored() {
        val menu = compose.onNodeWithTag("open-menu")
        val dark = compose.onNodeWithContentDescription("Ativar tema escuro")
        val light = compose.onNodeWithContentDescription("Ativar tema claro")
        menu.performClick()
        val (first, second) = if (dark.isDisplayed()) dark to light else light to dark
        first.assertIsDisplayed().performClick()
        menu.performClick()
        second.assertIsDisplayed().performClick()
        menu.performClick()
        first.assertIsDisplayed()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.onNodeWithText("Capítulo 1").assertIsDisplayed()
    }

    @Test
    fun reversingScrollRevealsEditionAndReferenceAwayFromTheTop() {
        // Com fonte ampliada a barra compacta mantém o nome completo na descrição.
        val name = "Pe. Figueiredo (1950)"
        val edition = compose.onNode(hasText(name) or hasContentDescription(name))
        edition.assertIsDisplayed()
        val chapter = compose.onNodeWithTag("chapter")
        chapter.performScrollToIndex(12)
        chapter.performTouchInput { swipeUp(durationMillis = 500) }
        edition.assertIsNotDisplayed()
        chapter.performTouchInput {
            swipeDown(startY = height * 0.25f, endY = height * 0.55f, durationMillis = 500)
        }
        edition.assertIsDisplayed()
        compose.onNodeWithText("Gênesis 1").assertIsDisplayed()
        compose.onNodeWithText("Capítulo 1").assertIsNotDisplayed()
    }
}
