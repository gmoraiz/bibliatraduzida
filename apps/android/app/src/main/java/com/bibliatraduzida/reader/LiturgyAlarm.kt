package com.bibliatraduzida.reader

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bibliatraduzida.MainActivity
import com.bibliatraduzida.R
import java.util.Calendar
import java.util.GregorianCalendar

private const val CHANNEL = "liturgy"
private const val REMINDER_ID = 701
private const val DELIVER = "com.bibliatraduzida.LITURGY_REMINDER"

// Calcular pelo relógio civil de cada dia, inclusive na mudança do horário de verão.
internal fun nextReminder(now: Calendar, minutes: Int): Calendar {
    fun candidate(offset: Int) = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_MONTH, offset)
        set(Calendar.HOUR_OF_DAY, minutes / 60)
        set(Calendar.MINUTE, minutes % 60)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return candidate(0).takeIf { it.after(now) } ?: candidate(1)
}

internal class LiturgyReminder(private val context: Context) {
    private val prefs = context.getSharedPreferences("liturgyReminder", Context.MODE_PRIVATE)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    val enabled get() = prefs.getBoolean("enabled", false)
    val minutes get() = prefs.getInt("minutes", 7 * 60)

    fun allowed(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 26 ||
            notifications.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE)

    fun save(active: Boolean, time: Int) {
        prefs.edit().putBoolean("enabled", active).putInt("minutes", time).apply()
        if (active && Build.VERSION.SDK_INT >= 26) {
            notifications.createNotificationChannel(NotificationChannel(CHANNEL,
                context.getString(R.string.reminder_title), NotificationManager.IMPORTANCE_DEFAULT))
        }
        if (!active) notifications.cancel(REMINDER_ID)
        schedule()
    }

    fun schedule() {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val next = nextReminder(GregorianCalendar(), minutes)
        val intent = Intent(context, LiturgyAlarm::class.java).setAction(DELIVER)
            .putExtra("due", next.timeInMillis)
        val pending = PendingIntent.getBroadcast(context, REMINDER_ID, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        if (enabled) alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending)
        else alarms.cancel(pending)
    }

    fun deliver(due: Long) {
        val now = GregorianCalendar()
        val scheduled = GregorianCalendar().apply { timeInMillis = due }
        val today = liturgyToday()
        if (!enabled || !allowed() || scheduled.after(now) ||
            scheduled.get(Calendar.YEAR) != now.get(Calendar.YEAR) ||
            scheduled.get(Calendar.DAY_OF_YEAR) != now.get(Calendar.DAY_OF_YEAR) ||
            prefs.getString("last", null) == today) return

        val open = Intent(Intent.ACTION_VIEW, Uri.parse("https://bibliatraduzida.com/liturgia/"),
            context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_reminder)
            .setContentTitle(context.getString(R.string.liturgy_daily))
            .setContentText(context.getString(R.string.reminder_message))
            .setContentIntent(PendingIntent.getActivity(context, REMINDER_ID, open, PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        try {
            notifications.notify(REMINDER_ID, notification)
            prefs.edit().putString("last", today).apply()
        } catch (_: SecurityException) {
            // A permissão pode ter sido revogada durante a entrega.
        }
    }
}

class LiturgyAlarm : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminder = LiturgyReminder(context)
        if (!reminder.enabled) return
        reminder.schedule()
        if (intent.action == DELIVER) reminder.deliver(intent.getLongExtra("due", 0L))
    }
}
