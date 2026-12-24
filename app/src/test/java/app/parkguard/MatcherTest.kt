package app.parkguard

import app.parkguard.Matcher.Result
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Pango's screens, as texts (made-up plate and place). */
class MatcherTest {
    init { TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jerusalem")) }

    private val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    private fun t(s: String) = fmt.parse(s)!!.time
    private fun s(t: Long) = fmt.format(t)
    private fun read(x: List<String>) = Matcher.classify(x, Prefs.DEFAULT_ACTIVE, Prefs.DEFAULT_STOP).first

    private val offer = listOf("לא משלמים\nעכשיו על חניה", "מתחילים לשלם כאן רק בשעה 08:00", "00-000-00", "עיר לדוגמה",
        "הפעילו לי חניה מ-08:00", "אזוז מכאן לפני כן, תודה")
    private val scheduled = listOf("חניה", "בכחול לבן", "עיר לדוגמה", "רחבי העיר", "00-000-00",
        "החניה תתחיל ב-08:00", "ותסתיים ב-10:00", "להפעלת תזכורת אישית", "ביטול\nחניה", "חניונים")
    private val running = listOf("סגור", "החניה\nהופעלה", "היא תסתיים אוטומטית ב-20:00", "00:02", "סיום")
    private val start = listOf("שרותי פנגו", "באיזו עיר חנית?", "בחרו אזור חניה", "חניתי", "הפעלת, חניה")
    private val thursday = t("2026-12-24 20:38")

    @Test fun offerIsNotAParking() {
        assertEquals(Result.OFFER, read(offer))
        assertEquals(Result.OFFER, read(offer + start))
        assertEquals("2026-12-25 08:00", s(Matcher.parseOfferStart(offer, thursday)))
    }

    @Test fun scheduledScreen() {
        assertEquals(Result.SCHEDULED, read(scheduled))
        val at = Matcher.parseScheduledStart(scheduled, thursday)
        assertEquals("2026-12-25 08:00", s(at))
        assertEquals("2026-12-25 10:00", s(Matcher.parseEndAfter(scheduled, at)))
    }

    @Test fun scheduledWinsOverActiveAndStartWords() {
        assertEquals(Result.SCHEDULED, read(listOf("החניה הופעלה") + scheduled))
        assertEquals(Result.SCHEDULED, read(start + scheduled))
    }

    @Test fun oldScreensReadAsBefore() {
        assertEquals(Result.ACTIVE, read(running))
        assertEquals(Result.STOPPED, read(start))
        assertEquals(Result.STOPPED, read(listOf("החניה בוטלה")))
        assertEquals(Result.NONE, read(listOf("שטיפת רכב סביבך")))
        assertTrue(Matcher.hasEndButton(running))
        assertFalse(Matcher.hasEndButton(scheduled))
        assertEquals("2026-12-24 20:00", s(Matcher.parseEndTime(running, t("2026-12-24 17:26"))))
    }

    private fun startOf(text: String, now: String) = s(Matcher.parseScheduledStart(listOf(text), t(now)))

    @Test fun startDays() {
        assertEquals("2026-12-22 08:00", startOf("החניה תתחיל ב-08:00", "2026-12-22 06:30"))
        assertEquals("2026-12-23 08:00", startOf("החניה תתחיל ב-08:00", "2026-12-22 20:38"))
        // Just reached: today, not tomorrow.
        assertEquals("2026-12-22 08:00", startOf("החניה תתחיל ב-08:00", "2026-12-22 08:01"))
        // Friday evening: the next paid morning is Sunday.
        assertEquals("2026-12-27 08:00", startOf("החניה תתחיל ב-08:00", "2026-12-25 16:00"))
        assertEquals("2026-12-27 08:00", startOf("החניה תתחיל ביום ראשון ב-08:00", "2026-12-24 20:38"))
        assertEquals("2026-12-27 08:00", startOf("החניה תתחיל ב-08:00 ביום א'", "2026-12-24 20:38"))
        assertEquals("2026-12-27 08:00", startOf("החניה תתחיל ב-27/12 בשעה 08:00", "2026-12-24 20:38"))
        assertEquals("2027-01-03 08:00", startOf("החניה תתחיל ב-03.01 ב-08:00", "2026-12-31 20:00"))
        assertEquals("2026-12-25 08:00", startOf("החניה תתחיל מחר ב-08:00", "2026-12-24 07:00"))
    }

    @Test fun endPastMidnight() =
        assertEquals("2026-12-23 01:00", s(Matcher.parseEndAfter(listOf("ותסתיים ב-01:00"), t("2026-12-22 19:00"))))
}
