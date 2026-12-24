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
import app.parkguard.ui.GeoPoint
import app.parkguard.ui.HistoryItem
import app.parkguard.ui.MainActions
import app.parkguard.ui.MainScreen
import app.parkguard.ui.MainState
import app.parkguard.ui.ParkGuardTheme
import app.parkguard.ui.paletteFor
import com.google.android.gms.location.LocationServices

class MainActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs
    private val handler = Handler(Looper.getMainLooper())
    private val tick = mutableIntStateOf(0)
    private val distanceText = mutableStateOf<String?>(null)
    private val here = mutableStateOf<GeoPoint?>(null)

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key != "lastPangoSeen" && key != "captures") handler.post { tick.intValue++ }
    }
    private val ticker = object : Runnable {
        override fun run() {
            ParkingManager.settle(this@MainActivity)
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
            pickCar = { CarPicker.menu(this) { tick.intValue++ } },
            setup = { startActivity(Intent(this, SetupActivity::class.java)) },
            testAlert = { TestAlert.schedule(this) },
            learn = { startActivity(Intent(this, LearnActivity::class.java)) },
            setEnd = { pickEndTime() },
        )
        setContent {
            tick.intValue // re-read state on every tick or change
            ParkGuardTheme(paletteFor(prefs.themeMode)) { MainScreen(buildState(this, distanceText.value, here.value), actions) }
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

    /** Asks when the parking ends (when Pango showed no end time), for the "ends soon" alert. */
    private fun pickEndTime() {
        val now = java.util.Calendar.getInstance()
        val start = if (prefs.endTime > System.currentTimeMillis()) java.util.Calendar.getInstance().apply { timeInMillis = prefs.endTime }
        else (now.clone() as java.util.Calendar).apply { add(java.util.Calendar.HOUR_OF_DAY, 1) }
        android.app.TimePickerDialog(this, { _, h, m ->
            val t = (now.clone() as java.util.Calendar).apply {
                set(java.util.Calendar.HOUR_OF_DAY, h); set(java.util.Calendar.MINUTE, m)
                set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) add(java.util.Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
            ParkingManager.setEndTime(this, t, manual = true)
            tick.intValue++
        }, start.get(java.util.Calendar.HOUR_OF_DAY), start.get(java.util.Calendar.MINUTE), true).apply {
            setTitle("מתי החניה נגמרת?")
        }.show()
    }

    /** Reads the phone's last known place (no GPS of its own, so no extra battery) for the map and the distance. */
    @SuppressLint("MissingPermission")
    private fun updateDistance() {
        if (!Perms.fineLocation(this)) { distanceText.value = null; return }
        try {
            LocationServices.getFusedLocationProviderClient(this).lastLocation.addOnSuccessListener { loc ->
                if (loc == null) return@addOnSuccessListener
                here.value = GeoPoint(loc.latitude, loc.longitude)
                if (!prefs.tracking || !prefs.hasLocation) { distanceText.value = null; return@addOnSuccessListener }
                val r = FloatArray(1)
                Location.distanceBetween(prefs.lat, prefs.lng, loc.latitude, loc.longitude, r)
                distanceText.value = "${r[0].toInt()} מ'"
            }
        } catch (e: Exception) { }
    }

    companion object {
        fun buildState(c: Context, distance: String?, here: GeoPoint? = null): MainState {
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
            val car = if (p.carAddress.isEmpty()) null else p.carLabel()
            val missing = SetupActivity.missingCount(c)
            val cal = java.util.Calendar.getInstance()
            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val greeting = when (hour) {
                in 5..11 -> "בוקר טוב"
                in 12..16 -> "צהריים טובים"
                in 17..20 -> "ערב טוב"
                else -> "לילה טוב"
            }
            // This week's parkings (Sunday to today).
            val today = cal.get(java.util.Calendar.DAY_OF_WEEK) - 1
            val weekStart = (cal.clone() as java.util.Calendar).apply {
                add(java.util.Calendar.DAY_OF_YEAR, -today)
                set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
            }.timeInMillis
            val perDay = FloatArray(7)
            var count = 0
            var alerts = 0
            var totalMin = 0L
            val h = p.history()
            for (i in 0 until h.length()) {
                val o = h.getJSONObject(i)
                val st = o.getLong("s")
                if (st < weekStart) continue
                val mins = ((o.getLong("e") - st) / 60_000).coerceAtLeast(0)
                val day = ((st - weekStart) / 86_400_000L).toInt().coerceIn(0, 6)
                perDay[day] += mins.toFloat()
                count++
                totalMin += mins
                if (o.optString("how").contains("התראה")) alerts++
            }
            val maxDay = perDay.maxOrNull()?.takeIf { it > 0f } ?: 1f
            val extra = MainState(
                active = false, carName = car, carConnected = p.carConnected, history = history, missingSetup = missing,
                greeting = greeting,
                a11yOn = PangoAccessibilityService.isEnabled(c),
                btReady = Perms.bt(c) && p.carAddress.isNotEmpty(),
                locReady = Perms.fineLocation(c) && Perms.bgLocation(c),
                weekCount = count, weekAlerts = alerts,
                weekTime = "%d:%02d".format(totalMin / 60, totalMin % 60),
                weekBars = perDay.map { it / maxDay },
                todayIndex = today,
                pin = if (p.hasLocation) GeoPoint(p.lat, p.lng) else null,
                here = here,
                radiusM = p.distanceMeters,
            )
            if (!p.tracking) return extra
            val min = ((now - p.startTime) / 60_000).coerceAtLeast(0)
            val frac = if (p.scheduled) ((now - p.since).toFloat() / (p.startTime - p.since).coerceAtLeast(1L)).coerceIn(0f, 1f)
            else if (p.endTime > p.startTime) (now - p.startTime).toFloat() / (p.endTime - p.startTime) else 0f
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
            return extra.copy(
                active = p.active,
                scheduled = p.scheduled,
                startDay = Alerts.dayWord(p.startTime, now),
                sinceTime = Alerts.time(p.since),
                waitText = if (p.scheduled) app.parkguard.ui.waitText(p.startTime - now) else "",
                alerting = p.alerting,
                alertReason = p.alertReason,
                elapsed = "%d:%02d".format(min / 60, min % 60),
                startTime = Alerts.time(p.startTime),
                endTime = if (p.endTime > 0) Alerts.time(p.endTime) else null,
                endManual = p.endManual,
                fraction = frac,
                fromPango = p.source == "pango",
                btValue = bt, btOn = p.sigBt && Perms.bt(c),
                driveValue = drive, driveOn = p.sigDrive && Perms.activity(c),
                distValue = dist, distOn = distOk,
            )
        }
    }
}
