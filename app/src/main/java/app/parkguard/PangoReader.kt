package app.parkguard

import android.content.Context

/** Follows Pango's screens one after another and tells ParkingManager what happened. */
class PangoReader(
    private val context: Context,
    /** Ask for another reading of the screen after this many ms. */
    private val checkAgain: (Long) -> Unit,
    private val cancelCheck: () -> Unit,
) {
    // A start-screen reading must hold for a moment before it counts as "parking stopped",
    // because Pango can show its start screen briefly while it loads an active parking.
    private var stopSeenAt = 0L
    private var lastStopScan = 0L
    // Pango offered to start a parking later (free now). If it says "הופעלה" right after that, it means the later one.
    private var offerStart = 0L
    private var offerAt = 0L

    fun read(texts: List<String>, result: Matcher.Result, word: String?, now: Long = System.currentTimeMillis()) {
        ParkingManager.settle(context, now)
        val p = Prefs(context)
        val offered = offerStart > now && now - offerAt < OFFER_MS
        if (result != Matcher.Result.STOPPED && result != Matcher.Result.NONE) {
            stopSeenAt = 0L
            cancelCheck()
        }
        when (result) {
            Matcher.Result.SCHEDULED -> {
                offerStart = 0L
                val start = Matcher.parseScheduledStart(texts, now)
                if (start > 0) ParkingManager.schedule(context, start, Matcher.parseEndAfter(texts, start), now)
            }
            Matcher.Result.OFFER -> {
                offerStart = Matcher.parseOfferStart(texts, now)
                offerAt = now
            }
            Matcher.Result.ACTIVE -> {
                val running = Matcher.hasEndButton(texts)
                if (!running && offered && !p.active) {
                    ParkingManager.schedule(context, offerStart, Matcher.parseEndAfter(texts, offerStart), now)
                    return
                }
                // Waiting for its start, and nothing here shows a parking that already runs.
                if (!running && p.scheduled) return
                if (!p.active) ParkingManager.startParking(context, "pango")
                val end = Matcher.parseEndTime(texts, now)
                if (end > 0) ParkingManager.setEndTime(context, end)
            }
            Matcher.Result.STOPPED -> if (p.tracking || offered) {
                if (stopSeenAt == 0L || now - lastStopScan > STOP_GAP_MS) stopSeenAt = now
                lastStopScan = now
                if (Matcher.isStrongEnd(word) || now - stopSeenAt >= STOP_HOLD_MS) {
                    stopSeenAt = 0L
                    offerStart = 0L
                    ParkingManager.stopParking(context, "pango")
                } else checkAgain(STOP_HOLD_MS + 300)
            }
            Matcher.Result.NONE -> {}
        }
    }

    companion object {
        private const val STOP_HOLD_MS = 2500L
        private const val STOP_GAP_MS = 5000L
        private const val OFFER_MS = 120_000L
    }
}
