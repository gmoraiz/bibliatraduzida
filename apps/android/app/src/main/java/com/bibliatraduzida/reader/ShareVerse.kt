package com.bibliatraduzida.reader

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.bibliatraduzida.R

internal fun textIntent(editionName: String, message: String) = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_TITLE, editionName)
    putExtra(Intent.EXTRA_TEXT, message)
}

internal fun Context.copyPassage(label: String, value: String) {
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(label, value))
    if (android.os.Build.VERSION.SDK_INT < 33) {
        Toast.makeText(this, R.string.share_copied, Toast.LENGTH_SHORT).show()
    }
}

internal fun Context.shareText(title: String, message: String, source: String) {
    try {
        startActivity(Intent.createChooser(textIntent(title, message), null))
        Usage.success("compartilhar", source, "abrir_seletor")
    } catch (_: ActivityNotFoundException) {
        copyPassage(title, message)
        Usage.success("compartilhar", source, "copiar")
    }
}
