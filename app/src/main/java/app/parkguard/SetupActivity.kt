package app.parkguard

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.material.progressindicator.LinearProgressIndicator

class SetupActivity : AppCompatActivity() {
    private lateinit var content: LinearLayout
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        Alerts.ensureChannels(this)
        content = buildPage("הגדרה ראשונה", "פעם אחת, ואז הכל אוטומטי", null)
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        render()
    }

    private fun render() {
        content.removeAllViews()
        val st = status(this)
        val done = st.count { it }
        content.text("$done מתוך ${st.size} מוכנים", 16f, bold = true, color = Ui.MINT)
        val bar = LinearProgressIndicator(this).apply {
            max = st.size
            setProgressCompat(done, false)
            trackCornerRadius = dp(4)
            trackThickness = dp(8)
            setIndicatorColor(Ui.MINT)
            trackColor = Ui.SURF2
            layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        }
        content.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6); bottomMargin = dp(14)
        })

        step(st[0], IconView.Kind.BELL, "התראות", "כדי שההתראה תקפוץ עם צליל ורטט") { askNotifications() }

        step(st[1], IconView.Kind.EYE, "קריאת מסך (נגישות)",
            "קורא רק את המסך של פנגו, שום אפליקציה אחרת. במסך שייפתח: אפליקציות שהורדו ← Park Guard ← הפעל.") {
            openSafe(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        if (!st[1]) {
            val hint = content.card(Ui.SURF, 0, 14)
            hint.text("אם כתוב \"הגדרה מוגבלת\" ואי אפשר להפעיל: פתח את פרטי האפליקציה, לחץ על שלוש הנקודות למעלה, בחר \"אפשר הגדרות מוגבלות\", וחזור לכאן.", 14f, color = Ui.SUB)
            hint.space(8)
            hint.addView(smallButton("פתח פרטי אפליקציה", filled = false) { openAppDetails() })
        }

        step(st[2], IconView.Kind.CAR, "בחירת הרכב", carSub()) { CarPicker.show(this) { render() } }

        step(st[3], IconView.Kind.PIN, "מיקום וזיהוי נסיעה", "למדוד מרחק מהחניה ולזהות שאתה בנסיעה. במיקום בחר \"אפשר כל הזמן\".") { askLocation() }

        step(st[4], IconView.Kind.BATTERY, "סוללה: ללא הגבלות", "בלי זה הטלפון עלול לעצור את האפליקציה ברקע", confirm = isXiaomi() && batteryIgnored() && !prefs.miuiBatteryConfirmed,
            onConfirm = { prefs.miuiBatteryConfirmed = true; render() }) { askBattery() }

        step(st[5], IconView.Kind.POWER, "הפעלה אוטומטית", if (isXiaomi()) "הגדרה של שיאומי, כדי לעבוד גם אחרי הפעלה מחדש. הפעל את Park Guard ברשימה." else "לא נדרש בטלפון הזה",
            confirm = isXiaomi() && !prefs.autostartConfirmed, onConfirm = { prefs.autostartConfirmed = true; render() }) { openAutostart() }

        content.space(8)
        content.button("שלח לי התראת ניסיון", BtnKind.QUIET) {
            if (!Perms.notifications(this)) askNotifications() else Alerts.showAlert(this, "", 1, 1, test = true)
        }
        content.button("סיום", BtnKind.PRIMARY) { finish() }
    }

    private fun step(
        ok: Boolean, kind: IconView.Kind, title: String, sub: String,
        confirm: Boolean = false, onConfirm: (() -> Unit)? = null, action: () -> Unit
    ) {
        val c = if (ok) content.card() else content.card(Ui.SURF, Ui.AMBER)
        val end = if (ok) sized(icon(IconView.Kind.CHECK, Ui.MINT), 30) else {
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
            box.addView(smallButton("פתח הגדרה", accent = Ui.AMBER) { action() })
            if (confirm && onConfirm != null) {
                box.addView(smallButton("סימנתי", filled = false) { onConfirm() },
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
            }
            box
        }
        c.row(icon(kind, if (ok) Ui.MINT else Ui.AMBER), title, sub, end)
    }

    private fun carSub(): String = when {
        !Perms.bt(this) -> "צריך גישה למכשירים קרובים, ואז בוחרים את הרכב"
        prefs.carAddress.isEmpty() -> "בוחרים את הבלוטות' של הרכב מהרשימה"
        else -> "נבחר: ${prefs.carName}"
    }

    // ---- actions

    private fun askedBefore(key: String): Boolean {
        val asked = prefs.sp.getBoolean("asked_$key", false)
        prefs.sp.edit().putBoolean("asked_$key", true).apply()
        return asked
    }

    private fun requestOrSettings(perms: Array<String>, key: String) {
        val canAsk = perms.any { ActivityCompat.shouldShowRequestPermissionRationale(this, it) }
        if (askedBefore(key) && !canAsk) openAppDetails()
        else ActivityCompat.requestPermissions(this, perms, 600)
    }

    private fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !Perms.has(this, Manifest.permission.POST_NOTIFICATIONS)) {
            requestOrSettings(arrayOf(Manifest.permission.POST_NOTIFICATIONS), "notif")
        } else {
            openSafe(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
        }
    }

    private fun askLocation() {
        when {
            !Perms.fineLocation(this) -> requestOrSettings(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), "fine")
            !Perms.activity(this) && Build.VERSION.SDK_INT >= 29 -> requestOrSettings(
                arrayOf(Manifest.permission.ACTIVITY_RECOGNITION), "activity")
            !Perms.bgLocation(this) && Build.VERSION.SDK_INT >= 29 -> AlertDialog.Builder(this)
                .setTitle("מיקום גם ברקע")
                .setMessage("במסך שייפתח בחר \"אפשר כל הזמן\". כך אפשר לדעת שהתרחקת מהחניה גם כשהאפליקציה סגורה.")
                .setPositiveButton("המשך") { _, _ ->
                    requestOrSettings(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), "bg")
                }
                .setNegativeButton("לא עכשיו", null)
                .show()
            else -> openAppDetails()
        }
    }

    @SuppressLint("BatteryLife")
    private fun askBattery() {
        if (!batteryIgnored()) {
            openSafe(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
            return
        }
        if (isXiaomi()) {
            val miui = Intent().setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"))
                .putExtra("package_name", packageName)
                .putExtra("package_label", getString(R.string.app_name))
            if (!tryOpen(miui)) openAppDetails()
        } else openAppDetails()
    }

    private fun openAutostart() {
        val miui = Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"))
        if (!tryOpen(miui)) openAppDetails()
    }

    private fun openAppDetails() {
        openSafe(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
    }

    private fun tryOpen(i: Intent): Boolean = try {
        startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (e: ActivityNotFoundException) { false } catch (e: SecurityException) { false }

    private fun openSafe(i: Intent) {
        if (!tryOpen(i)) tryOpen(Intent(Settings.ACTION_SETTINGS))
    }

    private fun batteryIgnored() = batteryIgnored(this)
    private fun isXiaomi() = isXiaomi(this)

    companion object {
        fun isXiaomi(@Suppress("UNUSED_PARAMETER") c: Context): Boolean =
            Build.MANUFACTURER.lowercase() in setOf("xiaomi", "redmi", "poco")

        fun batteryIgnored(c: Context): Boolean =
            c.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(c.packageName) == true

        fun status(c: Context): List<Boolean> {
            val p = Prefs(c)
            val xiaomi = isXiaomi(c)
            return listOf(
                Perms.notifications(c),
                PangoAccessibilityService.isEnabled(c),
                Perms.bt(c) && p.carAddress.isNotEmpty(),
                Perms.fineLocation(c) && Perms.bgLocation(c) && Perms.activity(c),
                batteryIgnored(c) && (!xiaomi || p.miuiBatteryConfirmed),
                !xiaomi || p.autostartConfirmed
            )
        }

        fun missingCount(c: Context): Int = status(c).count { !it }
    }
}
