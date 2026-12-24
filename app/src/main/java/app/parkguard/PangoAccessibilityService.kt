package app.parkguard

import android.accessibilityservice.AccessibilityService
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat

/**
 * Reads only Pango's window (limited in accessibility_config.xml) and decides
 * whether parking is running. Also keeps a Bluetooth listener alive, because
 * Xiaomi phones sometimes block the app's normal background receivers.
 */
class PangoAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var lastSignature = 0
    private var pending = false
    // A start-screen reading must hold for a moment before it counts as "parking stopped",
    // because Pango can show its start screen briefly while it loads an active parking.
    private var stopSeenAt = 0L
    private var lastStopScan = 0L
    // Pango offered to start a parking later (free now). If it says "הופעלה" right after that, it means the later one.
    private var offerStart = 0L
    private var offerAt = 0L
    private val confirmStop = Runnable { scanNow() }

    private val btReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = BtReceiver.handle(context, intent)
    }

    private val scan = Runnable {
        pending = false
        scanNow()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val f = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        try {
            ContextCompat.registerReceiver(this, btReceiver, f, ContextCompat.RECEIVER_EXPORTED)
        } catch (e: Exception) { }
        val p = Prefs(this)
        p.migrate()
        ParkingManager.settle(this)
        if (p.tracking) {
            Signals.register(this)
            EndAlarm.schedule(this)
            StartAlarm.schedule(this)
        }
    }

    override fun onDestroy() {
        try { unregisterReceiver(btReceiver) } catch (e: Exception) { }
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.packageName?.toString() != ParkingManager.PANGO) return
        if (!pending) {
            pending = true
            handler.postDelayed(scan, 700)
        }
    }

    override fun onInterrupt() {}

    private fun scanNow() {
        val root = try { rootInActiveWindow } catch (e: Exception) { null } ?: return
        if (root.packageName?.toString() != ParkingManager.PANGO) return
        val texts = ArrayList<String>()
        collect(root, texts, 0)
        if (texts.isEmpty()) return
        val p = Prefs(this)
        p.lastPangoSeen = System.currentTimeMillis()
        val (result, word) = Matcher.classify(texts, p.activeWords, p.stopWords)

        val signature = texts.joinToString("|").hashCode()
        if (p.learnMode && signature != lastSignature) {
            val r = when (result) {
                Matcher.Result.ACTIVE -> "active"
                Matcher.Result.SCHEDULED -> "scheduled"
                Matcher.Result.OFFER -> "offer"
                Matcher.Result.STOPPED -> "stopped"
                Matcher.Result.NONE -> "none"
            }
            p.addCapture(System.currentTimeMillis(), r, texts.take(80))
        }
        lastSignature = signature

        val now = System.currentTimeMillis()
        ParkingManager.settle(this, now)
        val offered = offerStart > now && now - offerAt < OFFER_MS
        when (result) {
            Matcher.Result.SCHEDULED -> {
                stopSeenAt = 0L
                offerStart = 0L
                handler.removeCallbacks(confirmStop)
                val start = Matcher.parseScheduledStart(texts, now)
                if (start > 0) ParkingManager.schedule(this, start, Matcher.parseEndAfter(texts, start), now)
            }
            Matcher.Result.OFFER -> {
                stopSeenAt = 0L
                handler.removeCallbacks(confirmStop)
                offerStart = Matcher.parseOfferStart(texts, now)
                offerAt = now
            }
            Matcher.Result.ACTIVE -> {
                stopSeenAt = 0L
                handler.removeCallbacks(confirmStop)
                val running = Matcher.hasEndButton(texts)
                if (!running && offered && !p.active) {
                    ParkingManager.schedule(this, offerStart, Matcher.parseEndAfter(texts, offerStart), now)
                    return
                }
                // Waiting for its start, and nothing here shows a parking that already runs.
                if (!running && p.scheduled) return
                if (!p.active) ParkingManager.startParking(this, "pango")
                val end = Matcher.parseEndTime(texts, now)
                if (end > 0) ParkingManager.setEndTime(this, end)
            }
            Matcher.Result.STOPPED -> if (p.tracking || offered) {
                if (Matcher.isStrongEnd(word)) {
                    offerStart = 0L
                    ParkingManager.stopParking(this, "pango")
                } else {
                    if (stopSeenAt == 0L || now - lastStopScan > STOP_GAP_MS) stopSeenAt = now
                    lastStopScan = now
                    if (now - stopSeenAt >= STOP_HOLD_MS) {
                        stopSeenAt = 0L
                        offerStart = 0L
                        ParkingManager.stopParking(this, "pango")
                    } else {
                        handler.removeCallbacks(confirmStop)
                        handler.postDelayed(confirmStop, STOP_HOLD_MS + 300)
                    }
                }
            }
            Matcher.Result.NONE -> {}
        }
    }

    private fun collect(node: AccessibilityNodeInfo?, out: MutableList<String>, depth: Int) {
        if (node == null || depth > 40 || out.size > 300) return
        node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() && it.length < 300 }?.let { if (it !in out) out.add(it) }
        node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() && it.length < 300 }?.let { if (it !in out) out.add(it) }
        for (i in 0 until node.childCount) {
            val child = try { node.getChild(i) } catch (e: Exception) { null }
            collect(child, out, depth + 1)
        }
    }

    companion object {
        private const val STOP_HOLD_MS = 2500L
        private const val STOP_GAP_MS = 5000L
        private const val OFFER_MS = 120_000L

        fun isEnabled(c: Context): Boolean {
            val me = ComponentName(c, PangoAccessibilityService::class.java)
            val list = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            return list.split(':').any {
                val cn = ComponentName.unflattenFromString(it)
                cn != null && cn.packageName == me.packageName && cn.className == me.className
            }
        }
    }
}
