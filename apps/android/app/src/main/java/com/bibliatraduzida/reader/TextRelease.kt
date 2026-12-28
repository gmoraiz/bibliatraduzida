package com.bibliatraduzida.reader

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import org.json.JSONObject

internal class UpgradeRequired : Exception()
internal class NoSpace : IOException()

internal data class TextPackage(
    val id: String, val book: Book, val editionName: String, val revision: String,
    val url: String, val size: Int, val storage: Int, val sha256: String,
)

internal data class TextRelease(
    val revision: Long, val navigation: String, val books: Map<String, TextPackage>,
    val source: String,
)

private val hashPattern = Regex("[0-9a-f]{64}")
private val identifier = Regex("[a-z0-9-]{1,80}")

internal fun parseRelease(raw: String, app: Int): TextRelease {
    val data = JSONObject(raw)
    if (data.getInt("schema") != 1 || data.getInt("minApp") > app) throw UpgradeRequired()
    val revision = data.getLong("revision")
    require(revision > 0)
    val navigation = data.getJSONArray("navigation").toString()
    val catalog = parseNavigation(navigation)
    val entries = data.getJSONObject("books")
    val books = linkedMapOf<String, TextPackage>()
    require(catalog.isNotEmpty() && catalog.distinctBy { it.id }.size == catalog.size)
    for (edition in catalog) {
        require(identifier.matches(edition.id) && edition.books.isNotEmpty())
        for (book in edition.books) {
            val id = "${edition.id}/${book.id}"
            require(identifier.matches(book.id) && id !in books)
            require(book.chapters.isNotEmpty() && book.chapters.all { it > 0 } &&
                book.chapters.distinct().size == book.chapters.size)
            val entry = entries.getJSONObject(id)
            val hash = entry.getString("sha256")
            val content = entry.getString("revision")
            require(hashPattern.matches(hash) && hashPattern.matches(content))
            val url = "/pacotes/${id.replace('/', '-')}.${hash.take(24)}.bin"
            require(entry.getString("url") == url)
            val size = entry.getInt("size")
            val storage = entry.getInt("storage")
            require(size in 1..2_000_000 && storage in 1..4_000_000)
            books[id] = TextPackage(id, book, edition.name,
                content, url, size, storage, hash)
        }
    }
    require(entries.length() == books.size && books.values.sumOf { it.storage.toLong() } <= 100_000_000)
    return TextRelease(revision, navigation, books, raw)
}

internal fun InputStream.bounded(limit: Int, checkpoint: () -> Unit = {}): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(16384)
    while (true) {
        checkpoint()
        val count = read(buffer)
        if (count < 0) return out.toByteArray()
        require(out.size() + count <= limit)
        out.write(buffer, 0, count)
    }
}

private fun ByteArray.hex() = joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }

// O índice mantém apenas os cabeçalhos e as notas que eles abrem.
private fun summary(chapter: JSONObject): JSONObject {
    val keys = mutableSetOf<String>()
    fun heading(source: JSONObject): JSONObject {
        val result = JSONObject()
        for (name in listOf("sumario", "sumarioNota", "sumarioNotaSinal")) {
            source.optString(name).takeIf { it.isNotEmpty() }?.let { result.put(name, it) }
        }
        result.optString("sumarioNota").takeIf { it.isNotEmpty() }?.let(keys::add)
        Regex("""<sup data-nota="([\w-]+)">""").findAll(result.optString("sumario"))
            .forEach { keys.add(it.groupValues[1]) }
        return result
    }
    val result = heading(chapter)
    chapter.optJSONObject("bis")?.let {
        val section = heading(it).put("titulo", it.opt("titulo"))
            .put("tituloEmItalico", it.opt("tituloEmItalico"))
        if (section.length() > 0) result.put("bis", section)
    }
    if (keys.isNotEmpty()) {
        val notes = JSONObject()
        for (key in keys) notes.put(key, chapter.getJSONObject("notas").get(key))
        result.put("notas", notes)
    }
    return result
}

internal fun TextPackage.unpack(bytes: ByteArray, temp: File, checkpoint: () -> Unit) {
    val digest = MessageDigest.getInstance("SHA-256")
    require(bytes.size == size && digest.digest(bytes).hex() == sha256)
    val files = try {
        GZIPInputStream(bytes.inputStream()).use {
            JSONObject(it.bounded(storage * 2 + 65536, checkpoint).decodeToString(throwOnInvalidSequence = true))
        }
    } catch (e: IOException) {
        throw IllegalArgumentException(e)
    }
    require(files.length() == book.chapters.size + 1)
    var total = 0
    fun extract(name: String): String {
        checkpoint()
        val text = files.get("/edicoes/$id/$name.json") as String
        total += text.toByteArray().size
        require(total <= storage)
        digest.update(text.replace("\r\n", "\n").toByteArray())
        digest.update(0.toByte())
        temp.resolve("$name.json").writeText(text)
        return text
    }
    val index = extract("index")
    val metadata = JSONObject(index)
    require(metadata.getString("id") == book.id && metadata.getString("titulo") == book.title)
    val summaries = JSONObject()
    for (number in book.chapters) {
        val text = extract(number.toString())
        require(parseChapter(text).number == number)
        val entry = summary(JSONObject(text))
        if (entry.length() > 0) summaries.put(number.toString(), entry)
    }
    require(total == storage && digest.digest().hex() == revision)
    val headings = summaries.toString()
    require(parseBookIndex(index, headings).entries.map { it.number } == book.chapters)
    temp.resolve("sumarios.json").writeText(headings)
}
