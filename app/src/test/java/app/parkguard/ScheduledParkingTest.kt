package app.parkguard

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** A parking that Pango starts later, from the moment it is set until it is cancelled, ends, or begins without the car. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ScheduledParkingTest {
    private val c get() = ApplicationProvider.getApplicationContext<Application>()
    private val p get() = Prefs(c)
    private val min = 60_000L
    private val real get() = System.currentTimeMillis()

    @Before fun clean() { p.sp.edit().clear().commit() }

    private fun alarmTimes() = shadowOf(c.getSystemService(AlarmManager::class.java)).scheduledAlarms.map { it.triggerAtTime }
    private fun shown(id: Int) = shadowOf(c.getSystemService(NotificationManager::class.java)).getNotification(id)
    private fun title(id: Int) = shown(id)?.extras?.getCharSequence("android.title")?.toString().orEmpty()

    /** Scheduled 10 minutes ago, to start in an hour and end two hours after. */
    private fun set(): Long {
        val start = real + 60 * min
        ParkingManager.schedule(c, start, start + 120 * min, now = real - 10 * min)
        return start
    }

    @Test fun waitsWithoutPaying() {
        val start = set()
        assertTrue(p.scheduled)
        assertFalse(p.active)
        assertTrue(alarmTimes().contains(start))
        assertTrue(title(Alerts.ID_ONGOING).startsWith("חניה מתוזמנת"))
        val s = MainActivity.buildState(c, null)
        assertTrue(s.scheduled && s.parked && !s.active)
    }

    @Test fun beginsByItself() {
        val start = set()
        assertFalse(ParkingManager.settle(c, start - 1))
        assertTrue(ParkingManager.settle(c, start))
        assertTrue(p.active && !p.scheduled && !p.alerting)
        assertEquals(start, p.startTime)
        assertEquals(start + 120 * min, p.endTime)
        // The usual warning, 15 minutes before the end.
        assertTrue(alarmTimes().contains(start + 105 * min))
        assertTrue(title(Alerts.ID_ONGOING).startsWith("חניה פעילה"))
    }

    @Test fun leavingBeforeAlertsToCancel() {
        set()
        ParkingManager.onSignal(c, "הטלפון התחבר עכשיו לרכב.")
        assertTrue(p.scheduled && p.alerting && p.leftBefore)
        assertEquals("נסעת לפני שהחניה התחילה", title(Alerts.ID_ALERT))
        // Cancelled in Pango: all quiet, and nothing in the history, because nothing was paid.
        ParkingManager.stopParking(c, "pango")
        assertFalse(p.tracking || p.alerting)
        assertEquals(null, shown(Alerts.ID_ALERT))
        assertEquals(null, shown(Alerts.ID_ONGOING))
        assertEquals(0, p.history().length())
    }

    @Test fun justAfterSchedulingIsQuiet() {
        val start = real + 60 * min
        ParkingManager.schedule(c, start, 0L)
        ParkingManager.onSignal(c, "הטלפון התחבר עכשיו לרכב.")
        assertFalse(p.alerting)
    }

    @Test fun ignoredAlertThenItBegins() {
        val start = set()
        ParkingManager.onSignal(c, "הטלפון התחבר עכשיו לרכב.")
        p.alerting = false // the reminders ran out
        ParkingManager.settle(c, start)
        assertTrue(p.active && p.alerting && p.hadAlert)
        assertEquals("נראה שיצאת מהחניה", title(Alerts.ID_ALERT))
    }

    @Test fun stillParkedThenItBeginsQuietly() {
        val start = set()
        ParkingManager.onSignal(c, "התרחקת יותר מ-300 מטר מהחניה.")
        ParkingManager.stillParked(c)
        ParkingManager.settle(c, start)
        assertTrue(p.active && !p.alerting)
    }

    @Test fun phoneOffForAllOfIt() {
        val start = real - 180 * min
        ParkingManager.schedule(c, start, start + 60 * min, now = start - 60 * min)
        BootReceiver().onReceive(c, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertFalse(p.tracking)
        val h = p.history().getJSONObject(0)
        assertEquals(start, h.getLong("s"))
        assertEquals(start + 60 * min, h.getLong("e"))
    }

    @Test fun rebootWhileWaiting() {
        val start = set()
        shadowOf(c.getSystemService(AlarmManager::class.java)).scheduledAlarms.clear()
        BootReceiver().onReceive(c, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        assertTrue(p.scheduled)
        assertTrue(alarmTimes().contains(start))
    }

    @Test fun misreadAsRunningIsPutRight() {
        ParkingManager.startParking(c, "pango")
        val start = real + 60 * min
        ParkingManager.schedule(c, start, start + 120 * min)
        assertTrue(p.scheduled && !p.active)
        assertEquals(0, p.history().length())
    }

    @Test fun oldParkingClosesWhenANewOneIsScheduled() {
        ParkingManager.startParking(c, "pango")
        p.sp.edit().putLong("since", real - 90 * min).putLong("startTime", real - 90 * min).commit()
        val start = real + 60 * min
        ParkingManager.schedule(c, start, 0L)
        assertTrue(p.scheduled)
        assertEquals(1, p.history().length())
    }

    @Test fun lateScreenDoesNotUndoTheStart() {
        val start = real - 5 * min
        ParkingManager.schedule(c, start, start + 120 * min, now = start - 60 * min)
        ParkingManager.settle(c)
        ParkingManager.schedule(c, start + 24 * 60 * min, 0L)
        assertTrue(p.active && !p.scheduled)
        assertEquals(start, p.startTime)
    }

    @Test fun falseCancelKeepsThePlace() {
        val start = set()
        p.lat = 32.0; p.lng = 34.7; p.hasLocation = true
        ParkingManager.stopParking(c, "pango")
        assertFalse(p.tracking)
        ParkingManager.schedule(c, start, start + 120 * min)
        assertTrue(p.scheduled && p.hasLocation)
    }

    @Test fun laterNormalParking() {
        set()
        ParkingManager.stopParking(c, "manual")
        ParkingManager.startParking(c, "pango")
        assertTrue(p.active && !p.scheduled)
        assertEquals(0L, p.endTime)
        assertTrue(real - p.startTime < min)
        shadowOf(Looper.getMainLooper()).idle()
        ParkingManager.stopParking(c, "manual")
        assertEquals(1, p.history().length())
    }

    /** An active parking from 1.9 has none of the new fields; the update must leave it as it is. */
    @Test fun updateKeepsAnActiveParking() {
        val start = real - 30 * min
        p.sp.edit().putBoolean("active", true).putLong("startTime", start).putLong("endTime", start + 90 * min)
            .putString("source", "pango").commit()
        BootReceiver().onReceive(c, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        assertTrue(p.active && !p.scheduled)
        assertEquals(start, p.startTime)
        assertEquals(start, p.since)
        ParkingManager.onSignal(c, "הטלפון התחבר עכשיו לרכב.")
        assertTrue(p.alerting)
    }
}
