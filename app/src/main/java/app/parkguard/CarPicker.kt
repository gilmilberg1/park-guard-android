package app.parkguard

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothManager
import android.os.Build
import android.text.InputFilter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat

/** Lets the user pick the car from the phone's paired Bluetooth devices, and give it a short name. */
object CarPicker {
    const val REQ_BT = 501

    /** From "my car": rename it or pick another; with no car yet, straight to the list. */
    fun menu(activity: Activity, onDone: () -> Unit) {
        val p = Prefs(activity)
        if (p.carAddress.isEmpty()) { show(activity, onDone); return }
        AlertDialog.Builder(activity)
            .setTitle(p.carLabel())
            .setItems(arrayOf("שנה את השם של הרכב", "בחר רכב אחר")) { _, which ->
                if (which == 0) rename(activity, onDone) else show(activity, onDone)
            }
            .setNegativeButton("ביטול", null)
            .show()
    }

    fun rename(activity: Activity, onDone: () -> Unit) {
        val p = Prefs(activity)
        val pad = (20 * activity.resources.displayMetrics.density).toInt()
        val input = EditText(activity).apply {
            setText(p.carLabel())
            setSelection(text.length)
            isSingleLine = true
            filters = arrayOf(InputFilter.LengthFilter(20))
            hint = "למשל: האוטו"
        }
        val box = FrameLayout(activity).apply { setPadding(pad, pad / 2, pad, 0); addView(input) }
        AlertDialog.Builder(activity)
            .setTitle("איך לקרוא לרכב?")
            .setMessage("השם הזה יופיע באפליקציה במקום השם של הבלוטות'.")
            .setView(box)
            .setPositiveButton("שמור") { _, _ ->
                p.carNick = input.text.toString().trim()
                onDone()
            }
            .setNeutralButton("שם אוטומטי") { _, _ ->
                p.carNick = ""
                onDone()
            }
            .setNegativeButton("ביטול", null)
            .show()
    }

    @SuppressLint("MissingPermission")
    fun show(activity: Activity, onDone: () -> Unit) {
        if (!Perms.bt(activity)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.BLUETOOTH_CONNECT), REQ_BT)
            }
            Toast.makeText(activity, "אשר גישה למכשירים קרובים, ואז לחץ שוב", Toast.LENGTH_LONG).show()
            return
        }
        val adapter = activity.getSystemService(BluetoothManager::class.java)?.adapter
        val devices = try { adapter?.bondedDevices?.toList() ?: emptyList() } catch (e: SecurityException) { emptyList() }
        if (devices.isEmpty()) {
            AlertDialog.Builder(activity)
                .setTitle("אין מכשירי בלוטות' מוכרים")
                .setMessage("חבר את הטלפון לרכב פעם אחת דרך הגדרות הבלוטות', ואז חזור לכאן.")
                .setPositiveButton("הבנתי", null)
                .show()
            return
        }
        val names = devices.map { d ->
            val n = try { d.name } catch (e: SecurityException) { null }
            n?.takeIf { it.isNotBlank() } ?: d.address
        }
        val items = (names + "בלי רכב קבוע (זיהוי אוטומטי)").toTypedArray()
        AlertDialog.Builder(activity)
            .setTitle("איזה מהם הרכב שלך?")
            .setItems(items) { _, which ->
                val p = Prefs(activity)
                if (which < devices.size) {
                    p.carAddress = devices[which].address
                    p.carName = names[which]
                    p.carNick = ""
                } else {
                    p.carAddress = ""
                    p.carName = ""
                    p.carNick = ""
                }
                onDone()
            }
            .setNegativeButton("ביטול", null)
            .show()
    }
}
