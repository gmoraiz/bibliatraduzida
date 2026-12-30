package com.bibliatraduzida.reader

import org.json.JSONArray
import org.json.JSONObject

data class Chapter(
    val number: Int,
    val summary: RichText,
    val verses: List<Verse>,
    val notes: Map<String, Note>,
    val titleNote: RichText = RichText(""),
    val bios: List<RichText> = emptyList(),
    val sourceLink: String? = null,
)

/** number e occurrence identificam a passagem. O número impresso pode repetir ou agrupar vários. */
data class Verse(
    val number: Int,
    val text: RichText,
    val occurrence: Int,
    val printedNumber: String = if (number == 0) "" else number.toString(),
    val heading: RichText = RichText(""),
    val margin: RichText = RichText(""),
    val section: String = "",
)

data class RichText(
    val text: String,
    val calls: List<NoteCall> = emptyList(),
    val italics: List<IntRange> = emptyList(),
    val bold: List<IntRange> = emptyList(),
    val superscript: List<IntRange> = emptyList(),
)

/** Posições no texto visível, em UTF-16, com fim exclusivo como em AnnotatedString. */
data class NoteCall(
    val key: String,
    val start: Int,
    val end: Int,
    val correctionIndex: Int? = null,
    val synthetic: Boolean = false,
) {
    val correction: Boolean get() = correctionIndex != null || key.endsWith(".png")

    // A chave da nota é estável. Os colchetes de uma mesma nota levam a detalhes distintos.
    val target: String get() = when {
        correctionIndex == null -> key
        key.isEmpty() -> correctionIndex.toString()
        else -> "$key:$correctionIndex"
    }
}

fun parseChapter(json: String): Chapter = ChapterParser(JSONObject(json)).parse()

internal class ChapterParser(private val source: JSONObject) {
    private val entries = source.optJSONObject("notas") ?: JSONObject()
    private val notes = entries.keys().asSequence().associateWith { key -> parseNote(entries.getJSONObject(key)) }
    private val numbered = mutableMapOf<String, Int>()

    // O índice recebe somente os cabeçalhos, com o mesmo tratamento das chamadas
    // e das correções que o leitor aplica ao capítulo completo.
    fun indexEntry(number: Int): IndexEntry {
        val section = source.optJSONObject("bis")
        val text = source.optString("sumario")
        val visible = if ('<' in text) tags.replace(text, "") else text
        return IndexEntry(
            number, passage(summary(source)),
            caps = visible.any { it.isUpperCase() } && visible.none { it.isLowerCase() },
            sectionTitle = if (section == null) emptyText else passage(sectionTitle(section)),
            sectionSummary = if (section == null) emptyText else passage(summary(section)),
            notes = notes,
        )
    }

