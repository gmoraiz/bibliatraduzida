package com.bibliatraduzida.reader

import java.io.File
import java.io.IOException
import org.json.JSONObject

internal data class TextSnapshot(
    val revision: Long, val navigation: String, val overrides: Map<String, File>,
    val updated: Boolean,
) {
    fun read(path: String, asset: (String) -> String): String {
        if (path == "navegacao.json") return navigation
        val summary = path.startsWith("sumarios/")
        val id = if (summary) path.removePrefix("sumarios/").removeSuffix(".json")
            else path.removePrefix("edicoes/").substringBeforeLast('/')
        val directory = overrides[id] ?: return asset(path)
        return directory.resolve(if (summary) "sumarios.json" else path.substringAfterLast('/')).readText()
    }
}

internal data class TextStatus(
    val installed: TextSnapshot, val pending: TextRelease?, val checked: Long,
    val changes: List<TextPackage>, val validated: Set<String>,
) {
    val remaining = changes.filterNot { it.revision in validated }
}

// Um único escritor. O leitor conserva sua fotografia até recarregar a passagem.
internal class TextStore(
    private val root: File, baseJson: String, private val navigation: String, private val app: Int,
    private val replace: (File, File) -> Unit,
    private val free: () -> Long = { root.usableSpace },
) {
    private fun File.replaceContents(text: String) {
        val temp = File(parentFile, "$name.tmp")
        temp.outputStream().use { it.write(text.toByteArray()); it.fd.sync() }
        replace(temp, this)
    }

    private val base = JSONObject(baseJson)
    private val hashes = base.getJSONObject("books")
    private val baseline = TextSnapshot(base.getLong("revision"), navigation, emptyMap(), false)
    private val editionIds = hashes.keys().asSequence().map { it.substringBefore('/') }.toSet()
    private val active = root.resolve("ativa")
    private val pending = root.resolve("pendente")
    private val checked = root.resolve("consulta")
    private val staging = root.resolve("parcial")
    private fun TextPackage.directory() = root.resolve(revision)
    private fun TextPackage.bundled() = hashes.optString(id) == revision
    private fun compatibleRelease(raw: String): TextRelease {
        val release = parseRelease(raw, app)
        // O índice de cada edição possui uma apresentação nativa no APK.
        if (release.books.keys.any { it.substringBefore('/') !in editionIds }) throw UpgradeRequired()
        return release
    }

    private fun File.release() = if (!isFile) null else runCatching {
        compatibleRelease(readText()).takeIf { it.revision > baseline.revision }
    }.getOrNull()

    init {
        if (!root.isDirectory && !root.mkdirs()) throw IOException()
        cleanUnused()
    }

    fun cleanUnused() {
        val keep = mutableSetOf<String>()
        for (file in listOf(active, pending)) {
            val release = file.release()
            val changed = release?.books?.values?.filterNot { it.bundled() }
            if (changed == null || (file == active && changed.any { !it.directory().isDirectory })) {
                file.delete()
            } else keep.addAll(changed.map { it.revision })
        }
        root.listFiles()?.filter { it.isDirectory && it.name !in keep }?.forEach { it.deleteRecursively() }
    }

    fun snapshot(): TextSnapshot {
        val release = active.release() ?: return baseline
        val overrides = release.books.filterValues { !it.bundled() }.mapValues { it.value.directory() }
        return TextSnapshot(release.revision, release.navigation, overrides, true)
    }

    fun status(): TextStatus {
        val installed = snapshot()
        val next = pending.release()?.takeIf { it.revision > installed.revision }
        val changes = next?.books?.values.orEmpty().filter {
            !it.bundled() && installed.overrides[it.id] != it.directory()
        }
        return TextStatus(installed, next, checked.lastModified(), changes,
            changes.filter { it.directory().isDirectory }.map { it.revision }.toSet())
    }

    fun checkForUpdates(raw: String) {
        val next = compatibleRelease(raw)
        val installed = snapshot()
        val current = parseNavigation(installed.navigation)
        for (edition in current) for (book in edition.books) {
            val id = "${edition.id}/${book.id}"
            val pack = next.books[id] ?: continue
            if ((installed.overrides[id]?.name ?: hashes.optString(id)) == pack.revision) {
                require(pack.book.chapters == book.chapters && pack.book.title == book.title)
            }
        }
        val same = parseNavigation(next.navigation) == current &&
            next.books.values.all { (installed.overrides[it.id]?.name ?: hashes.optString(it.id)) == it.revision }
        if (!same && next.revision > installed.revision) pending.replaceContents(raw)
        else if (pending.exists() && !pending.delete()) throw IOException()
        checked.replaceContents(next.revision.toString())
    }

    fun install(
        fetch: (TextPackage) -> ByteArray,
        progress: (Int, Int) -> Unit,
        checkpoint: () -> Unit,
    ) {
        val state = status()
        val next = state.pending ?: return
        val total = state.changes.size
        var completed = total - state.remaining.size
        progress(completed, total)
        for (pack in state.remaining) {
            checkpoint()
            if (!staging.deleteRecursively() || !staging.mkdir()) throw IOException()
            if (free() < pack.storage * 2L + 1_048_576) throw NoSpace()
            pack.unpack(fetch(pack), staging, checkpoint)
            checkpoint()
            if (!staging.renameTo(pack.directory())) throw IOException()
            progress(++completed, total)
        }
        checkpoint()
        active.replaceContents(next.source)
        pending.delete()
    }

    fun remove() {
        if (pending.exists() && !pending.delete()) throw IOException()
        // A referência muda primeiro. A passagem aberta pode ainda usar os arquivos
        // até o leitor aplicar a base do APK ou o processo ser reiniciado.
        if (active.exists()) {
            if (!active.delete()) throw IOException()
        } else cleanUnused()
    }
}
