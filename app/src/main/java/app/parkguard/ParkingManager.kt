package app.parkguard

import android.content.Context
import android.content.Intent
import android.net.Uri

/** The one place that changes parking state. Everything else calls in here. */
object ParkingManager {
    const val PANGO = "com.unicell.pangoandroid"

    /** Signals in the first moments after parking starts are ignored (e.g. the car's Bluetooth reconnecting). */
    private const val GRACE_MS = 90_000L

    /** A stop read from Pango and then contradicted within this time is undone. */
    private const val UNDO_MS = 180_000L

    fun startParking(context: Context, source: String) {
        val c = context.applicationContext
        val p = Prefs(c)
        if (p.active) return
        if (source == "pango" && p.stopAt > 0 && System.currentTimeMillis() - p.stopAt < UNDO_MS) {
            // Pango showed parking as stopped a moment ago and now as running: that stop was a
            // false reading (e.g. the start screen flashing while Pango loads). Resume the same parking.
            p.removeLastHistory()
            p.sp.edit().putBoolean("active", true).putLong("stopAt", 0L).apply()
            Alerts.showOngoing(c)
            Signals.register(c)
            EndAlarm.schedule(c)
            ParkingTileService.refresh(c)
            return
        }
        p.sp.edit()
            .putLong("endTime", 0L)
            .putBoolean("endManual", false)
            .putLong("stopAt", 0L)
            .putBoolean("active", true)
            .putLong("startTime", System.currentTimeMillis())
            .putString("source", source)
            .putBoolean("hasLoc", false)
            .putBoolean("alerting", false)
            .putBoolean("hadAlert", false)
            .putInt("alertCount", 0)
            .putString("alertReason", "")
            .apply()
        Alerts.showOngoing(c)
        Signals.register(c)
        ParkingTileService.refresh(c)
    }

    /** Pango said when it will end the parking by itself. */
    /** manual: the user typed it. Pango's own time always wins over a typed one. */
    fun setEndTime(context: Context, t: Long, manual: Boolean = false) {
        val c = context.applicationContext
        val p = Prefs(c)
        if (!p.active || t <= 0L || (t == p.endTime && manual == p.endManual)) return
        if (t > p.endTime) Alerts.cancelEnd(c) // extended: the old "ends soon" no longer holds
        p.endTime = t
        p.endManual = manual
        EndAlarm.schedule(c)
        Alerts.showOngoing(c)
    }

    /** how: "pango" (seen stopped in Pango), "auto" (Pango's own end time passed), "manual" (user said so). */
    fun stopParking(context: Context, how: String) {
        val c = context.applicationContext
        val p = Prefs(c)
        if (!p.active) return
        val label = when {
            how == "auto" -> "הסתיימה לבד בשעה שפנגו קבעה"
            how == "pango" && p.hadAlert -> "נעצרה בפנגו אחרי התראה"
            how == "pango" -> "נעצרה בפנגו"
            p.hadAlert -> "סימנת שעצרת, אחרי התראה"
            else -> "סימנת שעצרת"
        }
        p.addHistory(p.startTime, System.currentTimeMillis(), label)
        p.sp.edit()
            .putBoolean("active", false)
            .putBoolean("alerting", false)
            .putInt("alertCount", 0)
            .putLong("stopAt", if (how == "pango") System.currentTimeMillis() else 0L)
            .apply()
        Reminder.cancel(c)
        EndAlarm.cancel(c)
        Alerts.cancelAll(c)
        Signals.unregister(c)
        ParkingTileService.refresh(c)
    }

    /** A sign that the user probably left the parking spot. */
    fun onSignal(context: Context, reason: String) {
        val c = context.applicationContext
        val p = Prefs(c)
        if (!p.active) return
        if (p.endTime > 0 && System.currentTimeMillis() >= p.endTime) {
            // Pango already ended it by itself; nothing to remind about.
            stopParking(c, "auto")
            return
        }
        if (System.currentTimeMillis() - p.startTime < GRACE_MS) return
        if (p.alerting) return
        p.sp.edit()
            .putBoolean("alerting", true)
            .putBoolean("hadAlert", true)
            .putInt("alertCount", 1)
            .putString("alertReason", reason)
            .apply()
        Alerts.showAlert(c, reason, 1, p.maxRepeats)
        Reminder.schedule(c, p.repeatMinutes)
    }

    fun onReminder(context: Context) {
        val c = context.applicationContext
        val p = Prefs(c)
        if (!p.active || !p.alerting) return
        if (p.endTime > 0 && System.currentTimeMillis() >= p.endTime) {
            stopParking(c, "auto")
            return
        }
        val next = p.alertCount + 1
        if (next > p.maxRepeats) {
            // Stop nagging. A new signal (e.g. the next drive) can alert again.
            p.alerting = false
            return
        }
        p.alertCount = next
        Alerts.showAlert(c, p.alertReason, next, p.maxRepeats)
        Reminder.schedule(c, p.repeatMinutes)
    }

    /** "עדיין חונה": quiet now; the next drive alerts again. */
    fun stillParked(context: Context) {
        val c = context.applicationContext
        val p = Prefs(c)
        p.alerting = false
        p.alertCount = 0
        Reminder.cancel(c)
        Alerts.cancelAlert(c)
    }

    /** The user is on the way to Pango. Keep one more reminder in case the stop isn't seen. */
    fun onOpenPango(context: Context) {
        val c = context.applicationContext
        val p = Prefs(c)
        Alerts.cancelAlert(c)
        if (p.active && p.alerting) Reminder.schedule(c, p.repeatMinutes)
    }

    fun launchPango(context: Context) {
        val pm = context.packageManager
        val launch = pm.getLaunchIntentForPackage(PANGO)
        val intent = launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$PANGO"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$PANGO"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
