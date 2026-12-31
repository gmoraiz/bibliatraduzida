package com.bibliatraduzida.reader

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.bibliatraduzida.BuildConfig
import com.bibliatraduzida.R
import java.io.IOException
import java.net.URL
import java.nio.charset.CharacterCodingException
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal enum class TextAction { CHECK, INSTALL, REMOVE }

// Uma resposta HTTP, uma interrupção do transporte e uma falha de gravação
// exigem orientações diferentes, mesmo que todas possam chegar como IOException.
internal class TextDownloadFailure(val httpCode: Int? = null, cause: IOException? = null) : Exception(cause)

internal fun updateError(action: TextAction, failure: Exception, hasNetwork: () -> Boolean): Int = when {
    failure is TextDownloadFailure -> when (failure.httpCode) {
        404, 410 -> if (action == TextAction.CHECK) R.string.text_no_catalog else R.string.text_missing_book
        null -> if (hasNetwork()) R.string.text_unreachable else R.string.text_offline
        else -> R.string.text_service_error
    }
    failure is UpgradeRequired -> R.string.text_upgrade
    failure is NoSpace || failure.message?.contains("ENOSPC") == true -> R.string.text_space
    failure is CharacterCodingException -> R.string.text_invalid
    failure is IOException || failure is android.system.ErrnoException ->
        if (action == TextAction.REMOVE) R.string.text_remove_error else R.string.text_storage_error
    else -> R.string.text_invalid
}

internal data class TextProgress(
    val status: TextStatus? = null, val action: TextAction? = null,
    val completed: Int = 0, val total: Int = 0, val error: Int? = null,
    val paused: Boolean = false, val checkedNow: Boolean = false,
)

internal object TextUpdates {
    private const val WORK = "textos"
    val progress = MutableStateFlow(TextProgress())
    val lock = Mutex()
    private var instance: TextStore? = null

    @Synchronized
    fun store(context: Context): TextStore {
        instance?.let { return it }
        fun asset(path: String) = context.assets.open(path).bufferedReader().use { it.readText() }
        return TextStore(context.noBackupFilesDir.resolve(WORK), asset("revisao.json"),
            asset("navegacao.json"), BuildConfig.VERSION_CODE,
            replace = { from, to -> android.system.Os.rename(from.path, to.path) }).also {
            instance = it
            progress.value = TextProgress(it.status())
        }
    }

    fun start(context: Context, action: TextAction) {
        val request = OneTimeWorkRequestBuilder<TextWorker>()
            .setInputData(workDataOf("action" to action.name)).build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK, ExistingWorkPolicy.KEEP, request)
    }

    fun pause(context: Context) {
        Usage.action("atualizacoes", "pausar", "painel")
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
    }

    // Uma mensagem de conexão descreve a tentativa que acabou de acontecer.
    // Não reapresentá-la como diagnóstico ao reabrir o painel em outra rede.
    fun dismissResult() {
        progress.update {
            if (it.action == null && it.error != R.string.text_missing_book)
                it.copy(error = null, checkedNow = false)
            else it
        }
    }
}

class TextWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private fun download(path: String, limit: Int, checkpoint: () -> Unit): ByteArray = try {
        val request = URL("https://bibliatraduzida.com$path").openConnection() as HttpsURLConnection
        try {
            request.instanceFollowRedirects = false
            request.connectTimeout = 15000
            request.readTimeout = 15000
            request.useCaches = false
            request.setRequestProperty("Accept-Encoding", "identity")
            val code = request.responseCode
            if (code != 200) throw TextDownloadFailure(code)
            request.inputStream.use { it.bounded(limit, checkpoint) }
        } finally {
            request.disconnect()
        }
    } catch (failure: IOException) {
        checkpoint()
        throw TextDownloadFailure(cause = failure)
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val job = coroutineContext
        val checkpoint = { job.ensureActive() }
        val action = TextAction.valueOf(requireNotNull(inputData.getString("action")))
        TextUpdates.lock.withLock {
            val store = TextUpdates.store(applicationContext)
            val flow = TextUpdates.progress
            val initial = store.status()
            val step = when (action) {
                TextAction.CHECK -> "verificar"
                TextAction.INSTALL -> if (initial.validated.isEmpty()) "atualizar" else "retomar"
                TextAction.REMOVE -> "remover"
            }
            Usage.action("atualizacoes", step, "painel")
            flow.value = TextProgress(initial, action, initial.validated.size, initial.changes.size)
            var error: Int? = null
            var cancelled = false
            try {
                when (action) {
                    TextAction.CHECK -> {
                        val raw = download("/textos.json", 2_000_000, checkpoint)
                        checkpoint()
                        store.checkForUpdates(raw.decodeToString(throwOnInvalidSequence = true))
                    }
                    TextAction.INSTALL -> store.install(
                        { download(it.url, it.size, checkpoint) },
                        { done, total -> flow.value = flow.value.copy(completed = done, total = total) },
                        checkpoint,
                    )
                    TextAction.REMOVE -> store.remove()
                }
                Usage.success("atualizacoes", step)
                Result.success()
            } catch (stop: CancellationException) {
                cancelled = true
                throw stop
            } catch (failure: Exception) {
                error = updateError(action, failure) { applicationContext.hasNetwork() }
                Usage.error("atualizacoes", step, when (error) {
                    R.string.text_offline -> "sem_rede"
                    R.string.text_space -> "sem_espaco"
                    R.string.text_no_catalog, R.string.text_missing_book -> "indisponivel"
                    else -> "falha"
                })
                Result.failure()
            } finally {
                val status = store.status()
                flow.value = TextProgress(status, error = error,
                    paused = cancelled && action == TextAction.INSTALL && status.pending != null,
                    checkedNow = action == TextAction.CHECK && !cancelled && error == null)
            }
        }
    }
}
