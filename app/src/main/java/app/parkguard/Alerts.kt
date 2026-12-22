package app.parkguard

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Alerts {
    private const val CH_ONGOING = "parking_ongoing"
    private const val CH_ALERT = "parking_alert_v1"
    const val ID_ONGOING = 1
    const val ID_ALERT = 2
    const val MINT = 0xFF5EEAD4.toInt()
    const val RED = 0xFFFF5C5C.toInt()

    fun ensureChannels(c: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = c.getSystemService(NotificationManager::class.java)
        val ongoing = NotificationChannel(CH_ONGOING, "חניה פעילה", NotificationManager.IMPORTANCE_LOW).apply {
            description = "הודעה שקטה שמראה שיש חניה פעילה בפנגו"
            setShowBadge(false)
        }
        val alert = NotificationChannel(CH_ALERT, "התראה: יצאת מהחניה", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "התראה חזקה כשנראה שיצאת מהחניה ופנגו עדיין פעילה"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 700, 300, 700, 300, 1200)
            enableLights(true)
            lightColor = RED
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            setSound(
                sound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }
        nm.createNotificationChannel(ongoing)
        nm.createNotificationChannel(alert)
    }

    fun time(t: Long): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(t))

    private fun mainIntent(c: Context): PendingIntent = PendingIntent.getActivity(
        c, 10, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    fun openPangoIntent(c: Context): PendingIntent = PendingIntent.getActivity(
        c, 11, Intent(c, OpenPangoActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun action(c: Context, action: String, code: Int): PendingIntent = PendingIntent.getBroadcast(
        c, code, Intent(c, ActionReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun canNotify(c: Context) = NotificationManagerCompat.from(c).areNotificationsEnabled()

    @Suppress("MissingPermission")
    fun showOngoing(c: Context) {
        ensureChannels(c)
        if (!canNotify(c)) return
        val p = Prefs(c)
        val text = if (p.endTime > 0) "פנגו תסיים לבד ב-${time(p.endTime)}. אזכיר לך לעצור כשתצא."
        else "אזכיר לך לעצור כשתצא מהחניה."
        val n = NotificationCompat.Builder(c, CH_ONGOING)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setColor(MINT)
            .setContentTitle("חניה פעילה בפנגו · מ-${time(p.startTime)}")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setWhen(p.startTime)
            .setUsesChronometer(true)
            .setContentIntent(mainIntent(c))
            .addAction(0, "פתח את פנגו", openPangoIntent(c))
            .addAction(0, "עצרתי", action(c, ActionReceiver.STOPPED, 21))
            .build()
        try { NotificationManagerCompat.from(c).notify(ID_ONGOING, n) } catch (e: SecurityException) { }
    }

    private fun alertViews(c: Context, layout: Int, title: String, text: String, test: Boolean): RemoteViews =
        RemoteViews(c.packageName, layout).apply {
            setTextViewText(R.id.title, title)
            setTextViewText(R.id.text, text)
            setOnClickPendingIntent(R.id.btn_open, openPangoIntent(c))
            if (layout != R.layout.notif_alert_small) {
                // A test alert must never change a real parking.
                setOnClickPendingIntent(R.id.btn_stopped,
                    if (test) action(c, ActionReceiver.TEST_DISMISS, 24) else action(c, ActionReceiver.STOPPED, 22))
                setOnClickPendingIntent(R.id.btn_parked,
                    if (test) action(c, ActionReceiver.TEST_DISMISS, 24) else action(c, ActionReceiver.STILL_PARKED, 23))
            }
        }

    private fun fullScreenIntent(c: Context, test: Boolean): PendingIntent = PendingIntent.getActivity(
        c, if (test) 13 else 12, Intent(c, AlertActivity::class.java)
            .putExtra(AlertActivity.EXTRA_TEST, test)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    @Suppress("MissingPermission")
    fun showAlert(c: Context, reason: String, count: Int, max: Int, test: Boolean = false) {
        ensureChannels(c)
        if (!canNotify(c)) return
        val p = Prefs(c)
        val title = when {
            test -> "בדיקה: נראה שיצאת מהחניה"
            count > 1 -> "פנגו עדיין פעילה · תזכורת $count מתוך $max"
            else -> "נראה שיצאת מהחניה"
        }
        val text = if (test) "כך תיראה ההתראה כשתצא מהחניה. שום דבר לא משתנה בחניה."
        else "פנגו פעילה מ-${time(p.startTime)}. $reason"
        val b = NotificationCompat.Builder(c, CH_ALERT)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setColor(RED)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(alertViews(c, R.layout.notif_alert_small, title, text, test))
            .setCustomHeadsUpContentView(alertViews(c, R.layout.notif_alert_headsup, title, text, test))
            .setCustomBigContentView(alertViews(c, R.layout.notif_alert_big, title, text, test))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(longArrayOf(0, 700, 300, 700, 300, 1200))
            .setDefaults(NotificationCompat.DEFAULT_SOUND)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(mainIntent(c))
        // On the lock screen, show the full alert screen, like an alarm clock.
        b.setFullScreenIntent(fullScreenIntent(c, test), true)
        try { NotificationManagerCompat.from(c).notify(ID_ALERT, b.build()) } catch (e: SecurityException) { }
    }

    fun cancelAlert(c: Context) = NotificationManagerCompat.from(c).cancel(ID_ALERT)

    fun cancelAll(c: Context) {
        val nm = NotificationManagerCompat.from(c)
        nm.cancel(ID_ALERT)
        nm.cancel(ID_ONGOING)
    }
}

/** Repeats the alert every few minutes until the user reacts. */
object Reminder {
    private fun pi(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, 30, Intent(c, ReminderReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    fun schedule(c: Context, minutes: Int) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val at = SystemClock.elapsedRealtime() + minutes.coerceAtLeast(1) * 60_000L
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi(c))
            else am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi(c))
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi(c))
        }
    }

    fun cancel(c: Context) {
        c.getSystemService(AlarmManager::class.java)?.cancel(pi(c))
    }
}

/** Clears the parking at the time Pango said it would end it by itself. */
object EndAlarm {
    private fun pi(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, 31, Intent(c, EndReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    fun schedule(c: Context) {
        val p = Prefs(c)
        if (!p.active || p.endTime <= 0L) return
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val at = p.endTime + 60_000L
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(c))
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(c))
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(c))
        }
    }

    fun cancel(c: Context) {
        c.getSystemService(AlarmManager::class.java)?.cancel(pi(c))
    }
}
