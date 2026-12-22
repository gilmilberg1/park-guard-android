package app.parkguard

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothManager
import android.os.Build
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat

/** Lets the user pick the car from the phone's paired Bluetooth devices. */
object CarPicker {
    const val REQ_BT = 501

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
                } else {
                    p.carAddress = ""
                    p.carName = ""
                }
                onDone()
            }
            .setNegativeButton("ביטול", null)
            .show()
    }
}
