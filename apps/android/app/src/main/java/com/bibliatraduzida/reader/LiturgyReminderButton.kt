package com.bibliatraduzida.reader

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bibliatraduzida.R
import java.util.Locale

@Composable
internal fun LiturgyReminderButton() {
    var open by rememberSaveable { mutableStateOf(false) }
    IconButton({ open = true }, Modifier.testTag("liturgy-reminder").featureView("lembrete", "liturgia")) {
        Icon(painterResource(R.drawable.ic_reminder), stringResource(R.string.reminder_title),
            tint = MaterialTheme.colorScheme.primary)
    }
    if (open) ReminderSettings { open = false }
}

@Composable
private fun ReminderSettings(close: () -> Unit) {
    PanelView("lembrete", "liturgia")
    val context = LocalContext.current
    val reminder = remember(context) { LiturgyReminder(context) }
    var enabled by remember { mutableStateOf(reminder.enabled) }
    var minutes by remember { mutableIntStateOf(reminder.minutes) }
    var allowed by remember { mutableStateOf(reminder.allowed()) }
    var denied by rememberSaveable { mutableStateOf(false) }
    var choosing by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(context) {
        allowed = reminder.allowed()
        onPauseOrDispose { }
    }
    fun save(active: Boolean, time: Int) {
        reminder.save(active, time)
        Usage.action("lembrete", when {
            active == enabled -> "alterar_horario"
            active -> "ativar"
            else -> "desativar"
        }, "liturgia")
        enabled = active
        minutes = time
        allowed = reminder.allowed()
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        if (!granted) Usage.error("lembrete", "liturgia", "sem_permissao")
        if (granted) save(true, minutes)
    }
    if (choosing) DisposableEffect(context) {
        val picker = TimePickerDialog(context, { _, hour, minute -> save(enabled, hour * 60 + minute) },
            minutes / 60, minutes % 60, true)
        picker.setOnDismissListener { choosing = false }
        picker.show()
        onDispose { picker.setOnDismissListener(null); picker.dismiss() }
    }
    AlertDialog(
        onDismissRequest = close,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.reminder_title), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.reminder_hint))
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).testTag("reminder-switch")
                    .toggleable(enabled, role = Role.Switch) { active ->
                        if (active && Build.VERSION.SDK_INT >= 33 &&
                            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else save(active, minutes)
                    }, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.reminder_enable), Modifier.weight(1f))
                    Switch(checked = enabled, onCheckedChange = null)
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("reminder-time")
                    .clickable(role = Role.Button) { choosing = true }, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.reminder_time), Modifier.weight(1f))
                    Text(String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60),
                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
                }
                if (!allowed && (enabled || denied)) {
                    Text(stringResource(R.string.reminder_blocked))
                    TextButton({
                        val intent = if (Build.VERSION.SDK_INT >= 26)
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                        context.startActivity(intent)
                    }) { Text(stringResource(R.string.reminder_settings)) }
                }
            }
        },
        confirmButton = { TextButton(close) { Text(stringResource(R.string.reminder_done)) } },
    )
}
