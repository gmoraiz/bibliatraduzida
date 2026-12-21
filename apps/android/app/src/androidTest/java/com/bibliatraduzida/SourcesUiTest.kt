package com.bibliatraduzida

import android.content.Intent
import android.net.Uri
import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.lifecycle.ViewModelProvider
import com.bibliatraduzida.reader.Library
import com.bibliatraduzida.reader.ReaderViewModel
import com.bibliatraduzida.reader.cachedPdf
import com.bibliatraduzida.ui.ReaderTheme
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SourcesUiTest {
    private val compose = createEmptyComposeRule()
    @get:Rule val reader = isolatedReader(compose)
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    private fun launch(path: String) = ActivityScenario.launch<MainActivity>(
        Intent(Intent.ACTION_VIEW, Uri.parse("https://bibliatraduzida.com/$path"),
            instrumentation.targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )

    // Isolar a pasta inteira para que o limite do cache não descarte PDFs anteriores.
    private fun withPdf(path: String, run: () -> Unit) {
        val context = instrumentation.targetContext
        val file = cachedPdf(context, "https://bibliatraduzida.com/edicoes/$path")
        val directory = requireNotNull(file.parentFile)
        val backup = File(context.cacheDir, "saved-pdf-" + UUID.randomUUID())
        val existed = directory.exists()
        if (existed) check(directory.renameTo(backup))
        try {
            check(directory.mkdir())
            instrumentation.context.assets.open(path).use { input ->
                file.outputStream().use { input.copyTo(it) }
            }
            run()
        } finally {
            directory.deleteRecursively()
            if (existed) check(backup.renameTo(directory))
        }
    }

    private fun tap(tag: String) {
        compose.waitForTag(tag)
        compose.onNodeWithTag(tag).performClick()
    }

    private fun checkPage(number: Int, count: Int = 6) {
        compose.waitForTag("pdf-image")
        compose.onNodeWithTag("pdf-page").assertTextEquals("$number / $count")
        if (number == 1) compose.onNodeWithTag("pdf-previous").assertIsNotEnabled()
        if (number == count) compose.onNodeWithTag("pdf-next").assertIsNotEnabled()
    }

    @Test
    fun zoomPagesAndBackKeepAllEditionsAndSelectedVerse() = withPdf("figueiredo/genesis/1.pdf") {
        launch("figueiredo/genesis/1/?compare=all&v=13").use {
            compose.waitForTag("comparison-13/1")
            val row = compose.onNodeWithTag("comparison-13/1")
            val position = row.getUnclippedBoundsInRoot().top
            tap("open-menu")
            tap("sources")
            compose.waitForTag("source-option-figueiredo")
            for (id in listOf("figueiredo-original", "vulgata", "douay-rheims")) {
                compose.onNodeWithTag("source-option-$id").assertHasClickAction()
            }
            compose.capture("51-fontes-genesis")
            tap("source-option-figueiredo")
            compose.waitForTag("pdf-viewer")
            checkPage(1)
            compose.capture("51-genesis-1950")
            val percent = compose.onNodeWithTag("pdf-percent")
            percent.assertTextEquals("100%")
            tap("pdf-zoom-in")
            percent.assertTextEquals("125%")
            tap("pdf-zoom-in")
            percent.assertTextEquals("150%")
            tap("pdf-zoom-out")
            percent.assertTextEquals("125%")
            tap("pdf-fit")
            percent.assertTextEquals("100%")
            tap("pdf-next")
            checkPage(2)
            compose.onNodeWithTag("pdf-image").performTouchInput {
                val distance = Offset(width * .12f, 0f)
                pinch(center - distance, center - distance * 2f, center + distance, center + distance * 2f)
            }
            val zoom = percent.fetchSemanticsNode().config[SemanticsProperties.Text].single().text
            org.junit.Assert.assertTrue(zoom, zoom.removeSuffix("%").toInt() > 150)
            compose.capture("51-pinca")
            tap("pdf-fit")
            tap("pdf-previous")
            checkPage(1)
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            compose.waitForTag("comparison-13/1")
            compose.onNodeWithTag("pdf-viewer").assertDoesNotExist()
            compose.onNodeWithTag("compare-count").assertTextEquals("+3")
            compose.onNodeWithTag("number-13/1").assertIsSelected()
            assertEquals(position, row.getUnclippedBoundsInRoot().top)
        }
    }

    @Test
    fun individualReadingCanOpenTheOtherPrintingAndCloseIt() = withPdf("figueiredo-original/genesis/1.pdf") {
        launch("figueiredo/genesis/1/?v=13").use {
            compose.waitForTag("number-13/1")
            tap("open-menu")
            tap("sources")
            compose.waitForTag("source-option-figueiredo")
            compose.onNodeWithTag("source-option-vulgata").assertDoesNotExist()
            compose.onNodeWithTag("source-option-figueiredo-original").performScrollTo().performClick()
            checkPage(1, 9)
            compose.capture("51-genesis-original")
            tap("pdf-close")
            compose.waitForTag("number-13/1")
            compose.onNodeWithTag("pdf-viewer").assertDoesNotExist()
            compose.onNodeWithTag("number-13/1").assertIsSelected()
        }
    }

    @Test
    fun openingAnIntroductionPreservesTheExpandedIndex() = withPdf("figueiredo/genesis/introducao.pdf") {
        launch("figueiredo/genesis/1/").use {
            tap("open-menu")
            tap("go-book")
            compose.waitForTag("introduction")
            tap("introduction")
            // A edição de 1950 já traz um link no último parágrafo curto.
            compose.onNodeWithTag("book-index").performScrollToNode(hasTestTag("intro-text-2"))
            compose.onNodeWithTag("intro-text-2", useUnmergedTree = true).performFirstLinkClick()
            compose.waitForTag("pdf-image")
            compose.capture("51-introducao")
            tap("pdf-close")
            compose.waitForTag("intro-text-2")
        }
    }

    @Test
    fun missingChapterOffersSourcesAndIndexWithoutComparisonOrPageTurn() = withPdf("figueiredo/genesis/1.pdf") {
        launch("figueiredo/genesis/1/").use { activity ->
            compose.waitForTag("chapter")
            // Simular só o estado da tela, sem substituir nenhum arquivo de leitura.
            activity.onActivity { ViewModelProvider(it)[ReaderViewModel::class.java].setDark(true) }
            compose.waitForIdle()
            activity.onActivity {
                val model = ViewModelProvider(it)[ReaderViewModel::class.java]
                val missing = model.state.value.copy(pages = emptyMap(), failed = true)
                it.setContent {
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                        ReaderTheme(true) { Library(model, missing, dark = true) }
                    }
                }
            }
            compose.waitForTag("missing-chapter")
            compose.onNodeWithTag("chapter").assertDoesNotExist()
            compose.onNodeWithTag("compare").assertDoesNotExist()
            compose.onNodeWithTag("fallback-figueiredo-original").assertIsDisplayed()
            compose.capture("51-sem-texto")
            tap("fallback-figueiredo")
            checkPage(1)
            compose.capture("51-escuro-ampliado")
            tap("pdf-close")
            compose.onNodeWithText("Índice do livro").performScrollTo().performClick()
            compose.waitForTag("book-index")
        }
    }

    @Test
    fun correctionOpensCitedPageOverFootnote() = withPdf("figueiredo-original/romanos/6.pdf") {
        launch("figueiredo-original/romanos/6/?v=14").use {
            compose.waitForTag("number-14/1")
            compose.onNodeWithTag("verse-14", useUnmergedTree = true).performFirstLinkClick()
            compose.waitForTag("noteBody")
            compose.onNodeWithTag("note-text", useUnmergedTree = true).performFirstLinkClick()
            compose.waitForTag("correction-detail")
            compose.onNodeWithText("Ver página no PDF").performScrollTo().performClick()
            compose.waitForTag("pdf-image")
            val counter = compose.onNodeWithTag("pdf-page").fetchSemanticsNode().config[SemanticsProperties.Text]
            org.junit.Assert.assertTrue(counter.single().text.startsWith("5 / "))
            compose.capture("51-romanos")
            tap("pdf-close")
            compose.waitForTag("correction-detail")
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            compose.waitForTag("noteBody")
        }
    }

    @Test
    fun jamesWithoutLatinLinkOmitsOnlyTheUnavailableSource() {
        launch("vulgata/tiago/1/?v=1").use {
            compose.waitForTag("number-1/1")
            tap("open-menu")
            compose.waitForTag("compare")
            compose.onNodeWithTag("sources").assertDoesNotExist()
            compose.capture("51-tiago-vulgata")
        }
        launch("vulgata/tiago/1/?compare=all&v=1").use {
            compose.waitForTag("comparison-1/1")
            tap("open-menu")
            tap("sources")
            compose.waitForTag("source-option-figueiredo")
            compose.onNodeWithTag("source-option-vulgata").assertDoesNotExist()
            compose.onNodeWithTag("source-option-douay-rheims").performScrollTo().assertIsDisplayed()
            compose.capture("51-tiago-comparacao")
        }
    }
}
