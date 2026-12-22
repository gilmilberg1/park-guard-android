package app.parkguard

import android.annotation.SuppressLint
import android.content.Intent
import android.content.SharedPreferences
import android.location.Location
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.format.DateUtils
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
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
        content = buildPage("Park Guard", null) {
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

    private fun wrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun full() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun renderActive() {
        val now = System.currentTimeMillis()
        val elapsedMin = ((now - prefs.startTime) / 60_000).coerceAtLeast(0)

        if (prefs.alerting) {
            val a = content.card(Ui.RED_D, Ui.RED)
            a.row(icon(IconView.Kind.BELL, Ui.RED, Ui.RED_D), "נראה שיצאת מהחניה", prefs.alertReason, titleColor = Ui.RED)
        }

        content.addView(pill("חניה פעילה", Ui.MINT_D, Ui.MINT, 14f), wrap().apply { topMargin = dp(4) })
        val timer = tv("%d:%02d".format(elapsedMin / 60, elapsedMin % 60), 96f, light = true, color = Ui.MINT)
        timer.includeFontPadding = false
        content.addView(timer, full().apply { topMargin = dp(6) })
        val sourceLine = if (prefs.source == "pango") "זוהתה לבד מפנגו" else "סימנת ידנית"
        content.text("התחילה ב-${Alerts.time(prefs.startTime)} · $sourceLine", 17f, color = Ui.INK)

        // Timeline to Pango's own end time.
        content.space(18)
        val frac = if (prefs.endTime > prefs.startTime)
            (now - prefs.startTime).toFloat() / (prefs.endTime - prefs.startTime) else 0f
        content.addView(TimelineView(this, frac), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)))
        val ends = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        ends.addView(tv(Alerts.time(prefs.startTime), 13f, color = Ui.SUB), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val endText = if (prefs.endTime > 0) "פנגו תסיים לבד ב-${Alerts.time(prefs.endTime)}" else "שעת סיום לא ידועה"
        ends.addView(tv(endText, 13f, color = Ui.SUB), wrap())
        content.addView(ends, full().apply { topMargin = dp(6) })

        // What is being watched right now.
        content.space(22)
        val tiles = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val bt = when {
            !prefs.sigBt -> "כבוי"
            !Perms.bt(this) -> "חסרה הרשאה"
            prefs.carConnected -> "מחובר"
            else -> "לא מחובר"
        }
        val drive = when {
            !prefs.sigDrive -> "כבוי"
            !Perms.activity(this) -> "חסרה הרשאה"
            else -> "לא זוהתה"
        }
        val distOk = prefs.sigDistance && prefs.hasLocation && Perms.fineLocation(this) && Perms.bgLocation(this)
        val dist = when {
            !prefs.sigDistance -> "כבוי"
            !Perms.fineLocation(this) || !Perms.bgLocation(this) -> "חסרה הרשאה"
            !prefs.hasLocation -> "אין מיקום"
            else -> "…"
        }
        tiles.addView(tile(IconView.Kind.BT, "רכב", bt, prefs.carConnected), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        tiles.addView(tile(IconView.Kind.GAUGE, "נסיעה", drive, false), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val distTile = tile(IconView.Kind.DISTANCE, "מרחק", dist, distOk)
        tiles.addView(distTile, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(tiles, full())
        if (distOk) { distanceView = distTile.getChildAt(2) as? TextView; updateDistance() }

        content.space(18)
        val info = content.card(Ui.SURF)
        info.row(icon(IconView.Kind.BELL, Ui.AMBER), "אזכיר לך ברגע שתתחבר לרכב או תתחיל לנסוע")

        content.space(6)
        content.button("פתח את פנגו", BtnKind.PRIMARY, heightDp = 60) { ParkingManager.launchPango(this) }
        content.button("עצרתי את החניה", BtnKind.OUTLINE) { ParkingManager.stopParking(this, "manual") }
    }

    /** A round status: icon in a ring, a label and a value. */
    private fun tile(kind: IconView.Kind, label: String, value: String, on: Boolean): LinearLayout {
        val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        t.addView(RingIconView(this, kind, if (on) Ui.MINT else Ui.SUB, on), LinearLayout.LayoutParams(dp(84), dp(84)))
        t.addView(tv(label, 13f, color = Ui.SUB, center = true), full().apply { topMargin = dp(8) })
        t.addView(tv(value, 15f, bold = true, center = true), full())
        return t
    }

    private fun renderIdle() {
        val hero = FrameLayout(this)
        hero.addView(RingIconView(this, IconView.Kind.P, Ui.SURF2, false), FrameLayout.LayoutParams(dp(200), dp(200), Gravity.CENTER))
        content.addView(hero, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220)).apply { topMargin = dp(10) })
        content.text("אין חניה פעילה", 26f, bold = true, center = true, topDp = 10)
        content.text("מוכן לזהות כשתפעיל חניה בפנגו", 16f, color = Ui.SUB, center = true)
        content.space(22)
        content.button("התחלתי חניה (סימון ידני)", BtnKind.OUTLINE) { ParkingManager.startParking(this, "manual") }
        content.text("לגיבוי, אם הזיהוי פספס. יש גם כפתור \"חניה בפנגו\" בווילון ההתראות.", 12f, color = Ui.MUTED, center = true)
    }

    private fun renderCar() {
        content.section("הרכב שלי")
        val c = content.card()
        val name = if (prefs.carAddress.isEmpty()) "לא נבחר רכב" else prefs.carName.ifEmpty { prefs.carAddress }
        val sub = if (prefs.carAddress.isEmpty()) "בינתיים אזהה מכשיר רכב לבד. עדיף לבחור." else "בלוטות' של הרכב"
        c.row(icon(IconView.Kind.CAR, Ui.MINT), name, sub, smallButton(if (prefs.carAddress.isEmpty()) "בחר" else "שנה", filled = false) {
            CarPicker.show(this) { render() }
        })
    }

    private fun renderHistory() {
        val h = prefs.history()
        if (h.length() == 0) return
        content.section("חניות אחרונות")
        for (i in 0 until minOf(h.length(), 5)) {
            val o = h.getJSONObject(i)
            val s = o.getLong("s")
            val e = o.getLong("e")
            val day = DateUtils.getRelativeTimeSpanString(s, System.currentTimeMillis(), DateUtils.DAY_IN_MILLIS).toString()
            val c = content.card(padDp = 16)
            c.row(null, day, o.optString("how"), tv("${Alerts.time(s)}–${Alerts.time(e)}", 15f, color = Ui.MINT))
        }
    }

    private fun renderHealth() {
        content.space(8)
        val missing = SetupActivity.missingCount(this)
        if (missing == 0) {
            content.text("כל ההגדרות תקינות", 13f, color = Ui.MUTED, center = true)
        } else {
            val t = content.text("חסרות $missing הגדרות. לחץ כאן להשלמה", 15f, bold = true, color = Ui.AMBER, center = true)
            t.setPadding(0, dp(8), 0, dp(8))
            t.setOnClickListener { startActivity(Intent(this, SetupActivity::class.java)) }
        }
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
                if (distanceView === target) target.text = "${r[0].toInt()} מ'"
            }
        } catch (e: Exception) { }
    }
}
