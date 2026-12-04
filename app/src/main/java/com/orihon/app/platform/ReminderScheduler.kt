package com.orihon.app.platform

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.orihon.app.R
import com.orihon.core.CoreSchedule
import com.orihon.core.ReminderLedger
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

data class ReminderSettings(val enabled: Boolean = false, val hour: Int = 8, val minute: Int = 0)

/** Daily reminders are explicitly opt-in and inexact. Doze may defer delivery. */
class ReminderScheduler(private val context: Context) {
    private val prefs = context.getSharedPreferences("orihon_reminders", Context.MODE_PRIVATE)
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun settings() = ReminderSettings(prefs.getBoolean("enabled", false),
        prefs.getInt("hour", 8).coerceIn(0, 23), prefs.getInt("minute", 0).coerceIn(0, 59))

    fun configure(enabled: Boolean, hour: Int, minute: Int) {
        require(hour in 0..23 && minute in 0..59)
        prefs.edit().putBoolean("enabled", enabled).putInt("hour", hour).putInt("minute", minute).apply()
        reschedule()
    }

    fun notificationsAllowed(): Boolean =
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun reschedule() {
        val pending = pendingIntent()
        alarmManager.cancel(pending)
        val settings = settings()
        if (!settings.enabled || !notificationsAllowed()) return
        val next = CoreSchedule.nextReminder(ZonedDateTime.now(), LocalTime.of(settings.hour, settings.minute))
        // No exact-alarm special access: a wallpaper reminder is not an alarm-clock use case.
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), pending)
    }

    internal fun deliver() {
        if (!settings().enabled || !notificationsAllowed()) { reschedule(); return }
        val today = LocalDate.now()
        val last = prefs.getString("last_sent_date", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (!ReminderLedger(last).canSend(today)) { reschedule(); return }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW).apply { description = context.getString(R.string.notification_channel_description) })
        val launch = requireNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val tap = PendingIntent.getActivity(context, 11, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_fold_monochrome)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(context.getString(R.string.notification_body))
            .setContentIntent(tap).setAutoCancel(true).setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW).setCategory(NotificationCompat.CATEGORY_REMINDER).build()
        try {
            manager.notify(NOTIFICATION_ID, notification)
            // commit before rescheduling: duplicate broadcasts cannot post the same local day.
            prefs.edit().putString("last_sent_date", today.toString()).commit()
        } catch (_: SecurityException) {
            // Permission can be revoked between the check and notify; do not mark the date sent.
        }
        reschedule()
    }

    private fun pendingIntent(): PendingIntent = PendingIntent.getBroadcast(context, 10,
        Intent(context, ScheduleReceiver::class.java).setAction(ACTION_REMINDER),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    companion object {
        const val ACTION_REMINDER = "com.orihon.app.DAILY_REMINDER"
        private const val CHANNEL = "daily_fold"
        private const val NOTIFICATION_ID = 20
    }
}

class ScheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val scheduler = ReminderScheduler(context)
        if (intent.action == ReminderScheduler.ACTION_REMINDER) scheduler.deliver() else scheduler.reschedule()
        OrihonWallpaperService.refresh(context)
    }
}
