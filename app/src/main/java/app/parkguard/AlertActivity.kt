package app.parkguard

import android.app.KeyguardManager
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import app.parkguard.ui.AlertActions
import app.parkguard.ui.AlertScreen
import app.parkguard.ui.AlertState
import app.parkguard.ui.ParkGuardTheme

/** Full-screen alert over the lock screen, like an alarm clock. */
class AlertActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs
    private val test = mutableStateOf(false)
    /** Bumped when the parking changes under the open alert (a scheduled one began). */
    private val tick = mutableIntStateOf(0)

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        // Close once the alert has been handled anywhere (notification, app, or Pango seen stopped).
        if (!test.value && (key == "alerting" || key == "active" || key == "scheduled")) {
            if (!prefs.tracking || !prefs.alerting) finish() else tick.intValue++
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        test.value = intent.getBooleanExtra(EXTRA_TEST, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val actions = AlertActions(
            openPango = { openPango() },
            stopped = {
                if (test.value) Alerts.cancelAlert(this) else ParkingManager.stopParking(this, "manual")
                finish()
            },
            stillParked = {
                if (test.value) Alerts.cancelAlert(this) else ParkingManager.stillParked(this)
                finish()
            },
        )
        setContent {
            tick.intValue
            ParkGuardTheme { AlertScreen(state(test.value), actions) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        test.value = intent.getBooleanExtra(EXTRA_TEST, false)
    }

    override fun onResume() {
        super.onResume()
        if (!test.value && (!prefs.tracking || !prefs.alerting)) { finish(); return }
        prefs.sp.registerOnSharedPreferenceChangeListener(listener)
    }

    override fun onPause() {
        prefs.sp.unregisterOnSharedPreferenceChangeListener(listener)
        super.onPause()
    }

    private fun state(isTest: Boolean): AlertState {
        val now = System.currentTimeMillis()
        return if (isTest) AlertState(
            clock = Alerts.time(now), since = Alerts.time(now - 16 * 60_000L), endTime = null,
            reason = "הטלפון התחבר עכשיו לרכב.", repeatMinutes = prefs.repeatMinutes, test = true
        ) else AlertState(
            clock = Alerts.time(now), since = Alerts.time(prefs.startTime),
            endTime = if (prefs.endTime > 0) Alerts.time(prefs.endTime) else null,
            reason = prefs.alertReason, repeatMinutes = prefs.repeatMinutes, scheduled = prefs.scheduled
        )
    }

    private fun openPango() {
        if (test.value) Alerts.cancelAlert(this) else ParkingManager.onOpenPango(this)
        val km = getSystemService(KeyguardManager::class.java)
        if (km != null && km.isKeyguardLocked) {
            km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    ParkingManager.launchPango(this@AlertActivity)
                    finish()
                }
            })
        } else {
            ParkingManager.launchPango(this)
            finish()
        }
    }

    companion object {
        const val EXTRA_TEST = "test"
    }
}
