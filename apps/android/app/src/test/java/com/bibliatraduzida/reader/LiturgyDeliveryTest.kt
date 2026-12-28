package com.bibliatraduzida.reader

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LiturgyDeliveryTest {
    @Test fun rescheduleDeliverOnceAndCancel() {
        val context = RuntimeEnvironment.getApplication()
        val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))
        val notifications = context.getSystemService(NotificationManager::class.java)
        val reminder = LiturgyReminder(context)
        assertFalse(reminder.enabled)
        reminder.save(true, 420)
        reminder.save(true, 480)
        LiturgyAlarm().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals(1, alarms.scheduledAlarms.size)
        assertEquals(480, LiturgyReminder(context).minutes)
        val now = System.currentTimeMillis()
        reminder.deliver(now)
        val notice = notifications.activeNotifications.single().notification
        val intent = shadowOf(notice.contentIntent).savedIntent
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("https://bibliatraduzida.com/liturgia/", intent.dataString)
        notifications.cancelAll()
        reminder.deliver(now)
        assertTrue(notifications.activeNotifications.isEmpty())
        reminder.save(false, 480)
        assertTrue(alarms.scheduledAlarms.isEmpty())
    }
}
