package com.bibliatraduzida.reader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class ReaderComparisonTest {
    private suspend fun ReaderViewModel.loaded(): ReaderState {
        // Esperar também pelas prévias e pelo cancelamento de leituras concorrentes.
        withTimeout(15_000) { viewModelScope.coroutineContext.job.children.toList().joinAll() }
        return state.value
    }

    @Test
    fun linksSelectionChangesAndResumeUseOnlyTheLatestPassage() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        withContext(Dispatchers.Main) {
            val reader = ReaderViewModel(app, SavedStateHandle())
            val anchor = VerseAnchor(100, 1)
            reader.openLink("https://bibliatraduzida.com/figueiredo/salmos/118/?compare=all&v=100")
            val initial = reader.loaded()
            val grid = requireNotNull(initial.comparison)
            assertEquals(4, grid.chapters.size)
            assertEquals(anchor, initial.marked)

            // Duas mudanças antes de a primeira grade voltar à interface.
            reader.compare(listOf("douay-rheims"), anchor)
            reader.compare(listOf("vulgata", "douay-rheims"), anchor)
            val selected = reader.loaded()
            assertEquals(listOf("figueiredo", "vulgata", "douay-rheims"),
                selected.comparison?.editions?.map { it.id })
            assertSame(grid.chapters["douay-rheims"], selected.comparison?.chapters?.get("douay-rheims"))
            assertEquals(anchor, selected.marked)

            val latin = selected.location.copy(editionId = "vulgata")
            reader.navigate(latin, anchor)
            val switched = reader.loaded()
            assertEquals(listOf("douay-rheims"), switched.compared)
            assertSame(selected.pages[latin], switched.pages[latin])
            assertEquals(anchor, switched.anchor)
            assertNull(switched.marked)
            val position = ReadingPosition(latin, 100, 30, -22f, anchor, compared = switched.compared)
            reader.savePosition(position)
            reader.savePosition(position.copy(compared = emptyList(), offset = 0))
            val resumed = ReaderViewModel(app, SavedStateHandle())
            assertEquals(listOf("vulgata", "douay-rheims"), resumed.loaded().comparison?.editions?.map { it.id })
            assertEquals(position, resumed.saved)

            resumed.navigate(latin.copy(number = 119), null)
            resumed.openLink("https://bibliatraduzida.com/figueiredo/genesis/1/")
            val single = resumed.loaded()
            assertEquals(Location("figueiredo", "genesis", 1), single.location)
            assertNull(single.comparison)
            assertEquals(setOf(single.location, single.location.copy(number = 2)), single.pages.keys)

            val gap = VerseAnchor(20, 1)
            reader.openLink("https://bibliatraduzida.com/figueiredo-original/deuteronomio/21/?compare=figueiredo&v=20")
            assertEquals(gap, reader.loaded().marked)
            reader.compare(emptyList(), gap)
            val original = reader.loaded()
            assertNull(original.marked)
            assertEquals(gap, original.anchor)
            val chapter = original.pages.getValue(original.location)
            assertEquals(21, chapter.verses[gap.listIndex(chapter) - 1].number)
        }
    }
}
