package com.bibliatraduzida.reader

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import com.bibliatraduzida.R
import java.security.MessageDigest
import java.util.HexFormat
import java.util.zip.GZIPOutputStream
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TextStoreTest {
    @get:Rule val temp = TemporaryFolder()
    private val assets = File(requireNotNull(System.getProperty("reader.assets")))
    private fun asset(path: String) = assets.resolve(path).readText()
    private val base = JSONObject(asset("revisao.json"))
    private val navigation = asset("navegacao.json")
    private val id = "figueiredo/genesis"
    private val path = "edicoes/$id/1.json"
    private val version = base.getLong("revision") + 1
    private fun store(space: Long = Long.MAX_VALUE) =
        TextStore(temp.root, base.toString(), navigation, 9, replace = { from, to ->
            java.nio.file.Files.move(from.toPath(), to.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE)
        }) { space }

    private fun hash(bytes: ByteArray) = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))

    @Test fun validatePublishedPackages() {
        val directory = System.getenv("ANDROID_TEXT_PACKAGES")
        org.junit.Assume.assumeNotNull(directory)
        val output = File(requireNotNull(directory))
        val release = parseRelease(output.resolve("textos.json").readText(), 9)
        assertEquals(base.getJSONObject("books").length(), release.books.size)
        for (pack in release.books.values) {
            assertEquals(pack.id, base.getJSONObject("books").getString(pack.id), pack.revision)
            val folder = temp.newFolder()
            pack.unpack(output.resolve(pack.url.removePrefix("/")).readBytes(), folder) {}
            val index = asset("edicoes/${pack.id}/index.json")
            assertEquals(pack.id, parseBookIndex(index, asset("sumarios/${pack.id}.json")),
                parseBookIndex(index, folder.resolve("sumarios.json").readText()))
        }
    }

    // Uma cópia de Gênesis com alterações no sumário, versículo e nota.
    private fun fixture(): Pair<String, ByteArray> {
        val catalog = JSONArray(navigation)
        val entries = JSONObject()
        val files = JSONObject()
        val content = ByteArrayOutputStream()
        var size = 0
        for (edition in parseNavigation(navigation)) for (book in edition.books) {
            val key = "${edition.id}/${book.id}"
            val revision = base.getJSONObject("books").getString(key)
            entries.put(key, JSONObject().put("revision", revision).put("sha256", revision)
                .put("url", "/pacotes/${key.replace('/', '-')}.${revision.take(24)}.bin").put("size", 1).put("storage", 1))
            if (key != id) continue
            for (name in listOf("index") + book.chapters.map(Int::toString)) {
                val file = "edicoes/$id/$name.json"
                val text = if (file != path) asset(file) else asset(file)
                    .replace("Criação do céu", "TESTE Criação do céu")
                    .replace("criou Deus", "TESTE criou Deus")
                    .replace("NO PRINCÍPIO", "TESTE NO PRINCÍPIO")
                files.put("/$file", text)
                size += text.toByteArray().size
                content.write(text.replace("\r\n", "\n").toByteArray())
                content.write(0)
            }
        }
        val bytes = ByteArrayOutputStream().apply {
            GZIPOutputStream(this).use { it.write(files.toString().toByteArray()) }
        }.toByteArray()
        val sha = hash(bytes)
        entries.getJSONObject(id).put("revision", hash(content.toByteArray())).put("sha256", sha)
            .put("size", bytes.size).put("storage", size).put("url", "/pacotes/figueiredo-genesis.${sha.take(24)}.bin")
        return JSONObject().put("schema", 1).put("minApp", 9).put("revision", version)
            .put("books", entries).put("navigation", catalog).toString() to bytes
    }

    @Test fun interruptResumeReadOfflineAndRemove() {
        val (raw, bytes) = fixture()
        val requests = mutableListOf<String>()
        fun fetch(pack: TextPackage): ByteArray { requests += pack.id; return bytes }
        var disk = store()
        assertEquals(0L, disk.status().checked)
        disk.checkForUpdates(raw)
        assertTrue(disk.status().checked > 0)
        assertEquals(listOf(id), disk.status().changes.map { it.id })
        assertThrows(InterruptedException::class.java) {
            disk.install(::fetch, { _, _ -> }) {
                if (temp.root.resolve("parcial/1.json").exists()) throw InterruptedException()
            }
        }
        disk = store()
        assertFalse(disk.snapshot().updated)
        assertThrows(InterruptedException::class.java) {
            disk.install(::fetch, { done, total -> if (done == total) throw InterruptedException() }, {})
        }
        disk = store()
        assertFalse(disk.snapshot().updated)
        assertEquals(1, disk.status().validated.size)
        disk.install(::fetch, { _, _ -> }, {})
        assertEquals(listOf(id, id), requests)
        disk = store()
        val active = disk.snapshot()
        assertEquals(version, active.revision)
        val chapter = parseChapter(active.read(path, ::asset))
        assertTrue(chapter.verses.first().text.text.contains("TESTE"))
        assertTrue(active.read(path, ::asset).contains("TESTE NO PRINCÍPIO"))
        val index = parseBookIndex(active.read("edicoes/$id/index.json", ::asset),
            active.read("sumarios/$id.json", ::asset))
        assertEquals(chapter.summary.text, index.entries.first().summary.text)
        assertTrue(chapter.summary.text.startsWith("TESTE"))
        assertEquals(1, active.overrides.size)
        disk.checkForUpdates(raw)
        assertNull(disk.status().pending)
        assertTrue(store().snapshot().updated)
        base.put("revision", version)
        assertFalse(store().snapshot().updated)
        base.put("revision", version - 1)
        disk.checkForUpdates(raw)
        disk.install(::fetch, { _, _ -> }, {})
        val checked = disk.status().checked
        val openPassage = disk.snapshot()
        disk.remove()
        assertEquals(asset(path), disk.snapshot().read(path, ::asset))
        assertTrue(openPassage.read(path, ::asset).contains("TESTE"))
        disk.cleanUnused()
        assertFalse(openPassage.overrides.getValue(id).exists())
        assertEquals(checked, store().status().checked)
        assertEquals(asset(path), store().snapshot().read(path, ::asset))
    }

    @Test fun failuresKeepInstalledEdition() {
        val (raw, bytes) = fixture()
        val disk = store()
        disk.checkForUpdates(raw)
        val lastSuccess = disk.status().checked
        assertThrows(NoSpace::class.java) {
            store(0).install({ error("sem espaço") }, { _, _ -> }, {})
        }
        assertThrows(IllegalArgumentException::class.java) {
            disk.install({ bytes.copyOf(bytes.size - 1) }, { _, _ -> }, {})
        }
        assertThrows(UpgradeRequired::class.java) {
            disk.checkForUpdates(JSONObject(raw).put("minApp", 10).toString())
        }
        assertThrows(UpgradeRequired::class.java) {
            disk.checkForUpdates(raw.replace("vulgata", "nova-edicao"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            disk.checkForUpdates(raw.replace("figueiredo-genesis.", "../"))
        }
        assertFalse(store().snapshot().updated)
        assertEquals(lastSuccess, store().status().checked)
    }

    @Test fun distinguishesUnavailableCatalogFromNetworkAndStorageErrors() {
        fun failure(exception: Exception, action: TextAction = TextAction.CHECK, online: Boolean = true) =
            updateError(action, exception) { online }
        assertEquals(R.string.text_no_catalog, failure(TextDownloadFailure(404)))
        assertEquals(R.string.text_missing_book, failure(TextDownloadFailure(404), TextAction.INSTALL))
        assertEquals(R.string.text_service_error, failure(TextDownloadFailure(503)))
        assertEquals(R.string.text_offline, failure(TextDownloadFailure(), online = false))
        assertEquals(R.string.text_unreachable, failure(TextDownloadFailure()))
        assertEquals(R.string.text_storage_error, failure(IOException(), online = false))
        assertEquals(R.string.text_remove_error, failure(IOException(), TextAction.REMOVE))
        assertEquals(R.string.text_space, failure(NoSpace()))
        assertEquals(R.string.text_invalid, failure(IllegalArgumentException()))
        assertEquals(R.string.text_upgrade, failure(UpgradeRequired()))
    }
}
