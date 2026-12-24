package app.parkguard

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** All app state and settings, kept in one SharedPreferences file. */
class Prefs(context: Context) {
    val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    // ---- parking state
    var active: Boolean
        get() = sp.getBoolean("active", false)
        set(v) = sp.edit().putBoolean("active", v).apply()
    var startTime: Long
        get() = sp.getLong("startTime", 0L)
        set(v) = sp.edit().putLong("startTime", v).apply()
    /** A parking that Pango will start by itself at [startTime]; nothing is paid yet. Never true together with [active]. */
    val scheduled: Boolean
        get() = sp.getBoolean("scheduled", false)
    /** There is a parking to watch: running, or waiting to start. */
    val tracking: Boolean
        get() = active || scheduled
    /** When the app began watching this parking (for a scheduled one, before its start time). */
    val since: Long
        get() = sp.getLong("since", 0L).takeIf { it > 0L } ?: startTime
    /** The user seems to have left before the scheduled start, and hasn't said otherwise. */
    val leftBefore: Boolean
        get() = sp.getBoolean("leftBefore", false)
    /** "pango" = detected from Pango's screen, "manual" = the user marked it. */
    var source: String
        get() = sp.getString("source", "pango") ?: "pango"
        set(v) = sp.edit().putString("source", v).apply()
    var hasLocation: Boolean
        get() = sp.getBoolean("hasLoc", false)
        set(v) = sp.edit().putBoolean("hasLoc", v).apply()
    var lat: Double
        get() = java.lang.Double.longBitsToDouble(sp.getLong("lat", 0L))
        set(v) = sp.edit().putLong("lat", java.lang.Double.doubleToRawLongBits(v)).apply()
    var lng: Double
        get() = java.lang.Double.longBitsToDouble(sp.getLong("lng", 0L))
        set(v) = sp.edit().putLong("lng", java.lang.Double.doubleToRawLongBits(v)).apply()
    var alerting: Boolean
        get() = sp.getBoolean("alerting", false)
        set(v) = sp.edit().putBoolean("alerting", v).apply()
    var hadAlert: Boolean
        get() = sp.getBoolean("hadAlert", false)
        set(v) = sp.edit().putBoolean("hadAlert", v).apply()
    var alertCount: Int
        get() = sp.getInt("alertCount", 0)
        set(v) = sp.edit().putInt("alertCount", v).apply()
    var alertReason: String
        get() = sp.getString("alertReason", "") ?: ""
        set(v) = sp.edit().putString("alertReason", v).apply()
    var carConnected: Boolean
        get() = sp.getBoolean("carConnected", false)
        set(v) = sp.edit().putBoolean("carConnected", v).apply()
    /** When Pango says it will end the parking by itself (0 = unknown). */
    var endTime: Long
        get() = sp.getLong("endTime", 0L)
        set(v) = sp.edit().putLong("endTime", v).apply()
    /** True when the user typed the end time (Pango didn't show one); then the app never ends the parking by itself. */
    var endManual: Boolean
        get() = sp.getBoolean("endManual", false)
        set(v) = sp.edit().putBoolean("endManual", v).apply()
    /** How many minutes before the end to warn; 0 = off. */
    var endWarnMinutes: Int
        get() = sp.getInt("endWarnMinutes", 15)
        set(v) = sp.edit().putInt("endWarnMinutes", v).apply()
    /** Last stop that came from Pango's screen, kept briefly in case it was a false reading. */
    var stopAt: Long
        get() = sp.getLong("stopAt", 0L)
        set(v) = sp.edit().putLong("stopAt", v).apply()
    var lastPangoSeen: Long
        get() = sp.getLong("lastPangoSeen", 0L)
        set(v) = sp.edit().putLong("lastPangoSeen", v).apply()

    // ---- settings
    var carAddress: String
        get() = sp.getString("carAddress", "") ?: ""
        set(v) = sp.edit().putString("carAddress", v).apply()
    var carName: String
        get() = sp.getString("carName", "") ?: ""
        set(v) = sp.edit().putString("carName", v).apply()
    /** A short name the user gave the car; empty means use a tidied Bluetooth name. */
    var carNick: String
        get() = sp.getString("carNick", "") ?: ""
        set(v) = sp.edit().putString("carNick", v).apply()