    fun parse(onVerse: ((Verse, JSONObject) -> Unit)? = null): Chapter {
        val verses = mutableListOf<Verse>()
        val bios = mutableListOf<RichText>()
        val occurrences = mutableMapOf<Int, Int>()
        for (section in listOfNotNull(source, source.optJSONObject("bis"))) {
            // Como em readingVerses, a segunda seção continua a numeração lógica da primeira.
            val offset = verses.lastOrNull()?.number ?: 0
            val headings = mutableListOf<String>()
            val sectionName = if (section === source) "" else
                parseText(section.optString("titulo")).text.ifEmpty { "segunda parte" }
            if (section !== source) {
                sectionTitle(section).takeIf { it.isNotEmpty() }?.let { headings += it }
                summary(section).takeIf { it.isNotEmpty() }?.let { headings += it }
            }
            val items = section.getJSONArray("versiculos")
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                when (item.optString("tipo")) {
                    "bio" -> {
                        val title = item.getString("titulo")
                        bios += parseText("<strong>$title</strong>\n${item.getString("texto")}")
                    }
                    "estrofe" -> {
                        val title = item.getString("titulo")
                        val parts = listOf("<em>$title</em>", item.optString("texto")).filter { it.isNotEmpty() }
                        val ordered = if (item.optBoolean("chamadaAntes")) parts.reversed() else parts
                        headings += ordered.joinToString(" ")
                    }
                    else -> {
                        val original = item.getInt("n")
                        val number = offset + original
                        val occurrence = (occurrences[number] ?: 0) + 1
                        occurrences[number] = occurrence
                        val verse = verse(
                            item, number, item.getString("texto"), occurrence,
                            heading = if (headings.isEmpty()) emptyText else passage(headings.joinToString("\n")),
                            section = sectionName,
                        )
                        verses += verse
                        onVerse?.invoke(verse, item)
                        headings.clear()
                    }
                }
            }
            require(headings.isEmpty()) { "Estrofe sem versículo" }
        }
        require(verses.isNotEmpty()) { "Capítulo sem versículos" }
        val key = source.optString("tituloNota")
        val titleNote = if (key.isEmpty()) "" else {
            val sign = source.optString("tituloNotaSinal").ifEmpty { entries.getJSONObject(key).getString("rotulo") }
            call(key, sign)
        }
        val link = source.optString("link").takeIf { it.startsWith("https://") }
        return Chapter(source.getInt("num"), passage(summary(source)), verses, notes, passage(titleNote), bios, link)
    }

    // O recorte usa a mesma numeração de notas do capítulo completo, mas só
    // a marcação contida no intervalo escolhido participa da renderização.
    fun verse(
        item: JSONObject,
        number: Int,
        raw: String,
        occurrence: Int,
        heading: RichText = emptyText,
        section: String = "",
        includeEndnotes: Boolean = true,
    ): Verse {
        val original = item.getInt("n")
        val printed = item.opt("numeroImpresso")?.toString() ?: original.toString()
        val margin = item.optString("margem")
        // O texto e a anotação marginal consomem a mesma fila de correções.
        val remaining = if ('[' in margin) mutableListOf<CorrectionTarget>() else null
        val endnotes = if (includeEndnotes) endnotes(item, raw) else emptyMap()
        val text = passage(raw, item.optString("notaEditorial"), margin, remaining, endnotes)
        return Verse(
            number, text, occurrence,
            printedNumber = if (original == 0) "" else printed,
            heading = heading,
            margin = if (margin.isEmpty()) emptyText else parseText(margin, notes.keys, remaining),
            section = section,
        )
    }

    private fun call(key: String, sign: String) = """<sup data-nota="$key">$sign</sup>"""

    private fun sectionTitle(section: JSONObject): String {
        val title = section.optString("titulo")
        if (title.isEmpty()) return ""
        return if (section.optBoolean("tituloEmItalico")) "<em>$title</em>" else "<strong>$title</strong>"
    }

    private fun summary(section: JSONObject): String {
        val text = section.optString("sumario")
        val key = section.optString("sumarioNota")
        if (key.isEmpty() || """<sup data-nota="$key">""" in text) return text
        val sign = section.optString("sumarioNotaSinal").ifEmpty { "(*)" }
        return text + "<sup>" + call(key, sign) + "</sup>"
    }

    private fun endnotes(item: JSONObject, raw: String): Map<String, Int> {
        if (!item.has("nota") && !item.has("notas")) return emptyMap()
        return buildMap {
            for (field in listOf("nota", "notas")) {
                val values = when (val value = item.opt(field)) {
                    is JSONArray -> List(value.length()) { value.getString(it) }
                    is String -> listOf(value)
                    else -> continue
                }
                for (key in values.flatMap { it.split(',') }.map { it.trim() }) {
                    if (key.isEmpty()) continue
                    val n = numbered.getOrPut(key) { numbered.size + 1 }
                    if ("""<sup data-nota="$key">""" !in raw) {
                        require(key in notes) { "Nota ausente: $key" }
                        put(key, n)
                    }
                }
            }
        }
    }

    private fun passage(
        raw: String,
        direct: String = "",
        margin: String = "",
        remaining: MutableList<CorrectionTarget>? = null,
        endnotes: Map<String, Int> = emptyMap(),
    ): RichText {
        if (raw.isEmpty() && endnotes.isEmpty()) return emptyText
        if ('[' !in raw && remaining == null) return parseText(raw, notes.keys).withEndnotes(endnotes)
        val targets = remaining ?: mutableListOf()
        fun collect(key: String): List<Correction> {
            val items = notes[key]?.corrections.orEmpty()
            items.forEachIndexed { i, entry -> targets += CorrectionTarget(key, i, entry.marker) }
            return items
        }
        if (direct.isNotEmpty()) collect(direct)
        val clean = inlineCall.replace(raw) { match ->
            val (key, sign) = match.destructured
            val items = collect(key)
            // Ocultar a chamada editorial antiga só se cada ocorrência tiver seu próprio trecho.
            if (items.isNotEmpty() && (sign == "[ed.]" || sign == "(ed.)")) {
                var available = inlineCall.replace(raw, "") + margin
                for (entry in items) {
                    if (entry.marker !in available) return@replace match.value
                    available = available.replaceFirst(entry.marker, "")
                }
                ""
            } else match.value
        }
        for (key in endnotes.keys) collect(key)
        return parseText(clean, notes.keys, targets).withEndnotes(endnotes)
    }
}

// Os números acrescentados pelo leitor recebem links e sobrescrito, mas não fazem
// parte da citação compartilhada. Uma chamada explícita no JSON permanece intacta.
private fun RichText.withEndnotes(keys: Map<String, Int>): RichText {
    if (keys.isEmpty()) return this
    val links = calls.toMutableList()
    val raised = superscript.toMutableList()
    val body = buildString {
        append(text)
        for ((key, n) in keys) {
            val start = length
            append("[$n]")
            links += NoteCall(key, start, length, synthetic = true)
            raised += start until length
        }
    }
    return copy(text = body, calls = links, superscript = raised)
}

