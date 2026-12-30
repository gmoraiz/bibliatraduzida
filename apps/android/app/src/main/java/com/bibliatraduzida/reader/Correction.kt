package com.bibliatraduzida.reader

import org.json.JSONObject

data class Note(
    val label: RichText,
    val text: RichText,
    val corrections: List<Correction> = emptyList(),
    val initialCorrection: Int? = null,
    val diagrams: List<NoteDiagram> = emptyList(),
)

/** Caminho nos assets e intervalo da descrição no corpo da nota, com fim exclusivo. */
data class NoteDiagram(val asset: String, val start: Int, val end: Int)

data class Correction(
    val suggestion: String,
    val image: String,
    val description: String,
    val location: String,
    val explanation: String,
    val sourceTitle: String,
    val sourceUrl: String,
    val pdf: String,
) {
    val marker = "[${suggestion.ifEmpty { "trecho apagado" }}]"
}

private fun mediaUrl(path: String) =
    if (path.startsWith("/edicoes/") || path.startsWith("/pdfs/"))
        "https://bibliatraduzida.com${publicPdfPath(path)}" else ""

private fun correction(data: JSONObject): Correction {
    val source = data.optJSONObject("fonte")
    val url = source?.optString("url").orEmpty()
    return Correction(
        suggestion = data.optString("sugestao"),
        image = mediaUrl(data.optString("imagem")),
        description = data.optString("descricao"),
        location = data.optString("local"),
        explanation = data.optString("explicacao"),
        sourceTitle = source?.optString("titulo").orEmpty(),
        sourceUrl = if (url.startsWith("https://") || url.startsWith("http://")) url else mediaUrl(url),
        pdf = mediaUrl(data.optString("pdf")),
    )
}

internal data class CorrectionTarget(val key: String, val index: Int, val marker: String)

internal fun parseNote(data: JSONObject): Note {
    val label = data.getString("rotulo")
    val text = data.getString("texto")
    val diagrams = if ("<img " in text) mutableListOf<NoteDiagram>() else null
    val items = data.optJSONArray("correcoes")
    val corrections = if (items == null) emptyList() else List(items.length()) { correction(items.getJSONObject(it)) }
    // Dentro do rodapé o próprio painel já identifica a nota. Consumir primeiro
    // os colchetes do rótulo e depois os do corpo, inclusive em caso de repetição.
    val targets = if (items == null) null else corrections.mapIndexedTo(mutableListOf()) { i, entry ->
        CorrectionTarget("", i, entry.marker)
    }
    return Note(
        parseText(label, targets = targets),
        parseText(text, targets = targets, diagrams = diagrams),
        corrections, diagrams = diagrams.orEmpty(),
    )
}

/** Só os links diretos levam uma posição após a chave editorial da nota. */
internal fun Map<String, Note>.resolveNote(target: String): Note? {
    val note = get(target.substringBefore(':')) ?: return null
    if (':' in target) {
        val index = target.substringAfter(':').toIntOrNull() ?: return null
        if (index !in note.corrections.indices) return null
        return note.copy(text = note.text.copy(calls = emptyList()), initialCorrection = index)
    }
    if (note.corrections.isEmpty()) return note

    // Quando um trecho está apenas no versículo, também é possível consultar
    // a evidência ao abrir o rodapé pela chamada impressa.
    val used = (note.label.calls + note.text.calls).mapNotNull { it.correctionIndex }
    val extra = note.corrections.indices.filterNot { it in used }
    if (extra.isEmpty()) return note
    val calls = note.text.calls.toMutableList()
    val body = buildString {
        append(note.text.text)
        for (i in extra) {
            if (isNotEmpty()) append(' ')
            val start = length
            append(note.corrections[i].marker)
            calls += NoteCall("", start, length, correctionIndex = i)
        }
    }
    return note.copy(text = note.text.copy(text = body, calls = calls))
}
