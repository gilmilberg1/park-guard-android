package app.parkguard

import java.util.Calendar

/** Decides from the texts on Pango's screen whether parking is running or stopped. */
object Matcher {
    /** SCHEDULED: a parking that Pango will start later. OFFER: Pango only offers to start one later; nothing is set yet. */
    enum class Result { ACTIVE, SCHEDULED, OFFER, STOPPED, NONE }

    private val nikud = Regex("[\\u0591-\\u05C7]")
    // Pango's texts carry commas, hyphens, quotes and line breaks ("הפעלת, חניה", "החניה\nהופעלה").
    private val punct = Regex("[\\p{P}\\p{S}&&[^:]]")
    private val spaces = Regex("\\s+")
    private val endTime = Regex("תסתיים[^0-9]{0,25}?(\\d{1,2}):(\\d{2})")

    // "החניה תתחיל ב-08:00", also with a day or a date before the hour.
    private val startTime = Regex("תתחיל(.{0,40}?)(?<!\\d)(\\d{1,2}):(\\d{2})", RegexOption.DOT_MATCHES_ALL)
    // "מתחילים לשלם כאן רק בשעה 08:00": free now, with a button to start by itself at that hour.
    private val offerTime = Regex("מתחילים לשלם(.{0,40}?)(?<!\\d)(\\d{1,2}):(\\d{2})", RegexOption.DOT_MATCHES_ALL)
    private val offerWords = norm("לא משלמים עכשיו")
    private val cancelledWords = norm("החניה בוטלה")
    private val date = Regex("(\\d{1,2})[./](\\d{1,2})")
    private val dayNames = listOf("ראשון", "שני", "שלישי", "רביעי", "חמישי", "שישי", "שבת")
    private val dayLetter = Regex("יום ([א-ו])(?![א-ת])")
    /** A start time this much in the past still means "just now", not tomorrow. */
    private const val JUST_STARTED_MS = 10 * 60_000L

    /** Words that say parking really ended. Seeing one stops at once; other stop words must stay on screen a moment. */
    private val strongEnd = listOf("הסתיימה", "הופסקה", "נעצרה", "בוטלה").map { norm(it) }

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
        // A parking that is still to come wins over every other word on the screen: the confirmation
        // may also say "החניה הופעלה", though nothing is being paid yet.
        if (startTime.containsMatchIn(joined(texts))) return Result.SCHEDULED to null
        if (offerTime.containsMatchIn(joined(texts)) || screen.contains(offerWords)) return Result.OFFER to null
        for (w in activeWords) {
            val n = norm(w)
            if (n.isNotEmpty() && screen.contains(n)) return Result.ACTIVE to w
        }
        if (screen.contains(cancelledWords)) return Result.STOPPED to "החניה בוטלה"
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

    /** Pango's button that ends a running parking ("סיום"). A scheduled one has "ביטול חניה" instead. */
    fun hasEndButton(texts: List<String>): Boolean = texts.any { norm(it).startsWith("סיום") }

    private fun joined(texts: List<String>) = texts.joinToString("\n") { it.replace(spaces, " ") }

    private fun at(day: Long, h: Int, min: Int): Calendar = Calendar.getInstance().apply {
        timeInMillis = day
        set(Calendar.HOUR_OF_DAY, h)
        set(Calendar.MINUTE, min)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    /** "החניה תתחיל ב-08:00" → when that is, else 0. */
    fun parseScheduledStart(texts: List<String>, now: Long = System.currentTimeMillis()): Long = parseStart(startTime, texts, now)

    /** "מתחילים לשלם כאן רק בשעה 08:00" → when that is, else 0. */
    fun parseOfferStart(texts: List<String>, now: Long = System.currentTimeMillis()): Long = parseStart(offerTime, texts, now)

    private fun parseStart(re: Regex, texts: List<String>, now: Long): Long {
        val all = joined(texts)
        val m = re.find(all) ?: return 0L
        val h = m.groupValues[2].toInt()
        val min = m.groupValues[3].toInt()
        if (h > 23 || min > 59) return 0L
        // The day, if Pango names one: before the hour, or right after it on the same line.
        val near = m.groupValues[1] + " " + all.substring(m.range.last + 1).substringBefore('\n').substringBefore("תסתיים").take(30)
        val cal = at(now, h, min)
        fun forward() { while (cal.timeInMillis < now - JUST_STARTED_MS) cal.add(Calendar.DAY_OF_YEAR, 1) }

        val d = date.find(near)
        if (d != null) {
            val day = d.groupValues[1].toInt()
            val month = d.groupValues[2].toInt()
            if (day in 1..31 && month in 1..12) {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.MONTH, month - 1)
                cal.set(Calendar.DAY_OF_MONTH, day)
                if (cal.timeInMillis < now - 24 * 3600_000L) cal.add(Calendar.YEAR, 1)
                return cal.timeInMillis
            }
        }
        val named = dayNames.indexOfFirst { near.contains("יום $it") || (it == "שבת" && near.contains(it)) }
            .takeIf { it >= 0 } ?: dayLetter.find(near)?.let { it.groupValues[1][0] - 'א' }
        if (named != null) {
            forward()
            while (cal.get(Calendar.DAY_OF_WEEK) - 1 != named) cal.add(Calendar.DAY_OF_YEAR, 1)
            return cal.timeInMillis
        }
        if (near.contains("מחר")) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            return cal.timeInMillis
        }
        forward()
        // Street parking isn't charged on Saturday daytime, so an hour with no day, seen from Friday on, means Sunday.
        // If that is ever wrong, leaving still alerts, because a scheduled parking alerts too.
        if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY && h < 15) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    /** "ותסתיים ב-10:00" of a parking that starts at [start] → the first such hour after it, else 0. */
    fun parseEndAfter(texts: List<String>, start: Long): Long {
        val m = endTime.find(joined(texts)) ?: return 0L
        val h = m.groupValues[1].toInt()
        val min = m.groupValues[2].toInt()
        if (h > 23 || min > 59) return 0L
        val cal = at(start, h, min)
        if (cal.timeInMillis <= start) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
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
