package app.parkguard

import android.app.KeyguardManager
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

/** Full-screen alert over the lock screen, like an alarm clock. */
class AlertActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        // Close once the alert has been handled anywhere (notification, app, or Pango seen stopped).
        if ((key == "alerting" || key == "active") && (!prefs.active || !prefs.alerting)) finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        render()
    }

    override fun onResume() {
        super.onResume()
        if (!prefs.active || !prefs.alerting) { finish(); return }
        prefs.sp.registerOnSharedPreferenceChangeListener(listener)
    }

    override fun onPause() {
        prefs.sp.unregisterOnSharedPreferenceChangeListener(listener)
        super.onPause()
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(0xFF08080A.toInt())
            setPadding(dp(24), dp(40), dp(24), dp(28))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            fitsSystemWindows = true
        }
        root.addView(tv(Alerts.time(System.currentTimeMillis()), 22f, light = true, color = Ui.INK, center = true),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val hero = FrameLayout(this)
        hero.addView(PulseView(this), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val circle = FrameLayout(this).apply { background = rounded(Ui.RED, dp(60).toFloat()) }
        circle.addView(icon(IconView.Kind.CAR, Ui.ON_ACCENT, Ui.RED),
            FrameLayout.LayoutParams(dp(64), dp(64), Gravity.CENTER))
        hero.addView(circle, FrameLayout.LayoutParams(dp(120), dp(120), Gravity.CENTER))
        root.addView(hero, LinearLayout.LayoutParams(dp(280), dp(280)).apply { topMargin = dp(24) })

        root.addView(tv("יצאת מהחניה?", 36f, bold = true, center = true),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) })
        root.addView(tv("החניה בפנגו עדיין פעילה", 18f, color = Ui.SUB, center = true))
        val since = "מ-${Alerts.time(prefs.startTime)}" + if (prefs.endTime > 0) " · פנגו תסיים לבד ב-${Alerts.time(prefs.endTime)}" else ""
        root.addView(tv(since, 16f, color = Ui.SUB, center = true))
        if (prefs.alertReason.isNotEmpty()) root.addView(tv(prefs.alertReason, 16f, color = Ui.SUB, center = true))

        root.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        val buttons = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        buttons.button("פתח את פנגו", BtnKind.DANGER, heightDp = 64) { openPango() }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        right.button("עצרתי", BtnKind.QUIET) {
            ParkingManager.stopParking(this, "manual"); finish()
        }
        left.button("עדיין חונה", BtnKind.QUIET) {
            ParkingManager.stillParked(this); finish()
        }
        row.addView(right, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
        row.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) })
        buttons.addView(row)
        buttons.text("אם לא תבחר, אזכיר שוב בעוד ${prefs.repeatMinutes} דקות", 14f, color = Ui.MUTED, center = true, topDp = 4)
        root.addView(buttons, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(root)
    }

    private fun openPango() {
        ParkingManager.onOpenPango(this)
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
}
