package app.parkguard

/** Decides from the texts on Pango's screen whether parking is running or stopped. */
object Matcher {
    enum class Result { ACTIVE, STOPPED, NONE }

    private val nikud = Regex("[\\u0591-\\u05C7]")
    private val spaces = Regex("\\s+")

    /** Makes "חנייה" and "חניה" (and similar spellings) match each other. */
    fun norm(s: String): String = s
        .replace(nikud, "")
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
}
