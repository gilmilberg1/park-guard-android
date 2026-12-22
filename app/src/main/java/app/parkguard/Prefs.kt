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
    var miuiBatteryConfirmed: Boolean
        get() = sp.getBoolean("miuiBatteryOk", false)
        set(v) = sp.edit().putBoolean("miuiBatteryOk", v).apply()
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

    companion object {
        const val NAME = "parkguard"
        const val MAX_CAPTURES = 40

        // Guesses until we learn Pango's real wording. Editable in the app.
        val DEFAULT_ACTIVE = listOf(
            "חניה פעילה",
            "עצור חניה",
            "הפסק חניה",
            "סיים חניה",
            "עצירת חניה"
        )
        val DEFAULT_STOP = listOf(
            "החניה הסתיימה",
            "החניה הופסקה",
            "החניה נעצרה",
            "חניה הסתיימה",
            "התחל חניה",
            "הפעל חניה"
        )

        private fun lines(s: String): List<String> =
            s.split('\n').map { it.trim() }.filter { it.isNotEmpty() }

        private fun parseArray(s: String?): JSONArray =
            try { JSONArray(s ?: "[]") } catch (e: Exception) { JSONArray() }
    }
}
