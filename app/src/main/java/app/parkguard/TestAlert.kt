package app.parkguard

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.widget.Toast

/** Fires the real leaving-parking alert in 10 seconds, marked as a test, so it can be seen on the lock screen too. */
object TestAlert {
    fun schedule(c: Context) {
        if (!Perms.notifications(c)) {
            Toast.makeText(c, "צריך קודם לאשר התראות בהגדרה הראשונה", Toast.LENGTH_LONG).show()
            return
        }
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(c, 50, Intent(c, TestAlertReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val at = SystemClock.elapsedRealtime() + 10_000L
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi)
        else am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi)
        Toast.makeText(c, "ההתראה תקפוץ בעוד 10 שניות. אפשר לנעול את המסך.", Toast.LENGTH_LONG).show()
    }

    /** The end-of-parking alert in 5 seconds, marked as a test. */
    fun scheduleEnd(c: Context) {
        if (!Perms.notifications(c)) {
            Toast.makeText(c, "צריך קודם לאשר התראות בהגדרה הראשונה", Toast.LENGTH_LONG).show()
            return
        }
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(c, 51, Intent(c, TestEndReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + 5_000L, pi)
        Toast.makeText(c, "ההתראה תקפוץ בעוד כמה שניות.", Toast.LENGTH_LONG).show()
    }
}
