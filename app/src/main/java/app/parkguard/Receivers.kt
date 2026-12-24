package app.parkguard

import android.app.Activity
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.content.IntentCompat
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent

/** The car's Bluetooth connected or disconnected. */
class BtReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        handle(context, intent)
    }

    companion object {
        fun handle(context: Context, intent: Intent) {
            val device = IntentCompat.getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            if (!Signals.isCar(context, device)) return
            val p = Prefs(context)
            when (intent.action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    p.carConnected = true
                    if (p.sigBt) ParkingManager.onSignal(context, "הטלפון התחבר עכשיו לרכב.")
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> p.carConnected = false
            }
        }
    }
}

/** Google's activity recognition says we started driving. */
class DriveReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!ActivityTransitionResult.hasResult(intent)) return
        val result = ActivityTransitionResult.extractResult(intent) ?: return
        val driving = result.transitionEvents.any {
            it.activityType == DetectedActivity.IN_VEHICLE &&
                it.transitionType == ActivityTransition.ACTIVITY_TRANSITION_ENTER
        }
        if (driving && Prefs(context).sigDrive) ParkingManager.onSignal(context, "זוהתה נסיעה.")
    }
}

/** We moved away from where parking started. */
class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return
        if (event.geofenceTransition == Geofence.GEOFENCE_TRANSITION_EXIT && Prefs(context).sigDistance) {
            ParkingManager.onSignal(context, "התרחקת יותר מ-${Prefs(context).distanceMeters} מטר מהחניה.")
        }
    }
}

/** Buttons on the notifications. */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            STOPPED -> ParkingManager.stopParking(context, "manual")
            STILL_PARKED -> ParkingManager.stillParked(context)
            TEST_DISMISS -> Alerts.cancelAlert(context)
            END_OK -> Alerts.cancelEnd(context)
        }
    }

    companion object {
        const val STOPPED = "app.parkguard.STOPPED"
        const val STILL_PARKED = "app.parkguard.STILL_PARKED"
        const val TEST_DISMISS = "app.parkguard.TEST_DISMISS"
        const val END_OK = "app.parkguard.END_OK"
    }
}

/** The "test leaving-parking alert" button in settings: the real alert, marked as a test. */
class TestAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Alerts.showAlert(context, "", 1, 1, test = true)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ParkingManager.onReminder(context)
    }
}

/** Pango's own end time for the parking has passed. */
class EndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val p = Prefs(context)
        if (p.active && !p.endManual && p.endTime > 0 && System.currentTimeMillis() >= p.endTime) {
            ParkingManager.stopParking(context, "auto")
        }
    }
}

/** The time a scheduled parking begins. */
class StartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Too early (e.g. the clock was changed): wait again.
        if (!ParkingManager.settle(context)) StartAlarm.schedule(context)
    }
}

/** A few minutes before the parking ends: a nudge to extend it in Pango if needed. */
class EndWarnReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val p = Prefs(context)
        val now = System.currentTimeMillis()
        if (p.active && p.endWarnMinutes > 0 && p.endTime > now) Alerts.showEndSoon(context)
    }
}

/** The "test end-of-parking alert" button in settings. */
class TestEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Alerts.showEndSoon(context, test = true)
}

/** After a reboot or an update, put the signals and alarms back if there is a parking, running or scheduled. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val p = Prefs(context)
        p.migrate()
        ParkingManager.settle(context)
        if (p.active && !p.endManual && p.endTime > 0 && System.currentTimeMillis() >= p.endTime) {
            ParkingManager.stopParking(context, "auto")
            return
        }
        if (p.tracking) {
            EndAlarm.schedule(context)
            StartAlarm.schedule(context)
            Alerts.showOngoing(context)
            Signals.refresh(context)
            if (p.alerting) Reminder.schedule(context, 1)
        }
    }
}

/** Invisible screen behind the "open Pango" button, so the tap can open Pango. */
class OpenPangoActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ParkingManager.onOpenPango(this)
        ParkingManager.launchPango(this)
        finish()
    }
}
