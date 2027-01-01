package cc.xdan.materialtv

import cc.xdan.materialtv.model.SeasonalSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.Month

class SeasonalScheduleTest {

    @Test
    fun decemberIsDefaultOnAndHasDecPeriod() {
        val dec1 = LocalDate.of(2026, Month.DECEMBER, 1)
        val dec25 = LocalDate.of(2026, Month.DECEMBER, 25)
        val dec31 = LocalDate.of(2026, Month.DECEMBER, 31)

        assertTrue(SeasonalSchedule.isSeasonalTouchesSeason(dec1))
        assertTrue(SeasonalSchedule.isSeasonalTouchesSeason(dec25))
        assertTrue(SeasonalSchedule.isSeasonalTouchesSeason(dec31))

        assertEquals("2026-dec", SeasonalSchedule.seasonPeriod(dec1))
        assertEquals("2026-dec", SeasonalSchedule.seasonPeriod(dec31))

        assertTrue(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = null, storedPeriod = null, today = dec1))
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = null, storedPeriod = null, today = dec25))
    }

    @Test
    fun jan1AutoDisablesEvenWithLegacyOrDecemberStoredTrue() {
        val jan1 = LocalDate.of(2027, Month.JANUARY, 1)

        assertFalse(SeasonalSchedule.isSeasonalTouchesSeason(jan1))
        assertEquals("2027-off", SeasonalSchedule.seasonPeriod(jan1))

        // Fresh install on Jan 1
        assertFalse(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = null, storedPeriod = null, today = jan1))
        // Legacy v1.1.6 where storedEnabled = true and storedPeriod = null
        assertFalse(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = true, storedPeriod = null, today = jan1))
        // Previous December period stored as enabled
        assertFalse(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = true, storedPeriod = "2026-dec", today = jan1))
    }

    @Test
    fun manualToggleOnInJanuaryStaysOnForOffSeasonPeriod() {
        val jan1 = LocalDate.of(2027, Month.JANUARY, 1)
        val jul15 = LocalDate.of(2027, Month.JULY, 15)
        val nov30 = LocalDate.of(2027, Month.NOVEMBER, 30)
        val period = SeasonalSchedule.seasonPeriod(jan1)

        assertEquals("2027-off", period)
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = true, storedPeriod = period, today = jan1))
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = true, storedPeriod = period, today = jul15))
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = true, storedPeriod = period, today = nov30))
    }

    @Test
    fun manualToggleOffInDecemberStaysOffForThatDecember() {
        val dec5 = LocalDate.of(2026, Month.DECEMBER, 5)
        val dec25 = LocalDate.of(2026, Month.DECEMBER, 25)
        val dec31 = LocalDate.of(2026, Month.DECEMBER, 31)
        val period = SeasonalSchedule.seasonPeriod(dec5)

        assertEquals("2026-dec", period)
        assertFalse(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = false, storedPeriod = period, today = dec5))
        assertFalse(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = false, storedPeriod = period, today = dec25))
        assertFalse(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = false, storedPeriod = period, today = dec31))
    }

    @Test
    fun nextDecemberAutoReEnablesRegardlessOfPriorPeriodOverrides() {
        val dec1Next = LocalDate.of(2027, Month.DECEMBER, 1)

        assertEquals("2027-dec", SeasonalSchedule.seasonPeriod(dec1Next))
        // Even if user turned it off during prior off-season ("2027-off")
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = false, storedPeriod = "2027-off", today = dec1Next))
        // Even if user turned it off during previous December ("2026-dec")
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = false, storedPeriod = "2026-dec", today = dec1Next))
        // Even with legacy storedEnabled = false and null period
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = false, storedPeriod = null, today = dec1Next))
    }

    @Test
    fun matchingPeriodWithNullStoredEnabledFallsBackToSeasonDefault() {
        val jan1 = LocalDate.of(2027, Month.JANUARY, 1)
        val dec1 = LocalDate.of(2027, Month.DECEMBER, 1)

        assertFalse(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = null, storedPeriod = "2027-off", today = jan1))
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(storedEnabled = null, storedPeriod = "2027-dec", today = dec1))
    }
}
