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
import app.parkguard.ui.paletteFor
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
            testLeave = { TestAlert.schedule(this) },
            testEnd = { TestAlert.scheduleEnd(this) },
            chooseEndWarn = {
                val options = listOf(0, 5, 10, 15, 30)
                AlertDialog.Builder(this)
                    .setTitle("להתריע לפני שהחניה נגמרת")
                    .setItems(options.map { if (it == 0) "לא להתריע" else "$it דקות לפני" }.toTypedArray()) { _, i ->
                        prefs.endWarnMinutes = options[i]
                        EndAlarm.schedule(this)
                        tick.intValue++
                    }
                    .show()
            },
            back = { finish() },
            setTheme = { prefs.themeMode = it; tick.intValue++ },
        )
        setContent {
            tick.intValue
            ParkGuardTheme(paletteFor(prefs.themeMode)) { SettingsScreen(state(), a) }
        }
    }

    override fun onResume() {
        super.onResume()
        tick.intValue++
    }

    private fun state() = SettingsState(
        sigBt = prefs.sigBt, sigDrive = prefs.sigDrive, sigDistance = prefs.sigDistance,
        carName = if (prefs.carAddress.isEmpty()) null else prefs.carLabel(), distance = prefs.distanceMeters,
        repeatMinutes = prefs.repeatMinutes, maxRepeats = prefs.maxRepeats,
        version = try { packageManager.getPackageInfo(packageName, 0).versionName ?: "" } catch (e: Exception) { "" },
        active = prefs.active,
        themeMode = prefs.themeMode,
        endWarnMinutes = prefs.endWarnMinutes,
    )

    private fun choose(title: String, options: List<Int>, suffix: String, onPick: (Int) -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(options.map { "$it$suffix" }.toTypedArray()) { _, i -> onPick(options[i]); tick.intValue++ }
            .show()
    }
}
