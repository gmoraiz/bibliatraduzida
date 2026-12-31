package com.bibliatraduzida.reader

import com.bibliatraduzida.Estatisticas

// Nunca enviar títulos livres, datas, referências ou o número do versículo.
internal fun sectionName(title: String) = when (title) {
    "1ª leitura" -> "primeira_leitura"
    "2ª leitura" -> "segunda_leitura"
    "Salmo responsorial", "Salmo" -> "salmo"
    "Cântico" -> "cantico"
    "Evangelho" -> "evangelho"
    "Epístola" -> "epistola"
    else -> "outra_leitura"
}

internal class LiturgyUsage(
    titles: List<String>,
    private val seen: ArrayList<String>,
    private val emit: (String, String, String) -> Unit = { resource, step, source ->
        Estatisticas.registrar("liturgia_secao", resource, step, source)
    },
) {
    private val names = titles.map(::sectionName)

    fun action(index: Int, step: String, source: String) {
        names.getOrNull(index)?.let { emit(it, step, source) }
    }

    private fun once(index: Int, step: String, source: String) {
        val key = "$index/$step"
        if (key in seen) return
        seen.add(key)
        action(index, step, source)
    }

    fun scroll(index: Int, consumedY: Float) {
        if (consumedY != 0f) once(index, if (consumedY < 0f) "rolar_baixo" else "rolar_cima", "gesto")
    }

    // Posição no texto exibido, não uma conclusão de leitura. Um salto direto
    // ao fim não deve registrar como vistos os blocos que ficaram para trás.
    fun visible(index: Int, line: Int, total: Int, bottomVisible: Boolean) {
        if (line !in 1..total) return
        once(index, "exibida", "liturgia")
        if (bottomVisible && total > 1 && line == (total + 1) / 2) once(index, "metade_visivel", "liturgia")
        if (bottomVisible && line == total) once(index, "fim_visivel", "liturgia")
    }
}
