package app.parkguard

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.location.Location
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.format.DateUtils
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import app.parkguard.ui.HistoryItem
import app.parkguard.ui.MainActions
import app.parkguard.ui.MainScreen
import app.parkguard.ui.MainState
import app.parkguard.ui.ParkGuardTheme
import com.google.android.gms.location.LocationServices

class MainActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs
    private val handler = Handler(Looper.getMainLooper())
    private val tick = mutableIntStateOf(0)
    private val distanceText = mutableStateOf<String?>(null)

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key != "lastPangoSeen" && key != "captures") handler.post { tick.intValue++ }
    }
    private val ticker = object : Runnable {
        override fun run() {
            tick.intValue++
            updateDistance()
            handler.postDelayed(this, 20_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        prefs.migrate()
        Alerts.ensureChannels(this)
        val actions = MainActions(
            openPango = { ParkingManager.launchPango(this) },
            stopped = { ParkingManager.stopParking(this, "manual") },
            startManual = { ParkingManager.startParking(this, "manual") },
            settings = { startActivity(Intent(this, SettingsActivity::class.java)) },
            pickCar = { CarPicker.show(this) { tick.intValue++ } },
            setup = { startActivity(Intent(this, SetupActivity::class.java)) },
        )
        setContent {
            tick.intValue // re-read state on every tick or change
            ParkGuardTheme { MainScreen(buildState(this, distanceText.value), actions) }
        }
        if (!prefs.setupSeen) {
            prefs.setupSeen = true
            startActivity(Intent(this, SetupActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        prefs.sp.registerOnSharedPreferenceChangeListener(listener)
        handler.post(ticker)
    }

    override fun onPause() {
        prefs.sp.unregisterOnSharedPreferenceChangeListener(listener)
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    @SuppressLint("MissingPermission")
    private fun updateDistance() {
        if (!prefs.active || !prefs.hasLocation || !Perms.fineLocation(this)) { distanceText.value = null; return }
        try {
            LocationServices.getFusedLocationProviderClient(this).lastLocation.addOnSuccessListener { loc ->
                if (loc == null || !prefs.hasLocation) return@addOnSuccessListener
                val r = FloatArray(1)
                Location.distanceBetween(prefs.lat, prefs.lng, loc.latitude, loc.longitude, r)
                distanceText.value = "${r[0].toInt()} מ'"
            }
        } catch (e: Exception) { }
    }

    companion object {
        fun buildState(c: Context, distance: String?): MainState {
            val p = Prefs(c)
            val now = System.currentTimeMillis()
            val history = p.history().let { h ->
                (0 until minOf(h.length(), 4)).map { i ->
                    val o = h.getJSONObject(i)
                    val s = o.getLong("s")
                    HistoryItem(
                        DateUtils.getRelativeTimeSpanString(s, now, DateUtils.DAY_IN_MILLIS).toString(),
                        "${Alerts.time(s)} עד ${Alerts.time(o.getLong("e"))}",
                        o.optString("how")
                    )
                }
            }
            val car = if (p.carAddress.isEmpty()) null else p.carName.ifEmpty { p.carAddress }
            val missing = SetupActivity.missingCount(c)
            if (!p.active) return MainState(active = false, carName = car, history = history, missingSetup = missing)
            val min = ((now - p.startTime) / 60_000).coerceAtLeast(0)
            val frac = if (p.endTime > p.startTime) (now - p.startTime).toFloat() / (p.endTime - p.startTime) else 0f
            val bt = when {
                !p.sigBt -> "כבוי"
                !Perms.bt(c) -> "אין הרשאה"
                p.carConnected -> "מחובר"
                else -> "לא מחובר"
            }
            val drive = when {
                !p.sigDrive -> "כבוי"
                !Perms.activity(c) -> "אין הרשאה"
                else -> "לא זוהתה"
            }
            val distOk = p.sigDistance && p.hasLocation && Perms.fineLocation(c) && Perms.bgLocation(c)
            val dist = when {
                !p.sigDistance -> "כבוי"
                !Perms.fineLocation(c) || !Perms.bgLocation(c) -> "אין הרשאה"
                !p.hasLocation -> "אין מיקום"
                else -> distance ?: "פעיל"
            }
            return MainState(
                active = true,
                alerting = p.alerting,
                alertReason = p.alertReason,
                elapsed = "%d:%02d".format(min / 60, min % 60),
                startTime = Alerts.time(p.startTime),
                endTime = if (p.endTime > 0) Alerts.time(p.endTime) else null,
                fraction = frac,
                fromPango = p.source == "pango",
                btValue = bt, btOn = p.sigBt && Perms.bt(c),
                driveValue = drive, driveOn = p.sigDrive && Perms.activity(c),
                distValue = dist, distOn = distOk,
                carName = car,
                history = history,
                missingSetup = missing,
            )
        }
    }
}
