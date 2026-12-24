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
    private const val CH_END = "parking_end_v1"
    // Used when the app's own floating alert is on screen: sound and vibration, no second pop-up.
    private const val CH_ALERT_FLOAT = "parking_alert_float_v1"
    private const val CH_END_FLOAT = "parking_end_float_v1"
    const val ID_ONGOING = 1
    const val ID_ALERT = 2
    const val ID_END = 3
    const val AMBER = 0xFFFFB84D.toInt()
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
        val end = NotificationChannel(CH_END, "התראה: החניה עומדת להיגמר", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "כמה דקות לפני שהחניה בפנגו נגמרת, כדי שתספיק להאריך"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 400, 200, 400)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        val alertFloat = NotificationChannel(CH_ALERT_FLOAT, "התראה: יצאת מהחניה (עם החלון הצף)", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "צליל ורטט כשהחלון הצף של האפליקציה מופיע על המסך"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 700, 300, 700, 300, 1200)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setSound(alert.sound, alert.audioAttributes)
        }
        val endFloat = NotificationChannel(CH_END_FLOAT, "התראה: החניה עומדת להיגמר (עם החלון הצף)", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "צליל ורטט כשהחלון הצף של האפליקציה מופיע על המסך"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 400, 200, 400)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(ongoing)
        nm.createNotificationChannel(alert)
        nm.createNotificationChannel(end)
        nm.createNotificationChannel(alertFloat)
        nm.createNotificationChannel(endFloat)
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
        if (p.scheduled) {
            showScheduled(c, p)
            return
        }
        val text = if (p.endTime > 0 && p.endManual) "קבעת שהחניה מסתיימת ב-${time(p.endTime)}. אזכיר לך לפני הסוף וכשתצא."
        else if (p.endTime > 0) "פנגו תסיים לבד ב-${time(p.endTime)}. אזכיר לך לפני הסוף וכשתצא."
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

    /** The quiet notification while Pango waits to start the parking: no running clock, because nothing is paid yet. */
    @Suppress("MissingPermission")
    private fun showScheduled(c: Context, p: Prefs) {
        val ends = if (p.endTime > 0) "פנגו תסיים לבד ב-${time(p.endTime)}. " else ""
        val n = NotificationCompat.Builder(c, CH_ONGOING)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setColor(AMBER)
            .setContentTitle("חניה מתוזמנת · תתחיל ${dayWord(p.startTime)} ב-${time(p.startTime)}")
            .setContentText("${ends}אם תיסע לפני כן, אזכיר לך לבטל.")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setContentIntent(mainIntent(c))
            .addAction(0, "פתח את פנגו", openPangoIntent(c))
            .addAction(0, "ביטלתי", action(c, ActionReceiver.STOPPED, 21))
            .build()
        try { NotificationManagerCompat.from(c).notify(ID_ONGOING, n) } catch (e: SecurityException) { }
    }

    /** "היום", "מחר" or "ביום ראשון". */
    fun dayWord(t: Long, now: Long = System.currentTimeMillis()): String {
        fun day(x: Long) = java.util.Calendar.getInstance().apply {
            timeInMillis = x
            set(java.util.Calendar.HOUR_OF_DAY, 12); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }
        return when (Math.round((day(t).timeInMillis - day(now).timeInMillis) / 86_400_000.0)) {
            0L -> "היום"
            1L -> "מחר"
            else -> listOf("ביום ראשון", "ביום שני", "ביום שלישי", "ביום רביעי", "ביום חמישי", "ביום שישי", "בשבת")[
                day(t).get(java.util.Calendar.DAY_OF_WEEK) - 1]
        }
    }

    private fun alertViews(c: Context, layout: Int, title: String, text: String, test: Boolean, scheduled: Boolean): RemoteViews =
        RemoteViews(c.packageName, layout).apply {
            if (scheduled) {
                setInt(R.id.btn_open, "setBackgroundResource", R.drawable.notif_btn_amber)
                if (layout != R.layout.notif_alert_small) setTextViewText(R.id.btn_stopped, "ביטלתי")
            }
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
        val scheduled = p.scheduled && !test
        val title = when {
            scheduled -> "נסעת לפני שהחניה התחילה" + if (count > 1) " · תזכורת $count מתוך $max" else ""
            test -> "בדיקה: נראה שיצאת מהחניה"
            count > 1 -> "פנגו עדיין פעילה · תזכורת $count מתוך $max"
            else -> "נראה שיצאת מהחניה"
        }
        val text = if (test) "כך תיראה ההתראה כשתצא מהחניה. שום דבר לא משתנה בחניה."
        else if (scheduled) "פנגו תתחיל לחייב ${dayWord(p.startTime)} ב-${time(p.startTime)}. כדאי לבטל את התזמון. $reason"
        else "פנגו פעילה מ-${time(p.startTime)}. $reason"
        val now = System.currentTimeMillis()
        val floating = FloatingAlert.show(c, app.parkguard.ui.FloatModel(
            end = false, test = test, reason = reason,
            startTime = if (p.active || scheduled) p.startTime else now - 16 * 60_000L,
            endTime = if (p.active || scheduled) p.endTime else 0L,
            scheduled = scheduled,
            reminder = if (count > 1) "תזכורת $count מתוך $max" else null,
        ))
        val b = NotificationCompat.Builder(c, if (floating) CH_ALERT_FLOAT else CH_ALERT)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setColor(if (scheduled) AMBER else RED)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(alertViews(c, R.layout.notif_alert_small, title, text, test, scheduled))
            .setCustomHeadsUpContentView(alertViews(c, R.layout.notif_alert_headsup, title, text, test, scheduled))
            .setCustomBigContentView(alertViews(c, R.layout.notif_alert_big, title, text, test, scheduled))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(longArrayOf(0, 700, 300, 700, 300, 1200))
            .setDefaults(NotificationCompat.DEFAULT_SOUND)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(mainIntent(c))
        // On the lock screen, show the full alert screen, like an alarm clock.
        if (!floating) b.setFullScreenIntent(fullScreenIntent(c, test), true)
        try { NotificationManagerCompat.from(c).notify(ID_ALERT, b.build()) } catch (e: SecurityException) { }
    }

    fun cancelAlert(c: Context) {
        NotificationManagerCompat.from(c).cancel(ID_ALERT)
        FloatingAlert.hide(c, end = false)
    }

    fun cancelEnd(c: Context) {
        NotificationManagerCompat.from(c).cancel(ID_END)
        FloatingAlert.hide(c, end = true)
    }

    fun cancelAll(c: Context) {
        FloatingAlert.hide(c)
        val nm = NotificationManagerCompat.from(c)
        nm.cancel(ID_ALERT)
        nm.cancel(ID_ONGOING)
        nm.cancel(ID_END)
    }

    /** "Parking ends in N minutes": a nudge to extend it in Pango if needed. */
    fun endSoonTexts(minutesLeft: Int, end: String, manual: Boolean, test: Boolean): Pair<String, String> {
        val title = (if (test) "בדיקה: " else "") + "החניה נגמרת בעוד $minutesLeft דקות"
        val text = if (manual) "קבעת שהחניה מסתיימת ב-$end. אם צריך להאריך, פתח את פנגו."
        else "פנגו תסיים את החניה ב-$end. אם צריך להאריך, פתח את פנגו."
        return title to text
    }

    @Suppress("MissingPermission")
    fun showEndSoon(c: Context, test: Boolean = false) {
        ensureChannels(c)
        if (!canNotify(c)) return
        val p = Prefs(c)
        val end = if (test) System.currentTimeMillis() + p.endWarnMinutes.coerceAtLeast(5) * 60_000L else p.endTime
        val left = ((end - System.currentTimeMillis() + 59_000L) / 60_000L).toInt().coerceAtLeast(1)
        val (title, text) = endSoonTexts(left, time(end), p.endManual && !test, test)
        fun views() = RemoteViews(c.packageName, R.layout.notif_end).apply {
            setTextViewText(R.id.title, title)
            setTextViewText(R.id.text, text)
            setOnClickPendingIntent(R.id.btn_open, openPangoIntent(c))
            setOnClickPendingIntent(R.id.btn_ok, action(c, ActionReceiver.END_OK, 25))
        }
        val now = System.currentTimeMillis()
        val floating = FloatingAlert.show(c, app.parkguard.ui.FloatModel(
            end = true, test = test, reason = "",
            startTime = if (p.active && p.startTime > 0) p.startTime else now - 46 * 60_000L,
            endTime = end,
        ))
        val n = NotificationCompat.Builder(c, if (floating) CH_END_FLOAT else CH_END)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setColor(AMBER)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(views())
            .setCustomHeadsUpContentView(views())
            .setCustomBigContentView(views())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(mainIntent(c))
            .build()
        try { NotificationManagerCompat.from(c).notify(ID_END, n) } catch (e: SecurityException) { }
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

/** Turns a scheduled parking into a running one at its start time, also when Pango is closed. */
object StartAlarm {
    private fun pi(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, 33, Intent(c, StartReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    fun schedule(c: Context) {
        val p = Prefs(c)
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        if (p.scheduled) EndAlarm.set(am, p.startTime, pi(c)) else am.cancel(pi(c))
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

    private fun warnPi(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, 32, Intent(c, EndWarnReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    internal fun set(am: AlarmManager, at: Long, pi: PendingIntent) {
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    /** Sets both alarms for the current end time: the warning before it, and (Pango's time only) the clear after it. */
    fun schedule(c: Context) {
        val p = Prefs(c)
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(warnPi(c))
        if (!p.active || p.endTime <= 0L) return
        if (!p.endManual) set(am, p.endTime + 60_000L, pi(c))
        else am.cancel(pi(c))
        val now = System.currentTimeMillis()
        if (p.endWarnMinutes > 0 && p.endTime > now) {
            val at = p.endTime - p.endWarnMinutes * 60_000L
            // Already inside the warning window (e.g. a short parking): warn in a moment.
            set(am, maxOf(at, now + 5_000L), warnPi(c))
        }
    }

    fun cancel(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(pi(c))
        am.cancel(warnPi(c))
    }
}
