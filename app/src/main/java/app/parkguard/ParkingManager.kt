package app.parkguard

import android.content.Context
import android.content.Intent
import android.net.Uri

/** The one place that changes parking state. Everything else calls in here. */
object ParkingManager {
    const val PANGO = "com.unicell.pangoandroid"

    /** Signals in the first moments after parking starts are ignored (e.g. the car's Bluetooth reconnecting). */
    private const val GRACE_MS = 90_000L

    fun startParking(context: Context, source: String) {
        val c = context.applicationContext
        val p = Prefs(c)
        if (p.active) return
        p.sp.edit()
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

    /** how: "pango" (seen stopped in Pango), "manual" (user said so). */
    fun stopParking(context: Context, how: String) {
        val c = context.applicationContext
        val p = Prefs(c)
        if (!p.active) return
        val label = when {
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
            .apply()
        Reminder.cancel(c)
        Alerts.cancelAll(c)
        Signals.unregister(c)
        ParkingTileService.refresh(c)
    }

    /** A sign that the user probably left the parking spot. */
    fun onSignal(context: Context, reason: String) {
        val c = context.applicationContext
        val p = Prefs(c)
        if (!p.active) return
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