    /** The car's name as the app shows it: the nickname, or the Bluetooth name tidied up. */
    fun carLabel(): String = carNick.ifBlank { CarName.tidy(carName.ifEmpty { carAddress }) }
    var sigBt: Boolean
        get() = sp.getBoolean("sigBt", true)
        set(v) = sp.edit().putBoolean("sigBt", v).apply()
    var sigDrive: Boolean
        get() = sp.getBoolean("sigDrive", true)
        set(v) = sp.edit().putBoolean("sigDrive", v).apply()
    var sigDistance: Boolean
        get() = sp.getBoolean("sigDistance", true)
        set(v) = sp.edit().putBoolean("sigDistance", v).apply()
    var distanceMeters: Int
        get() = sp.getInt("distanceMeters", 300)
        set(v) = sp.edit().putInt("distanceMeters", v).apply()
    var repeatMinutes: Int
        get() = sp.getInt("repeatMinutes", 2)
        set(v) = sp.edit().putInt("repeatMinutes", v).apply()
    var maxRepeats: Int
        get() = sp.getInt("maxRepeats", 5)
        set(v) = sp.edit().putInt("maxRepeats", v).apply()
    var autostartConfirmed: Boolean
        get() = sp.getBoolean("autostartOk", false)
        set(v) = sp.edit().putBoolean("autostartOk", v).apply()
    var miuiPopupConfirmed: Boolean
        get() = sp.getBoolean("miuiPopupOk", false)
        set(v) = sp.edit().putBoolean("miuiPopupOk", v).apply()

    var miuiBatteryConfirmed: Boolean
        get() = sp.getBoolean("miuiBatteryOk", false)
        set(v) = sp.edit().putBoolean("miuiBatteryOk", v).apply()
    /** "system", "light" or "dark". */
    var themeMode: String
        get() = sp.getString("themeMode", "system") ?: "system"
        set(v) = sp.edit().putString("themeMode", v).apply()
    var setupSeen: Boolean
        get() = sp.getBoolean("setupSeen", false)
        set(v) = sp.edit().putBoolean("setupSeen", v).apply()

    // ---- detection words (one per line, editable in learn mode)
    var activeWords: List<String>
        get() = lines(sp.getString("activeWords", null) ?: DEFAULT_ACTIVE.joinToString("\n"))
        set(v) = sp.edit().putString("activeWords", v.joinToString("\n")).apply()
    var stopWords: List<String>
        get() = lines(sp.getString("stopWords", null) ?: DEFAULT_STOP.joinToString("\n"))
        set(v) = sp.edit().putString("stopWords", v.joinToString("\n")).apply()

    var learnMode: Boolean
        get() = sp.getBoolean("learnMode", false)
        set(v) = sp.edit().putBoolean("learnMode", v).apply()

    // ---- learn-mode captures: JSON array of {t, r, texts[]}
    fun captures(): JSONArray = parseArray(sp.getString("captures", "[]"))

    fun addCapture(time: Long, result: String, texts: List<String>) {
        val old = captures()
        val arr = JSONArray()
        arr.put(JSONObject().put("t", time).put("r", result).put("texts", JSONArray(texts)))
        for (i in 0 until minOf(old.length(), MAX_CAPTURES - 1)) arr.put(old.get(i))
        sp.edit().putString("captures", arr.toString()).apply()
    }

    /** Run at start: replace old default words that the user never edited. */
    fun migrate() {
        if (sp.getInt("wordsVersion", 1) < WORDS_VERSION) {
            sp.edit().remove("activeWords").remove("stopWords").putInt("wordsVersion", WORDS_VERSION).apply()
        }
    }

    fun clearCaptures() = sp.edit().putString("captures", "[]").apply()

    // ---- history: JSON array of {s, e, how}
    fun history(): JSONArray = parseArray(sp.getString("history", "[]"))

    fun addHistory(start: Long, end: Long, how: String) {
        val old = history()
        val arr = JSONArray()
        arr.put(JSONObject().put("s", start).put("e", end).put("how", how))
        for (i in 0 until minOf(old.length(), 19)) arr.put(old.get(i))
        sp.edit().putString("history", arr.toString()).apply()
    }

    /** Undo the last history entry (used when a stop turns out to be a false reading). */
    fun removeLastHistory() {
        val old = history()
        val arr = JSONArray()
        for (i in 1 until old.length()) arr.put(old.get(i))
        sp.edit().putString("history", arr.toString()).apply()
    }

    companion object {
        const val NAME = "parkguard"
        const val MAX_CAPTURES = 40

        // Learned from Pango's real screens (Dec 2026). Editable in the app.
        val DEFAULT_ACTIVE = listOf(
            "החניה הופעלה",
            "החניה תסתיים",
            "תסתיים אוטומטית",
            "חניה פעילה"
        )
        // Pango's start screen, shown only when no parking is running, and end messages.
        val DEFAULT_STOP = listOf(
            "באיזו עיר חנית",
            "בחרו אזור חניה",
            "חניתי",
            "החניה הסתיימה",
            "החניה הופסקה",
            "החניה נעצרה"
        )

        /** Bump when the default words change, so phones that never edited them get the new ones. */
        const val WORDS_VERSION = 2

        private fun lines(s: String): List<String> =
            s.split('\n').map { it.trim() }.filter { it.isNotEmpty() }

        private fun parseArray(s: String?): JSONArray =
            try { JSONArray(s ?: "[]") } catch (e: Exception) { JSONArray() }
    }
}
