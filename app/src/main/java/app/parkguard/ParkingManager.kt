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

    /** A parking read as running, and within this time read as one that starts later, never really ran. */
    private const val MISREAD_MS = 10 * 60_000L

    /** How long after the start Pango's screen may still say "תתחיל ב-". */
    private const val STALE_MS = 2 * 3600_000L

    fun startParking(context: Context, source: String) {
        val c = context.applicationContext
        val p = Prefs(c)
        if (p.active) return
        if (p.scheduled) {
            // Running already, earlier than planned. Same spot, so the saved place and the signals stay.
            if (source == "pango") { begin(c, System.currentTimeMillis()); return }
            clearSchedule(c, "manual")
        }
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
            .putLong("since", System.currentTimeMillis())
            .putBoolean("leftBefore", false)
            .putLong("schedStopAt", 0L)
            .apply()
        Alerts.showOngoing(c)
        Signals.register(c)
        ParkingTileService.refresh(c)
    }

    /**
     * Pango will start a parking by itself at [start] and end it at [end] (0 = not shown).
     * The car is parked already, so its place is saved and the leaving signals are on from now.
     */
    fun schedule(context: Context, start: Long, end: Long, now: Long = System.currentTimeMillis()) {
        val c = context.applicationContext
        val p = Prefs(c)
        if (start <= 0L) return
        if (p.active) {
            // Pango's screen can lag a little after the start; the parking that already began is this one.
            if (now >= p.startTime && sameHour(p.startTime, start) &&
                (now - p.startTime < STALE_MS || p.endTime > now)) return
            // Counted as running a moment ago, from a confirmation that only said "הופעלה": it is this one, not a real parking.
            val misread = p.source == "pango" && now - p.since < MISREAD_MS
            if (!misread) stopParking(c, if (!p.endManual && p.endTime in 1..now) "auto" else "pango")
            else {
                Reminder.cancel(c)
                EndAlarm.cancel(c)
                Alerts.cancelAll(c)
                p.sp.edit().putBoolean("active", false).putBoolean("scheduled", true)
                    .putBoolean("alerting", false).putBoolean("hadAlert", false).putInt("alertCount", 0)
                    .putBoolean("endManual", false).putBoolean("leftBefore", false)
                    .putLong("startTime", start).putLong("endTime", end).apply()
                afterScheduled(c, now)
                return
            }
        }
        if (p.scheduled) {
            val newEnd = if (end > 0L) end else if (start == p.startTime) p.endTime else 0L
            if (start == p.startTime && newEnd == p.endTime) return
            p.sp.edit().putLong("startTime", start).putLong("endTime", newEnd).apply()
            afterScheduled(c, now)
            return
        }
        if (p.startTime == start && now - p.sp.getLong("schedStopAt", 0L) < UNDO_MS) {
            // It looked cancelled a moment ago and is there again: a false reading. Keep the saved place.
            p.sp.edit().putBoolean("scheduled", true).putLong("schedStopAt", 0L).putLong("endTime", end).apply()
            afterScheduled(c, now)
            return
        }
        p.sp.edit()
            .putBoolean("scheduled", true)
            .putLong("since", now)
            .putLong("startTime", start)
            .putLong("endTime", end)
            .putBoolean("endManual", false)
            .putLong("stopAt", 0L)
            .putLong("schedStopAt", 0L)
            .putString("source", "pango")
            .putBoolean("hasLoc", false)
            .putBoolean("alerting", false)
            .putBoolean("hadAlert", false)
            .putBoolean("leftBefore", false)
            .putInt("alertCount", 0)
            .putString("alertReason", "")
            .apply()
        afterScheduled(c, now)
    }

    private fun afterScheduled(c: Context, now: Long) {
        if (settle(c, now)) return
        StartAlarm.schedule(c)
        Alerts.showOngoing(c)
        Signals.register(c)
        ParkingTileService.refresh(c)
    }

    private fun sameHour(a: Long, b: Long) = Alerts.time(a) == Alerts.time(b)

    /**
     * If the scheduled start has come, the parking is running from that time. Called by the alarm, and
     * again wherever the state is about to be used, in case the phone was off or held the alarm back.
     */
    fun settle(context: Context, now: Long = System.currentTimeMillis()): Boolean {
        val c = context.applicationContext
        val p = Prefs(c)
        if (!p.scheduled || now < p.startTime) return false
        begin(c, p.startTime, now)
        return true
    }

    /** The scheduled parking is running, from [start]. */
    private fun begin(c: Context, start: Long, now: Long = System.currentTimeMillis()) {
        val p = Prefs(c)
        val over = p.endTime > 0 && now >= p.endTime
        val left = p.leftBefore && !over
        val reason = "החניה התחילה, ונראה שכבר נסעת."
        p.sp.edit()
            .putBoolean("scheduled", false)
            .putBoolean("active", true)
            .putLong("startTime", start)
            .putLong("stopAt", 0L)
            .putBoolean("alerting", left)
            .putBoolean("hadAlert", left)
            .putInt("alertCount", if (left) 1 else 0)
            .putString("alertReason", if (left) reason else "")
            .putBoolean("leftBefore", false)
            .apply()
        StartAlarm.cancel(c)
        Reminder.cancel(c)
        Alerts.cancelAlert(c)
        if (over) {
            // The phone was off the whole time: Pango started it and ended it.
            stopParking(c, "auto")
            return
        }
        Alerts.showOngoing(c)
        EndAlarm.schedule(c)
        ParkingTileService.refresh(c)
        if (left) {
            // The user drove away and the parking began without the car: now it costs money.
            Alerts.showAlert(c, reason, 1, p.maxRepeats)
            Reminder.schedule(c, p.repeatMinutes)
        }
    }

    /** The scheduled parking was cancelled before it began. Nothing was paid, so it isn't in the history. */
    private fun clearSchedule(c: Context, how: String) {
        val p = Prefs(c)
        p.sp.edit()
            .putBoolean("scheduled", false)
            .putBoolean("alerting", false)
            .putInt("alertCount", 0)
            .putLong("schedStopAt", if (how == "pango") System.currentTimeMillis() else 0L)
            .apply()
        StartAlarm.cancel(c)
        Reminder.cancel(c)
        Alerts.cancelAll(c)
        Signals.unregister(c)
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
        if (p.scheduled) { clearSchedule(c, how); return }
        if (!p.active) return
        val label = when {
            how == "auto" -> "הסתיימה לבד בשעה שפנגו קבעה"
            how == "pango" && p.hadAlert -> "נעצרה בפנגו אחרי התראה"
            how == "pango" -> "נעצרה בפנגו"
            p.hadAlert -> "סימנת שעצרת, אחרי התראה"
            else -> "סימנת שעצרת"
        }
        val now = System.currentTimeMillis()
        p.addHistory(p.startTime, if (how == "auto" && p.endTime > p.startTime) minOf(now, p.endTime) else now, label)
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
        // If the scheduled start just came and the user had left, that already alerted.
        if (settle(c) && p.alerting) return
        if (!p.tracking) return
        if (p.active && p.endTime > 0 && System.currentTimeMillis() >= p.endTime) {
            // Pango already ended it by itself; nothing to remind about.
            stopParking(c, "auto")
            return
        }
        if (System.currentTimeMillis() - p.since < GRACE_MS) return
        if (p.scheduled) p.sp.edit().putBoolean("leftBefore", true).apply()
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
        if (settle(c)) return
        if (!p.tracking || !p.alerting) return
        if (p.active && p.endTime > 0 && System.currentTimeMillis() >= p.endTime) {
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
        p.sp.edit().putBoolean("leftBefore", false).apply()
        Reminder.cancel(c)
        Alerts.cancelAlert(c)
    }

    /** The user is on the way to Pango. Keep one more reminder in case the stop isn't seen. */
    fun onOpenPango(context: Context) {
        val c = context.applicationContext
        val p = Prefs(c)
        Alerts.cancelAlert(c)
        if (p.tracking && p.alerting) Reminder.schedule(c, p.repeatMinutes)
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
