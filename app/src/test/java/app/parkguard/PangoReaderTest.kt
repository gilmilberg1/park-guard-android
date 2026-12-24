package app.parkguard

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Pango's screens in the order they come, with hours relative to now and made-up details. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PangoReaderTest {
    private val c get() = ApplicationProvider.getApplicationContext<Application>()
    private val p get() = Prefs(c)
    private var checks = 0
    private val reader by lazy { PangoReader(c, { checks++ }, {}) }
    private val now = System.currentTimeMillis()
    // Saying "מחר" keeps the tests the same on every weekday and hour.
    private val offer = listOf("לא משלמים עכשיו על חניה", "מתחילים לשלם כאן רק מחר בשעה 08:00", "הפעילו לי חניה מ-08:00")
    private val scheduled = listOf("החניה תתחיל מחר ב-08:00", "ותסתיים ב-10:00", "ביטול חניה")
    private val popup = listOf("סגור", "החניה\nהופעלה")
    private val running = listOf("החניה\nהופעלה", "00:02", "סיום")
    private val start = listOf("באיזו עיר חנית?", "חניתי")

    @Before fun clean() { p.sp.edit().clear().commit() }

    private fun see(x: List<String>, at: Long) {
        val (r, w) = Matcher.classify(x, p.activeWords, p.stopWords)
        reader.read(x, r, w, now + at)
    }

    @Test fun offerAloneStartsNothing() {
        see(offer, 0)
        assertFalse(p.tracking)
    }

    @Test fun confirmationAfterTheOfferIsNotARunningParking() {
        see(offer, 0)
        see(popup, 3_000)
        assertTrue(p.scheduled && !p.active)
        assertEquals("08:00", Alerts.time(p.startTime))
        see(scheduled, 6_000)
        assertTrue(p.scheduled)
        assertEquals("10:00", Alerts.time(p.endTime))
    }

    @Test fun confirmationWithAnEndButtonIsPutRightByTheNextScreen() {
        see(offer, 0)
        see(running, 3_000)
        see(scheduled, 6_000)
        assertTrue(p.scheduled && !p.active)
        assertEquals(0, p.history().length())
    }

    @Test fun offerDeclinedThenAParkingElsewhere() {
        see(offer, 0)
        see(start, 2_000)
        see(start, 5_000)
        see(popup, 20_000)
        assertTrue(p.active && !p.scheduled)
    }

    @Test fun cancelledInPango() {
        see(scheduled, 0)
        see(start, 60_000)
        assertTrue(p.scheduled)
        assertEquals(1, checks)
        see(start, 62_800)
        assertFalse(p.tracking)
    }

    @Test fun startScreenFlashIsNotACancel() {
        see(scheduled, 0)
        see(start, 60_000)
        see(scheduled, 61_000)
        see(start, 64_000)
        assertTrue(p.scheduled)
    }

    @Test fun regularParkingStillWorks() {
        see(start, 0)
        assertFalse(p.tracking)
        see(running, 5_000)
        assertTrue(p.active)
        see(listOf("החניה הסתיימה"), 60_000)
        assertFalse(p.active)
        assertEquals(1, p.history().length())
    }
}
