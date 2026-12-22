package app.parkguard

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.mutableIntStateOf
import app.parkguard.ui.ParkGuardTheme
import app.parkguard.ui.SettingsActions
import app.parkguard.ui.SettingsScreen
import app.parkguard.ui.SettingsState

class SettingsActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs
    private val tick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        val a = SettingsActions(
            setBt = { prefs.sigBt = it; tick.intValue++ },
            setDrive = { prefs.sigDrive = it; Signals.refresh(this); tick.intValue++ },
            setDistance = { prefs.sigDistance = it; Signals.refresh(this); tick.intValue++ },
            chooseDistance = { choose("מרחק להתראה", listOf(200, 300, 500, 1000), " מטר") { prefs.distanceMeters = it; Signals.refresh(this) } },
            chooseRepeat = { choose("לחזור על ההתראה כל", listOf(1, 2, 3, 5, 10), " דקות") { prefs.repeatMinutes = it } },
            chooseMax = { choose("מספר התראות מקסימלי", listOf(3, 5, 10, 20), "") { prefs.maxRepeats = it } },
            sound = {
                try {
                    startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
                } catch (e: Exception) { }
            },
            learn = { startActivity(Intent(this, LearnActivity::class.java)) },
            setup = { startActivity(Intent(this, SetupActivity::class.java)) },
            testLeave = { scheduleTestAlert() },
            back = { finish() },
        )
        setContent {
            tick.intValue
            ParkGuardTheme { SettingsScreen(state(), a) }
        }
    }

    override fun onResume() {
        super.onResume()
        tick.intValue++
    }

    private fun state() = SettingsState(
        sigBt = prefs.sigBt, sigDrive = prefs.sigDrive, sigDistance = prefs.sigDistance,
        carName = prefs.carName.ifEmpty { null }, distance = prefs.distanceMeters,
        repeatMinutes = prefs.repeatMinutes, maxRepeats = prefs.maxRepeats,
        version = try { packageManager.getPackageInfo(packageName, 0).versionName ?: "" } catch (e: Exception) { "" },
        active = prefs.active,
    )

    /** Fires the real leaving-parking alert in 10 seconds, so it can be seen on the lock screen too. */
    private fun scheduleTestAlert() {
        if (!Perms.notifications(this)) {
            Toast.makeText(this, "צריך קודם לאשר התראות בהגדרה הראשונה", Toast.LENGTH_LONG).show()
            return
        }
        val am = getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(this, 50, Intent(this, TestAlertReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val at = SystemClock.elapsedRealtime() + 10_000L
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi)
        else am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi)
        Toast.makeText(this, "ההתראה תקפוץ בעוד 10 שניות. אפשר לנעול את המסך.", Toast.LENGTH_LONG).show()
    }

    private fun choose(title: String, options: List<Int>, suffix: String, onPick: (Int) -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(options.map { "$it$suffix" }.toTypedArray()) { _, i -> onPick(options[i]); tick.intValue++ }
            .show()
    }
}
