package app.parkguard

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch

class SettingsActivity : AppCompatActivity() {
    private lateinit var content: LinearLayout
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        content = buildPage("הגדרות", null, null)
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        content.removeAllViews()
        content.text("מתי להתריע שיצאת", 15f, bold = true, color = Ui.SUB)
        content.space(8)
        val s = content.card()
        toggleRow(s, "הטלפון התחבר לרכב", "הסימן הכי חזק" + if (prefs.carName.isNotEmpty()) ". רכב: ${prefs.carName}" else "", prefs.sigBt) {
            prefs.sigBt = it
        }
        s.divider()
        toggleRow(s, "זוהתה נסיעה", "חיישן התנועה של גוגל", prefs.sigDrive) {
            prefs.sigDrive = it; Signals.refresh(this)
        }
        s.divider()
        toggleRow(s, "התרחקת מהחניה", "יותר מ-${prefs.distanceMeters} מטר מהמקום שבו התחלת", prefs.sigDistance) {
            prefs.sigDistance = it; Signals.refresh(this)
        }
        s.divider()
        s.row(null, "מרחק להתראה", null, smallButton("${prefs.distanceMeters} מטר", filled = false) {
            choose("מרחק להתראה", listOf(200, 300, 500, 1000), " מטר") { prefs.distanceMeters = it; Signals.refresh(this); render() }
        })

        content.section("ההתראה")
        val a = content.card()
        a.row(null, "לחזור על ההתראה כל", null, smallButton("${prefs.repeatMinutes} דקות", filled = false) {
            choose("לחזור על ההתראה כל", listOf(1, 2, 3, 5, 10), " דקות") { prefs.repeatMinutes = it; render() }
        })
        a.divider()
        a.row(null, "מספר התראות מקסימלי", null, smallButton("${prefs.maxRepeats}", filled = false) {
            choose("מספר התראות מקסימלי", listOf(3, 5, 10, 20), "") { prefs.maxRepeats = it; render() }
        })
        a.divider()
        a.row(null, "צליל ורטט", "שינוי צליל: בהגדרות ההתראות של האפליקציה", smallButton("פתח", filled = false) {
            try {
                startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName))
            } catch (e: Exception) { }
        })

        content.section("כלים")
        val t = content.card()
        t.row(icon(IconView.Kind.NOTE, Ui.MINT), "מצב למידה", "הקלטת המסכים של פנגו לכוונון הזיהוי", smallButton("פתח", filled = false) {
            startActivity(Intent(this, LearnActivity::class.java))
        })
        t.divider()
        t.row(icon(IconView.Kind.SLIDERS, Ui.MINT), "הגדרה ראשונה", "בדיקת הרשאות והגדרות שיאומי", smallButton("פתח", filled = false) {
            startActivity(Intent(this, SetupActivity::class.java))
        })
        t.divider()
        t.row(icon(IconView.Kind.BELL, Ui.AMBER), "התראת ניסיון", "כך תיראה ההתראה", smallButton("שלח", filled = false) {
            Alerts.showAlert(this, "", 1, 1, test = true)
        })
        if (prefs.active) {
            t.divider()
            t.row(icon(IconView.Kind.GAUGE, Ui.RED), "בדיקה: הדמיית יציאה", "מקפיץ את ההתראה האמיתית עכשיו", smallButton("הדמיה", filled = false) {
                prefs.startTime = minOf(prefs.startTime, System.currentTimeMillis() - 120_000)
                prefs.alerting = false
                ParkingManager.onSignal(this, "זו הדמיה מתוך ההגדרות.")
                Toast.makeText(this, "נשלחה התראה", Toast.LENGTH_SHORT).show()
            })
        }

        content.space(14)
        content.text("גרסה ${versionName()} · לא עוצר חניה לבד, רק מזכיר ופותח את פנגו", 13f, color = Ui.MUTED, center = true)
    }

    private fun toggleRow(parent: LinearLayout, title: String, sub: String, value: Boolean, onChange: (Boolean) -> Unit) {
        val sw = MaterialSwitch(this).apply {
            isChecked = value
            setOnCheckedChangeListener { _, v -> onChange(v) }
        }
        parent.row(null, title, sub, sw)
    }

    private fun choose(title: String, options: List<Int>, suffix: String, onPick: (Int) -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(options.map { "$it$suffix" }.toTypedArray()) { _, i -> onPick(options[i]) }
            .show()
    }

    private fun versionName(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: ""
    } catch (e: Exception) { "" }
}
