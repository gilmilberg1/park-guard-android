package app.parkguard

import java.util.Calendar

/** Decides from the texts on Pango's screen whether parking is running or stopped. */
object Matcher {
    enum class Result { ACTIVE, STOPPED, NONE }

    private val nikud = Regex("[\\u0591-\\u05C7]")
    // Pango's texts carry commas, hyphens, quotes and line breaks ("הפעלת, חניה", "החניה\nהופעלה").
    private val punct = Regex("[\\p{P}\\p{S}&&[^:]]")
    private val spaces = Regex("\\s+")
    private val endTime = Regex("תסתיים[^0-9]{0,25}?(\\d{1,2}):(\\d{2})")

    /** Words that say parking really ended. Seeing one stops at once; other stop words must stay on screen a moment. */
    private val strongEnd = listOf("הסתיימה", "הופסקה", "נעצרה").map { norm(it) }

    /** Makes "חנייה"/"חניה", line breaks and punctuation all match each other. */
    fun norm(s: String): String = s
        .replace(nikud, "")
        .replace(punct, " ")
        .replace("יי", "י")
        .replace("וו", "ו")
        .replace(spaces, " ")
        .trim()

    fun classify(texts: List<String>, activeWords: List<String>, stopWords: List<String>): Pair<Result, String?> {
        val screen = texts.joinToString("\n") { norm(it) }
        for (w in activeWords) {
            val n = norm(w)
            if (n.isNotEmpty() && screen.contains(n)) return Result.ACTIVE to w
        }
        for (w in stopWords) {
            val n = norm(w)
            if (n.isNotEmpty() && screen.contains(n)) return Result.STOPPED to w
        }
        return Result.NONE to null
    }

    fun isStrongEnd(word: String?): Boolean {
        if (word == null) return false
        val n = norm(word)
        return strongEnd.any { n.contains(it) }
    }

    /** "החניה תסתיים ב 20:00" / "היא תסתיים אוטומטית ב-20:00" → that time today (or tomorrow), else 0. */
    fun parseEndTime(texts: List<String>, now: Long = System.currentTimeMillis()): Long {
        val joined = texts.joinToString("\n") { it.replace(spaces, " ") }
        val m = endTime.find(joined) ?: return 0L
        val h = m.groupValues[1].toIntOrNull() ?: return 0L
        val min = m.groupValues[2].toIntOrNull() ?: return 0L
        if (h > 23 || min > 59) return 0L
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, min)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // A time well before now means tomorrow (e.g. parking until 08:00 next morning).
        if (cal.timeInMillis < now - 60 * 60_000L) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }
}
