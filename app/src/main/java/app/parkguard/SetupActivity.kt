package app.parkguard

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.app.ActivityCompat
import app.parkguard.ui.ParkGuardTheme
import app.parkguard.ui.paletteFor
import app.parkguard.ui.SetupScreen
import app.parkguard.ui.SetupStep

class SetupActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs
    private val tick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        Alerts.ensureChannels(this)
        setContent {
            tick.intValue
            ParkGuardTheme(paletteFor(prefs.themeMode)) {
                SetupScreen(steps(), onTest = {
                    if (!Perms.notifications(this)) askNotifications() else Alerts.showAlert(this, "", 1, 1, test = true)
                }, onDone = { finish() })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        tick.intValue++
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        tick.intValue++
    }

    private fun steps(): List<SetupStep> {
        val st = status(this)
        val xiaomi = isXiaomi()
        val list = mutableListOf(
            SetupStep(Icons.Rounded.NotificationsActive, "התראות", "כדי שההתראה תקפוץ עם צליל ורטט", st[0], { askNotifications() }),
            SetupStep(Icons.Rounded.Visibility, "קריאת המסך של פנגו",
                "רק פנגו, שום אפליקציה אחרת. במסך שייפתח: אפליקציות שהורדו, Park Guard, הפעל.", st[1],
                { openSafe(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                hint = "כתוב \"הגדרה מוגבלת\"? בפרטי האפליקציה לחץ על שלוש הנקודות, בחר \"אפשר הגדרות מוגבלות\", וחזור לכאן.",
                hintAction = "פתח פרטי אפליקציה" to { openAppDetails() }),
            SetupStep(Icons.Rounded.Bluetooth, "בחירת הרכב", carSub(), st[2], { CarPicker.show(this) { tick.intValue++ } }),
            SetupStep(Icons.Rounded.LocationOn, "מיקום וזיהוי נסיעה", "מרחק מהחניה וזיהוי שאתה בנסיעה. במיקום בחר \"אפשר כל הזמן\".", st[3], { askLocation() }),
            SetupStep(Icons.Rounded.BatteryChargingFull, "סוללה ללא הגבלות", "בלי זה הטלפון עלול לעצור את האפליקציה ברקע", st[4], { askBattery() },
                confirm = if (xiaomi && batteryIgnored() && !prefs.miuiBatteryConfirmed) ({ prefs.miuiBatteryConfirmed = true; tick.intValue += 1 }) else null),
            SetupStep(Icons.Rounded.RestartAlt, "הפעלה אוטומטית", if (xiaomi) "הגדרה של שיאומי, כדי לעבוד גם אחרי הפעלה מחדש" else "לא נדרש בטלפון הזה", st[5], { openAutostart() },
                confirm = if (xiaomi && !prefs.autostartConfirmed) ({ prefs.autostartConfirmed = true; tick.intValue += 1 }) else null),
        )
        if (Build.VERSION.SDK_INT >= 34) {
            list.add(SetupStep(Icons.Rounded.ScreenLockPortrait, "התראה על מסך הנעילה", "מסך מלא כמו שעון מעורר כשהטלפון נעול", st[6], { openFullScreenSettings() }))
        }
        val overlayOn = FloatingAlert.allowed(this)
        list.add(SetupStep(Icons.Rounded.PictureInPicture, "חלון צף מעל אפליקציות",
            when {
                !overlayOn -> "כדי שההתראה תקפוץ בחלון של האפליקציה. במסך שייפתח מפעילים את האפליקציה."
                xiaomi -> "עוד צעד בשיאומי: הרשאות אחרות, \"הצגת חלונות קופצים בזמן ריצה ברקע\", אפשר."
                else -> "מופעל"
            },
            st.last(), { askOverlay() },
            confirm = if (xiaomi && overlayOn && !prefs.miuiPopupConfirmed) ({ prefs.miuiPopupConfirmed = true; tick.intValue += 1 }) else null))
        return list
    }

    private fun askOverlay() {
        if (!FloatingAlert.allowed(this)) {
            openSafe(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        } else if (isXiaomi()) {
            val miui = Intent("miui.intent.action.APP_PERM_EDITOR")
                .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                .putExtra("extra_pkgname", packageName)
            if (!tryOpen(miui)) openAppDetails()
        } else openAppDetails()
    }

    private fun carSub(): String = when {
        !Perms.bt(this) -> "צריך גישה למכשירים קרובים, ואז בוחרים את הרכב"
        prefs.carAddress.isEmpty() -> "בוחרים את הבלוטות' של הרכב מהרשימה"
        else -> "נבחר: ${prefs.carLabel()}"
    }

    private fun openFullScreenSettings() {
        if (Build.VERSION.SDK_INT >= 34) {
            openSafe(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:$packageName")))
        }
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
        tick.intValue++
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
                !xiaomi || p.autostartConfirmed,
                fullScreenAllowed(c)
            ).let { if (Build.VERSION.SDK_INT >= 34) it else it.take(6) } +
                (FloatingAlert.allowed(c) && (!xiaomi || p.miuiPopupConfirmed))
        }

        fun fullScreenAllowed(c: Context): Boolean =
            Build.VERSION.SDK_INT < 34 || c.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() == true

        fun missingCount(c: Context): Int = status(c).count { !it }
    }
}
