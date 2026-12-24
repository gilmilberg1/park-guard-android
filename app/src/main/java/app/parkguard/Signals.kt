package app.parkguard

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionRequest
import com.google.android.gms.location.DetectedActivity
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

/** Permission checks used across the app. */
object Perms {
    fun has(c: Context, p: String) = ContextCompat.checkSelfPermission(c, p) == PackageManager.PERMISSION_GRANTED

    fun bt(c: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || has(c, Manifest.permission.BLUETOOTH_CONNECT)
    fun fineLocation(c: Context) = has(c, Manifest.permission.ACCESS_FINE_LOCATION)
    fun bgLocation(c: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || has(c, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
    fun activity(c: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || has(c, Manifest.permission.ACTIVITY_RECOGNITION)
    fun notifications(c: Context) = androidx.core.app.NotificationManagerCompat.from(c).areNotificationsEnabled()
}

/** Turns the "you probably left" signals on while parking is active, and off after. */
object Signals {
    private fun drivePi(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, 40, Intent(c, DriveReceiver::class.java),
        PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun geoPi(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, 41, Intent(c, GeofenceReceiver::class.java),
        PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    @SuppressLint("MissingPermission")
    fun register(c: Context) {
        val p = Prefs(c)
        if (!p.tracking) return
        if (p.sigDrive && Perms.activity(c)) {
            val req = ActivityTransitionRequest(
                listOf(
                    ActivityTransition.Builder()
                        .setActivityType(DetectedActivity.IN_VEHICLE)
                        .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER)
                        .build()
                )
            )
            try {
                ActivityRecognition.getClient(c).requestActivityTransitionUpdates(req, drivePi(c))
            } catch (e: Exception) { }
        }
        if (p.hasLocation) addGeofence(c) else saveLocation(c)
    }

    @SuppressLint("MissingPermission")
    private fun saveLocation(c: Context) {
        if (!Perms.fineLocation(c)) return
        try {
            LocationServices.getFusedLocationProviderClient(c)
                .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
                .addOnSuccessListener { loc ->
                    val p = Prefs(c)
                    if (loc != null && p.tracking) {
                        p.lat = loc.latitude
                        p.lng = loc.longitude
                        p.hasLocation = true
                        addGeofence(c)
                    }
                }
        } catch (e: Exception) { }
    }

    @SuppressLint("MissingPermission")
    private fun addGeofence(c: Context) {
        val p = Prefs(c)
        if (!p.tracking || !p.sigDistance || !p.hasLocation) return
        if (!Perms.fineLocation(c) || !Perms.bgLocation(c)) return
        val fence = Geofence.Builder()
            .setRequestId("parking")
            .setCircularRegion(p.lat, p.lng, p.distanceMeters.toFloat())
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_EXIT)
            .build()
        val req = GeofencingRequest.Builder()
            .setInitialTrigger(0)
            .addGeofence(fence)
            .build()
        try {
            LocationServices.getGeofencingClient(c).addGeofences(req, geoPi(c))
        } catch (e: Exception) { }
    }

    @SuppressLint("MissingPermission")
    fun unregister(c: Context) {
        try { ActivityRecognition.getClient(c).removeActivityTransitionUpdates(drivePi(c)) } catch (e: Exception) { }
        try { LocationServices.getGeofencingClient(c).removeGeofences(geoPi(c)) } catch (e: Exception) { }
    }

    /** Re-apply after a settings change or a reboot. */
    fun refresh(c: Context) {
        unregister(c)
        register(c)
    }

    /** Is this Bluetooth device the user's car? */
    @SuppressLint("MissingPermission")
    fun isCar(c: Context, device: BluetoothDevice?): Boolean {
        if (device == null) return false
        val p = Prefs(c)
        if (p.carAddress.isNotEmpty()) return device.address.equals(p.carAddress, ignoreCase = true)
        // No car chosen yet: accept devices that call themselves a car kit or hands-free.
        return try {
            val cls = device.bluetoothClass
            cls != null && (cls.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO ||
                cls.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE)
        } catch (e: SecurityException) {
            false
        }
    }
}
