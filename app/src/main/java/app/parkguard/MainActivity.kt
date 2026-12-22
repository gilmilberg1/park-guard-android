package app.parkguard

import android.annotation.SuppressLint
import android.content.Intent
import android.content.SharedPreferences
import android.location.Location
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.format.DateUtils
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.location.LocationServices

class MainActivity : AppCompatActivity() {
    private lateinit var content: LinearLayout
    private lateinit var prefs: Prefs
    private val handler = Handler(Looper.getMainLooper())
    private var distanceView: TextView? = null

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key != "lastPangoSeen" && key != "captures") handler.post { render() }
    }
    private val ticker = object : Runnable {
        override fun run() {
            render()
            handler.postDelayed(this, 30_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        prefs.migrate()
        Alerts.ensureChannels(this)
        content = buildPage("Park Guard", "שומר שלא תשכח את פנגו") {
            startActivity(Intent(this, SettingsActivity::class.java))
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

    private fun render() {
        content.removeAllViews()
        distanceView = null
        if (prefs.active) renderActive() else renderIdle()
        renderCar()
        renderHistory()
        renderHealth()
    }

    private fun renderActive() {
        val minutes = ((System.currentTimeMillis() - prefs.startTime) / 60_000).coerceAtLeast(0)
        if (prefs.alerting) {
            val a = content.card(Ui.RED_L, Ui.RED_B)
            a.row("🔔", "נראה שיצאת מהחניה", prefs.alertReason, titleColor = Ui.RED)
        }
        val c = content.card(Ui.GREEN_L, Ui.GREEN_B)
        c.row("🅿️", "חניה פעילה בפנגו", "התחילה ב-${Alerts.time(prefs.startTime)} · לפני ${ago(minutes)}", titleColor = Ui.GREEN)
        if (prefs.endTime > 0) c.row("⏰", "פנגו תסיים אותה לבד ב-${Alerts.time(prefs.endTime)}")
        c.divider()
        val where = if (prefs.hasLocation) "מקום החניה נשמר" else "מקום החניה לא נשמר (צריך הרשאת מיקום)"
        c.row("📍", where)
        val how = if (prefs.source == "pango") "זוהה לבד מהמסך של פנגו" else "סימנת ידנית"
        c.row(if (prefs.source == "pango") "👀" else "✋", how)

        content.section("מה אני בודק עכשיו")
        val s = content.card()
        val bt = when {
            !prefs.sigBt -> "כבוי בהגדרות"
            !Perms.bt(this) -> "חסרה הרשאה"
            prefs.carConnected -> "מחובר"
            else -> "לא מחובר"
        }
        s.row("🚗", "בלוטות' של הרכב", null, status(bt, prefs.sigBt && Perms.bt(this)))
        s.divider()
        val drive = when {
            !prefs.sigDrive -> "כבוי בהגדרות"
            !Perms.activity(this) -> "חסרה הרשאה"
            else -> "פעיל"
        }
        s.row("🚦", "זיהוי נסיעה (גוגל)", null, status(drive, prefs.sigDrive && Perms.activity(this)))
        s.divider()
        val distOk = prefs.sigDistance && prefs.hasLocation && Perms.bgLocation(this)
        val distLabel = when {
            !prefs.sigDistance -> "כבוי בהגדרות"
            !Perms.fineLocation(this) || !Perms.bgLocation(this) -> "חסרה הרשאה"
            !prefs.hasLocation -> "אין מיקום"
            else -> "מעל ${prefs.distanceMeters} מ'"
        }
        val distStatus = status(distLabel, distOk)
        s.row("📏", "מרחק מהחניה", null, distStatus)
        if (distOk) { distanceView = distStatus; updateDistance() }

        val info = content.card(Ui.AMBER_L, Ui.AMBER_B)
        info.row("🔔", "ברגע שהטלפון יתחבר לרכב או שתתחיל לנסוע, תקפוץ התראה.")

        content.space(6)
        content.button("פתח את פנגו") { ParkingManager.launchPango(this) }
        content.button("סיימתי, כבר עצרתי את החניה", BtnKind.OUTLINE) {
            ParkingManager.stopParking(this, "manual")
        }
    }

    private fun renderIdle() {
        val c = content.card()
        c.text("🅿️", 44f, center = true)
        c.text("אין חניה פעילה", 24f, bold = true, color = Ui.SUB, center = true)
        c.text("כשתפעיל חניה בפנגו, אזהה את זה לבד.", 16f, color = Ui.SUB, center = true, topDp = 4)
        content.space(4)
        content.button("התחלתי חניה (סימון ידני)", BtnKind.TONAL) {
            ParkingManager.startParking(this, "manual")
        }
        content.text("לגיבוי, אם הזיהוי האוטומטי פספס. יש גם כפתור \"חניה בפנגו\" בווילון ההתראות.", 13f, color = Ui.MUTED, center = true)
    }

    private fun renderCar() {
        content.section("הרכב שלי")
        val c = content.card()
        val name = if (prefs.carAddress.isEmpty()) "לא נבחר רכב" else prefs.carName.ifEmpty { prefs.carAddress }
        val sub = if (prefs.carAddress.isEmpty()) "בינתיים אזהה מכשיר רכב לבד. עדיף לבחור." else "בלוטות' של הרכב"
        c.row("🚗", name, sub, smallButton(if (prefs.carAddress.isEmpty()) "בחר" else "שנה", filled = false) {
            CarPicker.show(this) { render() }
        })
    }

    private fun renderHistory() {
        val h = prefs.history()
        if (h.length() == 0) return
        content.section("חניות אחרונות")
        val c = content.card()
        for (i in 0 until minOf(h.length(), 5)) {
            val o = h.getJSONObject(i)
            val s = o.getLong("s")
            val e = o.getLong("e")
            val day = DateUtils.getRelativeTimeSpanString(s, System.currentTimeMillis(), DateUtils.DAY_IN_MILLIS).toString()
            c.row(null, day, o.optString("how"), tv("${Alerts.time(s)} עד ${Alerts.time(e)}", 15f, color = Ui.INK))
            if (i < minOf(h.length(), 5) - 1) c.divider()
        }
    }

    private fun renderHealth() {
        content.space(8)
        val missing = SetupActivity.missingCount(this)
        if (missing == 0) {
            content.text("כל ההרשאות תקינות", 14f, color = Ui.GREEN, center = true)
        } else {
            val t = content.text("חסרות $missing הגדרות. לחץ כאן להשלמה", 15f, bold = true, color = Ui.AMBER, center = true)
            t.setPadding(0, dp(8), 0, dp(8))
            t.setOnClickListener { startActivity(Intent(this, SetupActivity::class.java)) }
        }
    }

    private fun status(label: String, ok: Boolean): TextView =
        pill(label, if (ok) Ui.GREEN_L else 0xFFEBEEF2.toInt(), if (ok) Ui.GREEN else Ui.SUB)

    private fun ago(min: Long): String = when {
        min < 1 -> "פחות מדקה"
        min == 1L -> "דקה"
        min < 60 -> "$min דקות"
        else -> "${min / 60} שע' ו-${min % 60} דק'"
    }

    @SuppressLint("MissingPermission")
    private fun updateDistance() {
        if (!Perms.fineLocation(this)) return
        val target = distanceView ?: return
        try {
            LocationServices.getFusedLocationProviderClient(this).lastLocation.addOnSuccessListener { loc ->
                if (loc == null || !prefs.hasLocation) return@addOnSuccessListener
                val r = FloatArray(1)
                Location.distanceBetween(prefs.lat, prefs.lng, loc.latitude, loc.longitude, r)
                if (distanceView === target) target.text = "${r[0].toInt()} מטר"
            }
        } catch (e: Exception) { }
    }
}
