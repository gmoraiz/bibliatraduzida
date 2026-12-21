package com.bibliatraduzida

import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.inspector.WindowInspector
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.bibliatraduzida.reader.parseChapter
import androidx.lifecycle.ViewModelProvider
import com.bibliatraduzida.reader.ReaderViewModel
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReaderRenderTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    @get:Rule val reader = RuleChain.outerRule(object : ExternalResource() {
        private fun preferences() = RuntimeEnvironment.getApplication()
            .getSharedPreferences("reader", Context.MODE_PRIVATE)

        override fun before() {
            check(preferences().edit().clear().putBoolean("booksHintSeen", true).commit())
        }

        // ON_PAUSE grava a última rolagem ao encerrar a Activity.
        override fun after() {
            check(preferences().edit().clear().commit())
        }
    }).around(compose)

    private fun toggleTheme(dark: Boolean) {
        compose.onNodeWithTag("open-menu").performClick()
        val label = if (dark) "Ativar tema escuro" else "Ativar tema claro"
        compose.onNodeWithContentDescription(label).assertIsDisplayed().performClick()
    }

    private fun waitForTag(tag: String) {
        compose.waitUntil(30_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun choose(list: String, tag: String) {
        compose.onNodeWithTag(list).performScrollToNode(hasTestTag(tag))
        compose.onNodeWithTag(tag).performClick()
    }

    @Before
    fun openReader() {
        waitForTag("chapter")
        compose.onNodeWithTag("chapter").performScrollToIndex(0)
        waitForChapter()
    }

    private fun waitForChapter() {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText("Capítulo 1").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun capture(name: String) {
        // Robolectric não fornece o quadro do PixelCopy usado por captureToImage.
        // Desenhar a janela do capítulo e, quando visível, a janela da folha.
        val image = compose.runOnIdle {
            val decor = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            decor.draw(canvas)
            WindowInspector.getGlobalWindowViews().filter { it !== decor && it.isShown }.forEach { it.draw(canvas) }
            bitmap
        }
        val dir = File(requireNotNull(System.getProperty("reader.screenshots")))
        dir.mkdirs()
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun bothThemesAndFirstFootnote() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, compose.activity.requestedOrientation)
        val verse = compose.onNodeWithTag("verse-1", useUnmergedTree = true)
        val initialTop = verse.assertIsDisplayed().getUnclippedBoundsInRoot().top
        capture("390-claro")
        toggleTheme(dark = true)
        capture("390-escuro")
        verse.performFirstLinkClick()
        compose.onNodeWithText("(1) NO PRINCÍPIO").assertIsDisplayed()
        capture("390-escuro-nota")
        val body = compose.onNodeWithTag("noteBody")
        fun range() = body.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        body.performTouchInput { swipeUp() }
        assertEquals(range().maxValue(), range().value(), 0f)
        capture("390-escuro-nota-fim")
        compose.onNodeWithContentDescription("Fechar nota").performClick()
        compose.onNodeWithTag("noteBody").assertDoesNotExist()
        assertEquals(initialTop, verse.getUnclippedBoundsInRoot().top)
        verse.performFirstLinkClick()
        assertEquals(0f, range().value(), 0f)
        compose.onNodeWithContentDescription("Fechar nota").performClick()
        toggleTheme(dark = false)
    }

    @Test
    fun accessibilityActionsOpenEachPrintedNote() {
        val source = File(requireNotNull(System.getProperty("chapter.file")))
        val chapter = parseChapter(source.readText())
        chapter.verses.forEachIndexed { index, verse ->
            val call = verse.text.calls.singleOrNull() ?: return@forEachIndexed
            compose.onNodeWithTag("chapter").performScrollToIndex(index + 1)
            val node = compose.onNodeWithTag("verse-${verse.number}", useUnmergedTree = true)
            val action = node.fetchSemanticsNode().config[SemanticsActions.CustomActions].single()
            assertEquals("Abrir nota ${verse.text.text.substring(call.start, call.end)}", action.label)
            compose.runOnIdle { assertTrue(action.action()) }
            val note = chapter.notes.getValue(call.key)
            compose.onNodeWithText(note.label.text).assertIsDisplayed()
            compose.onNodeWithText(note.text.text).assertExists()
            compose.onNodeWithContentDescription("Fechar nota").performClick()
        }
    }

    @Test
    fun reversingScrollRevealsTheCompactBar() {
        val chapter = compose.onNodeWithTag("chapter")
        chapter.performScrollToIndex(12)
        chapter.performTouchInput { swipeUp(durationMillis = 600) }
        compose.onNodeWithText("Pe. Figueiredo (1950)").assertIsNotDisplayed()
        capture("390-recolhido")
        chapter.performTouchInput { swipeDown(startY = height * .25f, endY = height * .55f, durationMillis = 600) }
        compose.onNodeWithText("Gênesis 1").assertIsDisplayed()
        compose.onNodeWithText("Capítulo 1").assertIsNotDisplayed()
        capture("390-retorno")
        compose.onNodeWithTag("open-chapters").performClick()
        compose.onNodeWithTag("picker-books").performClick()
        compose.onNodeWithTag("book-list").assertIsDisplayed()
    }

    @Test
    fun enlargedTextAndThemeSurviveRecreation() {
        toggleTheme(dark = true)
        RuntimeEnvironment.setFontScale(1.6f)
        compose.activityRule.scenario.recreate()
        waitForChapter()
        compose.onNodeWithContentDescription("Versículo 1").assertIsDisplayed()
        capture("390-ampliado")
        compose.onNodeWithTag("chapter").performScrollToIndex(1)
        compose.onNodeWithTag("verse-1", useUnmergedTree = true).performFirstLinkClick()
        compose.onNodeWithContentDescription("Fechar nota").assertIsDisplayed()
        capture("390-ampliado-nota")
        compose.onNodeWithContentDescription("Fechar nota").performClick()
        toggleTheme(dark = false)
    }

    @Test
    @Config(qualifiers = "w800dp-h1024dp-port-mdpi")
    fun wideColumn() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, compose.activity.requestedOrientation)
        compose.onNodeWithTag("open-menu").performClick()
        compose.onNodeWithTag("go-edition").performClick()
        waitForTag("edition-list")
        capture("800-edicao")
        choose("edition-list", "edition-book-genesis")
        waitForTag("book-index")
        capture("800-sumarios")
        choose("book-index", "numbers")
        capture("800-numeros")
        choose("book-index", "chapter-1")
        waitForChapter()
        compose.onNodeWithTag("verse-1").assertIsDisplayed()
        capture("800-claro")
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun landscape() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, compose.activity.requestedOrientation)
        toggleTheme(dark = true)
        compose.onNodeWithTag("verse-1").assertIsDisplayed()
        capture("1280-escuro")
    }

    private fun compare(other: String) {
        compose.onNodeWithTag("open-menu").performClick()
        compose.onNodeWithTag("compare").performClick()
        compose.onNodeWithTag("compare-$other").performScrollTo().performClick()
        compose.onNodeWithTag("compare-done").performClick()
        waitForTag("comparison-1/1")
    }

    @Test
    fun comparisonOnPhone() {
        compare("vulgata")
        capture("4-390-duas")
        compose.onNodeWithTag("comparison-details").performClick()
        compose.onNodeWithTag("source-vulgata").assertIsDisplayed()
        capture("4-390-fontes")
        compose.onNodeWithTag("comparison-details").performClick()
        compare("all")
        capture("4-390-quatro")
        compose.onNodeWithTag("verse-1", true).performFirstLinkClick()
        compose.onNodeWithText("(1) NO PRINCÍPIO").assertIsDisplayed()
        capture("4-390-nota")
        compose.onNodeWithContentDescription("Fechar nota").performClick()
        toggleTheme(dark = true)
        RuntimeEnvironment.setFontScale(1.6f)
        compose.activityRule.scenario.recreate()
        waitForTag("chapter")
        compose.onNodeWithTag("chapter").performScrollToIndex(1)
        compose.onNodeWithTag("number-1/1").assertIsDisplayed()
        capture("4-390-ampliado")
        compose.onNodeWithTag("compare-count").performClick()
        compose.onNodeWithTag("compare-all").assertIsDisplayed()
        capture("4-390-seletor-grande")
    }

    @Test
    @Config(qualifiers = "w800dp-h1024dp-port-mdpi")
    fun comparisonOnTablet() {
        compare("vulgata")
        fun position(tag: String) = compose.onNodeWithTag(tag, true).getUnclippedBoundsInRoot()
        assertEquals(position("verse-1").top, position("vulgata-verse-1").top)
        assertTrue(position("verse-1").right < position("vulgata-verse-1").left)
        capture("4-800-duas")
        compare("all")
        waitForTag("figueiredo-original-verse-1")
        assertTrue(position("verse-1").bottom < position("vulgata-verse-1").top)
        capture("4-800-quatro")
        compose.onNodeWithTag("chapter").performScrollToIndex(13)
        compose.onNodeWithTag("number-13/1").assertIsDisplayed()
        RuntimeEnvironment.setQualifiers("w1280dp-h800dp-land-mdpi")
        compose.activityRule.scenario.recreate()
        waitForTag("comparison-13/1")
        compose.onNodeWithTag("number-13/1").assertIsDisplayed()
        assertEquals(position("verse-13").top, position("vulgata-verse-13").top)
        capture("4-1280-rotacao")
        compose.onNodeWithTag("chapter").performScrollToIndex(0)
        capture("4-1280-quatro")
        compose.onNodeWithTag("remove-vulgata").performClick()
        waitForTag("comparison-1/1")
        compose.onNodeWithTag("remove-vulgata").assertDoesNotExist()
        capture("4-1280-tres")
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun comparisonPsalmWithResize() {
        toggleTheme(dark = true)
        compose.runOnIdle {
            ViewModelProvider(compose.activity)[ReaderViewModel::class.java].openLink(
                "https://bibliatraduzida.com/figueiredo/salmos/118/?compare=all&v=100",
            )
        }
        waitForTag("comparison-100/1")
        compose.onNodeWithTag("number-100/1").assertIsDisplayed()
        capture("4-1280-salmo118")
        RuntimeEnvironment.setQualifiers("w510dp-h800dp-port-mdpi")
        compose.activityRule.scenario.recreate()
        waitForTag("comparison-100/1")
        compose.onNodeWithTag("number-100/1").assertIsDisplayed()
        capture("4-510-salmo118")
        compose.onNodeWithTag("chapter").performScrollToIndex(177)
        compose.onNodeWithTag("douay-rheims-number-176/1").assertExists()
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun comparisonSectionsAndMissingVerse() {
        fun open(path: String, target: String) {
            compose.runOnIdle {
                ViewModelProvider(compose.activity)[ReaderViewModel::class.java].openLink(
                    "https://bibliatraduzida.com/figueiredo/$path",
                )
            }
            waitForTag(target)
        }
        open("salmos/9/?compare=all&v=22", "comparison-22/1")
        assertEquals(compose.onNodeWithTag("verse-22", true).getUnclippedBoundsInRoot().top,
            compose.onNodeWithTag("vulgata-verse-22", true).getUnclippedBoundsInRoot().top)
        capture("4-1280-salmo9")
        open("deuteronomio/21/?compare=all&v=20", "comparison-20/1")
        compose.onNodeWithTag("figueiredo-original-verse-20", true).assertDoesNotExist()
        compose.onNodeWithTag("figueiredo-original-verse-21", true).assertIsDisplayed()
        capture("4-1280-lacuna")
        open("jeremias/52/?compare=figueiredo-original", "comparison-title-figueiredo-original")
        compose.onNodeWithTag("comparison-title-figueiredo-original", true).performFirstLinkClick()
        waitForTag("noteBody")
        capture("4-1280-nota-titulo")
        compose.onNodeWithContentDescription("Fechar nota").performClick()
        open("levitico/4/?compare=figueiredo-original", "comparison-summary-figueiredo")
        compose.onNodeWithTag("comparison-summary-figueiredo", true).performFirstLinkClick()
        waitForTag("noteBody")
        capture("4-1280-nota-sumario")
        compose.onNodeWithContentDescription("Fechar nota").performClick()
    }
}
