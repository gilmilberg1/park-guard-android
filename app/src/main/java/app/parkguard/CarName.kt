package app.parkguard

/** Turns a raw Bluetooth name (often a model name followed by a long serial or number) into something short to show. */
object CarName {
    fun tidy(raw: String): String {
        // Long runs of digits are serials or phone numbers, not part of the name.
        val t = raw.replace(Regex("\\d{5,}"), " ").replace(Regex("[_]+"), " ").replace(Regex("\\s+"), " ").trim()
        return t.ifEmpty { raw.trim() }.take(24)
    }
}
