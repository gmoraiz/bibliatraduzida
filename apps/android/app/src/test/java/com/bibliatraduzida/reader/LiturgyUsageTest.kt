package com.bibliatraduzida.reader

import org.junit.Assert.assertEquals
import org.junit.Test

class LiturgyUsageTest {
    private val events = mutableListOf<String>()
    private val seen = arrayListOf<String>()
    private fun tracker() = LiturgyUsage(listOf("1ª leitura", "Salmo responsorial", "Evangelho"), seen) {
        feature, step, origin -> events += "$feature $step $origin"
    }

    @Test fun distinguishClicksAndVisibleLinesAcrossRotation() {
        tracker().apply {
            action(1, "selecionar", "abas")
            action(2, "selecionar", "lista")
            visible(2, 0, 8, true)
            visible(2, 8, 8, false)
            visible(2, 8, 8, true)
        }
        tracker().visible(2, 8, 8, true)
        assertEquals(listOf("salmo selecionar abas", "evangelho selecionar lista",
            "evangelho exibida liturgia", "evangelho fim_visivel liturgia"), events)
    }

    @Test fun gesturesAndMidpointAreCountedOnlyOncePerSection() {
        val usage = tracker()
        repeat(4) {
            usage.scroll(0, 0f)
            usage.scroll(0, -4f)
            usage.visible(0, 3, 5, true)
            usage.scroll(0, 1f)
        }
        assertEquals(listOf("primeira_leitura rolar_baixo gesto", "primeira_leitura exibida liturgia",
            "primeira_leitura metade_visivel liturgia", "primeira_leitura rolar_cima gesto"), events)
        assertEquals("segunda_leitura", sectionName("2ª leitura"))
        assertEquals("outra_leitura", sectionName("título privado"))
    }
}
