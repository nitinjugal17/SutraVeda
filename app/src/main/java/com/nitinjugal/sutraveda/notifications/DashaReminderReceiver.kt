package com.nitinjugal.sutraveda.notifications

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
import androidx.core.content.edit
import com.nitinjugal.sutraveda.MainActivity
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.engine.DashaShiftEvent

/**
 * Offline BroadcastReceiver displaying local notification alerts for upcoming
 * Vimshottari Antardasha transits and planetary shifts.
 */
class DashaReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Upcoming Planetary Shift"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "A Vimshottari Dasha transition is approaching."
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, DEFAULT_NOTIF_ID)
        DashaReminderScheduler.showNotification(context, notifId, title, body)
    }

    companion object {
        const val EXTRA_TITLE = "extra_dasha_title"
        const val EXTRA_BODY = "extra_dasha_body"
        const val EXTRA_NOTIF_ID = "extra_dasha_notif_id"
        private const val DEFAULT_NOTIF_ID = 7001
    }
}

/**
 * Manages persisted Dasha shift reminders using inexact AlarmManager scheduling
 * (zero exact-alarm permissions required, compliant with Google Play policies).
 */
object DashaReminderScheduler {

    private const val PREFS_NAME = "sutraveda_dasha_reminders"
    private const val KEY_ENABLED_IDS = "enabled_shift_ids"
    private const val KEY_LEAD_DAYS = "lead_days_before"
    private const val CHANNEL_ID = "sutraveda_dasha_shifts"
    private const val DAY_MS = 86_400_000L

    fun getEnabledIds(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_ENABLED_IDS, emptySet())
            ?.toSet()
            .orEmpty()

    fun getLeadDays(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_LEAD_DAYS, 7)

    fun setLeadDays(context: Context, days: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putInt(KEY_LEAD_DAYS, days.coerceIn(1, 30))
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Schedules an inexact offline notification reminder for the given Dasha transition.
     * Returns true if scheduled for a future time, or false if the trigger time has already passed.
     */
    fun scheduleReminder(context: Context, event: DashaShiftEvent, leadDays: Int): Boolean {
        ensureChannel(context)
        val triggerAt = event.startEpochMs - leadDays.coerceIn(1, 30) * DAY_MS
        val now = System.currentTimeMillis()
        val effectiveTrigger = if (triggerAt > now + 5_000L) triggerAt else return false

        val requestCode = requestCodeFor(event.id)
        val pi = buildPendingIntent(
            context = context,
            requestCode = requestCode,
            title = "Upcoming: ${event.title}",
            body = "Starts ${event.startDateStr} (in $leadDays day${if (leadDays == 1) "" else "s"}). ${event.prediction}"
        )
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        runCatching {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, effectiveTrigger, pi)
        }.onFailure {
            am.set(AlarmManager.RTC_WAKEUP, effectiveTrigger, pi)
        }

        val updated = getEnabledIds(context).toMutableSet().apply { add(event.id) }
        saveEnabledIds(context, updated)
        return true
    }

    fun cancelReminder(context: Context, eventId: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = buildPendingIntent(context, requestCodeFor(eventId), "", "")
        runCatching { am.cancel(pi) }
        val updated = getEnabledIds(context).toMutableSet().apply { remove(eventId) }
        saveEnabledIds(context, updated)
    }

    fun cancelAll(context: Context) {
        val ids = getEnabledIds(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        ids.forEach { id ->
            val pi = buildPendingIntent(context, requestCodeFor(id), "", "")
            runCatching { am.cancel(pi) }
        }
        saveEnabledIds(context, emptySet())
    }

    fun sendPreviewNotification(context: Context, event: DashaShiftEvent, leadDays: Int): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)
        showNotification(
            context = context,
            notifId = requestCodeFor("preview_${event.id}"),
            title = "Reminder Preview: ${event.title}",
            body = "Starts ${event.startDateStr} (alert set $leadDays day${if (leadDays == 1) "" else "s"} prior). ${event.prediction}"
        )
        return true
    }

    fun showNotification(context: Context, notifId: Int, title: String, body: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()
        val hasPostPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (hasPostPerm) {
            try {
                NotificationManagerCompat.from(context).notify(notifId, notification)
            } catch (_: SecurityException) {
                // Permission revoked concurrently; fail gracefully without crashing.
            }
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Vimshottari Dasha Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts before upcoming Antardasha and Mahadasha planetary transitions"
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildPendingIntent(
        context: Context,
        requestCode: Int,
        title: String,
        body: String
    ): PendingIntent {
        val intent = Intent(context, DashaReminderReceiver::class.java).apply {
            putExtra(DashaReminderReceiver.EXTRA_TITLE, title)
            putExtra(DashaReminderReceiver.EXTRA_BODY, body)
            putExtra(DashaReminderReceiver.EXTRA_NOTIF_ID, requestCode)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun saveEnabledIds(context: Context, ids: Set<String>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putStringSet(KEY_ENABLED_IDS, ids)
        }
    }

    private fun requestCodeFor(key: String): Int =
        (key.hashCode() and 0x0FFF_FFFF) + 10_000
}