private val emptyText = RichText("")
private val inlineCall = Regex("""<sup data-nota="([\w-]+)">(.*?)</sup>""", RegexOption.DOT_MATCHES_ALL)
private val tags = Regex("""<[^>]+>""")
private val markup = Regex("""<[^>]*>|&(?:amp|lt|gt|nbsp);|\[[^\[\]<>]+\]""")
private val noteTag = Regex("""<sup data-nota="([\w-]+)">""")
private val introLink = Regex("""<a href="([#/][^"]+)"(?: [^>]*)?>""")
private val alt = Regex("alt=\"([^\"]+)\"")
private val diagramSource = Regex(" src=\"/(edicoes/[a-z0-9-]+/[a-z0-9-]+/[a-z0-9-]+[.]png)\"")
private data class OpenTag(val name: String, val start: Int, val key: String? = null)

internal fun parseText(
    source: String,
    noteKeys: Set<String> = emptySet(),
    targets: MutableList<CorrectionTarget>? = null,
    introduction: Boolean = false,
    diagrams: MutableList<NoteDiagram>? = null,
): RichText {
    if ('<' !in source && '&' !in source && targets.isNullOrEmpty()) return RichText(source)
    val text = StringBuilder()
    val stack = ArrayDeque<OpenTag>()
    val calls = mutableListOf<NoteCall>()
    val italics = mutableListOf<IntRange>()
    val bold = mutableListOf<IntRange>()
    val superscript = mutableListOf<IntRange>()
    var cursor = 0
    for (match in markup.findAll(source)) {
        text.append(source, cursor, match.range.first)
        cursor = match.range.last + 1
        val tag = match.value
        when {
            tag == "&amp;" -> text.append('&')
            tag == "&nbsp;" -> text.append('\u00a0')
            tag == "&lt;" -> text.append('<')
            tag == "&gt;" -> text.append('>')
            tag[0] == '[' -> {
                if (targets != null && stack.none { it.key != null }) {
                    val index = targets.indexOfFirst { it.marker == tag }
                    if (index >= 0) {
                        val target = targets.removeAt(index)
                        calls += NoteCall(target.key, text.length, text.length + tag.length, target.index)
                    }
                }
                text.append(tag)
            }
            // Na Vulgata, as vozes do Cântico e alguns títulos são texto literal.
            tag[1].isUpperCase() -> text.append(tag)
            tag == "<br>" || tag == "<br/>" || tag == "<br />" -> text.append('\n')
            tag.startsWith("<img ") -> {
                // A descrição continua no texto, inclusive quando a imagem não está no APK.
                val start = text.length
                text.append(requireNotNull(alt.find(tag)).groupValues[1])
                if (diagrams != null) diagramSource.find(tag)?.let {
                    diagrams += NoteDiagram(it.groupValues[1], start, text.length)
                }
            }
            tag.startsWith("</") -> {
                val open = stack.removeLastOrNull()
                require(open != null && open.name == tag.substring(2, tag.lastIndex)) {
                    "Fechamento inesperado: $tag"
                }
                val range = open.start until text.length
                when (open.name) {
                    "a" -> if (open.key != null) {
                        calls.add(NoteCall(open.key, open.start, text.length))
                    }
                    "em", "i" -> italics.add(range)
                    "span" -> if (!introduction) italics.add(range)
                    "strong", "b" -> bold.add(range)
                    "sup" -> if (open.key == null) {
                        if (!range.isEmpty()) superscript.add(range)
                    } else {
                        require(!range.isEmpty()) { "Chamada sem sinal" }
                        calls.add(NoteCall(open.key, open.start, text.length))
                    }
                }
            }
            tag == "<em>" || tag == "<i>" || tag == "<b>" || tag == "<strong>" || tag == "<sup>" ||
                (introduction && (tag == "<small>" || tag == "<span>")) ->
                stack.addLast(OpenTag(tag.substring(1, tag.lastIndex), text.length))
            tag == "<span class='prophetic'>" -> stack.addLast(OpenTag("span", text.length))
            tag.startsWith("<a href=") -> {
                val href = if (introduction) requireNotNull(introLink.matchEntire(tag)) { "Link inválido: $tag" }
                    .groupValues[1] else null
                stack.addLast(OpenTag("a", text.length, href?.let(::publicPdfPath)))
            }
            else -> {
                val key = noteTag.matchEntire(tag)?.groupValues?.get(1)
                require(key != null) { "Marcação não suportada: $tag" }
                require(key in noteKeys) { "Nota ausente: $key" }
                require(stack.none { it.key != null }) { "Chamada dentro de outra: $key" }
                stack.addLast(OpenTag("sup", text.length, key))
            }
        }
    }
    require(stack.isEmpty()) { "Marcação sem fechamento: ${stack.last().name}" }
    text.append(source, cursor, source.length)
    return RichText(text.toString(), calls, italics, bold, superscript)
}
