package com.bibliatraduzida

import android.os.Debug
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.bibliatraduzida.reader.ReaderViewModel
import com.bibliatraduzida.reader.parseBookIndex
import com.bibliatraduzida.reader.parseChapter
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain

/** Executar com -e exercise true. Acrescentar -e evidence true para guardar as imagens. */
class ReaderExerciseTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val arguments get() = InstrumentationRegistry.getArguments()

    // Aplicar o filtro antes de mudar as preferências ou iniciar a atividade.
    @get:Rule val reader = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            assumeTrue(arguments.getString("exercise") == "true")
        }
    }).around(isolatedReader(compose))

    private fun tap(tag: String) {
        compose.onNodeWithTag(tag).performClick()
    }

    private fun visible(text: String) {
        compose.waitUntil(15_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(text).assertIsDisplayed()
    }

    // Tempo de parede da ação instrumentada, com a animação e a sincronização do Compose.
    // A consulta do PSS e as capturas ficam fora dos intervalos das ações.
    private fun measure(name: String, action: () -> Unit) {
        compose.waitForIdle()
        val start = SystemClock.elapsedRealtimeNanos()
        action()
        compose.waitForIdle()
        val micros = (SystemClock.elapsedRealtimeNanos() - start) / 1_000
        Log.i("ReaderExercise", "action=$name elapsed_us=$micros pss_kib=${Debug.getPss()}")
    }

    private fun capture(name: String) {
        if (arguments.getString("evidence") == "true") measure("capture-$name") { compose.capture(name) }
    }

    // Manter o ensaio longo separado das capturas e do percurso curto da etapa 2.3.
    @Test
    fun hundredTurnsAndFourEditions() {
        assumeTrue(arguments.getString("endurance") == "true")
        visible("Capítulo 1")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val next = context.getString(R.string.next_chapter)
        val previous = context.getString(R.string.previous_chapter)
        for (step in 1..100) {
            val label = if (step <= 50) next else previous
            val turn = compose.onNodeWithTag("chapter").fetchSemanticsNode()
                .config[SemanticsActions.CustomActions].single { it.label == label }
            val number = when {
                step < 50 -> step + 1
                step == 50 -> 1 // Êxodo
                else -> 101 - step
            }
            measure("step-$step") {
                compose.runOnIdle { check(turn.action()) }
                visible("Capítulo $number")
            }
        }
        compose.onNodeWithText("GÊNESIS").assertIsDisplayed()
        repeat(5) { i ->
            measure("genesis-note-$i") {
                compose.onNodeWithTag("verse-1", true).performFirstLinkClick()
                compose.waitForTag("noteBody")
            }
            compose.onNodeWithContentDescription("Fechar nota").performClick()
        }
        tap("open-books")
        compose.choose("book-list", "book-salmos")
        compose.choose("chapter-grid", "chapter-118")
        visible("Salmo 118")
        tap("open-menu")
        tap("compare")
        compose.waitForTag("compare-all")
        val reader = compose.runOnIdle { ViewModelProvider(compose.activity)[ReaderViewModel::class.java] }
        repeat(20) { i ->
            measure("four-$i") {
                tap("compare-all")
                compose.waitForTag("compare-count")
            }
            check(reader.state.value.comparison?.chapters?.size == 4)
            tap("compare-all")
            compose.waitForTag("chapter")
            compose.onNodeWithTag("compare-count").assertDoesNotExist()
        }
        tap("compare-done")
        visible("Salmo 118")
    }

    @Test
    fun readingSession() {
        visible("Capítulo 1")
        visible("Pe. Figueiredo (1950)")
        for (i in 1..3) {
            tap("open-menu")
            measure("edition-$i") {
                tap("go-edition")
                compose.waitForTag("edition-list")
            }
            compose.onNodeWithTag("edition-list").performScrollToNode(hasTestTag("edition-book-genesis"))
            measure("book-$i") {
                tap("edition-book-genesis")
                compose.waitForTag("book-index")
            }
            tap("index-reader")
            visible("Capítulo 1")
        }
        for (n in 2..11) {
            measure("turn-$n") {
                compose.onNodeWithTag("chapter").performTouchInput {
                    swipe(Offset(width * .83f, height * .52f), Offset(width * .18f, height * .52f), 420)
                }
                visible("Capítulo $n")
            }
        }
        tap("open-books")
        compose.waitForTag("book-list")
        capture("livros")
        measure("psalm-grid") {
            compose.choose("book-list", "book-salmos")
            compose.onNodeWithTag("chapter-grid").performScrollToNode(hasTestTag("chapter-118"))
        }
        measure("psalm-118") {
            tap("chapter-118")
            visible("Salmo 118")
        }
        capture("salmo118")
        tap("open-editions")
        compose.waitForTag("edition-figueiredo")
        capture("edicoes")
        tap("edition-figueiredo-original")
        visible("Pe. Figueiredo (original)")
        tap("open-books")
        compose.choose("book-list", "book-genesis")
        tap("chapter-1")
        visible("Capítulo 1")
        tap("open-chapters")
        measure("intro") {
            tap("picker-intro")
            compose.waitForTag("intro-text-0")
        }
        capture("intro-longa")
        tap("index-reader")
        visible("Capítulo 1")
        tap("open-books")
        compose.choose("book-list", "book-1-samuel")
        compose.choose("chapter-grid", "chapter-13")
        visible("Capítulo 13")
        visible("Pe. Figueiredo (original)")
        capture("samuel")
        tap("open-editions")
        tap("edition-figueiredo")
        visible("Pe. Figueiredo (1950)")
        tap("open-books")
        tap("testament-new")
        compose.choose("book-list", "book-marcos")
        compose.choose("chapter-grid", "chapter-16")
        visible("Capítulo 16")
        compose.onNodeWithTag("chapter").performScrollToIndex(6)
        measure("mark-note") {
            compose.onNodeWithTag("verse-6", useUnmergedTree = true).performFirstLinkClick()
            compose.waitForTag("noteBody")
            visible("(3) ÊLE RESSURGIU")
        }
        capture("longa")
        parseSamples()
    }

    // Arquivos já lidos pela interface. Medir a interpretação isolada do acesso aos assets.
    private fun parseSamples() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        fun read(path: String) = assets.open(path).bufferedReader().use { it.readText() }
        val psalm = read("edicoes/figueiredo/salmos/118.json")
        val book = read("edicoes/figueiredo-original/genesis/index.json")
        val summaries = read("sumarios/figueiredo-original/genesis.json")
        for (i in 1..5) {
            fun parse(name: String, bytes: Int, count: () -> Int) {
                val start = SystemClock.elapsedRealtimeNanos()
                val items = count()
                val micros = (SystemClock.elapsedRealtimeNanos() - start) / 1_000
                check(items > 0)
                Log.i("ReaderExercise", "parse=$name-$i bytes=$bytes items=$items elapsed_us=$micros")
            }
            parse("psalm-118", psalm.toByteArray().size) { parseChapter(psalm).verses.size }
            parse("intro", book.toByteArray().size + summaries.toByteArray().size) {
                parseBookIndex(book, summaries).introduction.size
            }
        }
    }
}
