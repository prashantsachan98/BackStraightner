package com.prashantsachan.postureguard

import com.prashantsachan.postureguard.data.PostureDataManager
import com.prashantsachan.postureguard.sensor.PostureAngleCalculator
import com.prashantsachan.postureguard.sensor.PostureScheduleHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class PostureLogicTest {

    @Test
    fun calculateTiltAngle_flatFaceUp_isZeroDegrees() {
        val angle = PostureAngleCalculator.calculateTiltAngle(0f, 0f, 9.81f)
        assertEquals(0f, angle, 0.1f)
    }

    @Test
    fun calculateTiltAngle_uprightPortrait_isNinetyDegrees() {
        val angle = PostureAngleCalculator.calculateTiltAngle(0f, 9.81f, 0f)
        assertEquals(90f, angle, 0.1f)
    }

    @Test
    fun calculateTiltAngle_sidewaysTiltWhileUpright_staysNinetyDegrees() {
        val angle = PostureAngleCalculator.calculateTiltAngle(3f, 9.3f, 0f)
        assertEquals(90f, angle, 0.1f)
    }

    @Test
    fun calculateTiltAngle_fortyFiveDegreeSlouch_isFortyFiveDegrees() {
        val angle = PostureAngleCalculator.calculateTiltAngle(0f, 6.936f, 6.936f)
        assertEquals(45f, angle, 0.2f)
    }

    @Test
    fun calculateTiltAngle_zeroVector_returnsZeroWithoutNaN() {
        val angle = PostureAngleCalculator.calculateTiltAngle(0f, 0f, 0f)
        assertEquals(0f, angle, 0.001f)
    }

    @Test
    fun isPoorPosture_respectsInclusiveRange() {
        assertFalse(PostureAngleCalculator.isPoorPosture(19.9f, 20f, 60f))
        assertTrue(PostureAngleCalculator.isPoorPosture(20f, 20f, 60f))
        assertTrue(PostureAngleCalculator.isPoorPosture(45f, 20f, 60f))
        assertTrue(PostureAngleCalculator.isPoorPosture(60f, 20f, 60f))
        assertFalse(PostureAngleCalculator.isPoorPosture(60.1f, 20f, 60f))
    }

    @Test
    fun daysBetween_handlesConsecutiveAndMultiDayGaps() {
        assertEquals(0, PostureDataManager.daysBetween("2026-12-20", "2026-12-20"))
        assertEquals(1, PostureDataManager.daysBetween("2026-12-19", "2026-12-20"))
        assertEquals(7, PostureDataManager.daysBetween("2026-12-13", "2026-12-20"))
        assertEquals(-1, PostureDataManager.daysBetween("2026-12-21", "2026-12-20"))
    }

    @Test
    fun daysBetween_handlesDstTransition() {
        // US spring-forward DST date (23-hour local day) should still count as 1 calendar day in UTC
        assertEquals(1, PostureDataManager.daysBetween("2026-03-08", "2026-03-09"))
    }

    @Test
    fun getLast7DayLabels_returnsChronologicalLabelsEndingToday() {
        val originalLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            // Sunday, Dec 20, 2026
            val sunday = Calendar.getInstance().apply {
                set(2026, Calendar.DECEMBER, 20, 12, 0, 0)
            }.time
            val labels = PostureDataManager.getLast7DayLabels(sunday)
            assertEquals(listOf("M", "T", "W", "T", "F", "S", "S"), labels)
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun isAngleRangeSafe_validatesBoundsAndSpan() {
        assertTrue(PostureAngleCalculator.isAngleRangeSafe(20f, 60f))
        assertTrue(PostureAngleCalculator.isAngleRangeSafe(15f, 60f))
        assertTrue(PostureAngleCalculator.isAngleRangeSafe(20f, 65f))
        assertTrue(PostureAngleCalculator.isAngleRangeSafe(30f, 35f))

        // Outside hard bounds
        assertFalse(PostureAngleCalculator.isAngleRangeSafe(10f, 40f))
        assertFalse(PostureAngleCalculator.isAngleRangeSafe(30f, 70f))
        // Span too wide (could lock out normal usage)
        assertFalse(PostureAngleCalculator.isAngleRangeSafe(15f, 65f))
        // Span too narrow or inverted
        assertFalse(PostureAngleCalculator.isAngleRangeSafe(40f, 44f))
        assertFalse(PostureAngleCalculator.isAngleRangeSafe(50f, 30f))
        assertFalse(PostureAngleCalculator.isAngleRangeSafe(Float.NaN, 50f))
    }

    @Test
    fun clampAngleRange_repairsUnsafeAndCorruptedValues() {
        assertEquals(20f to 60f, PostureAngleCalculator.clampAngleRange(20f, 60f))
        assertEquals(20f to 60f, PostureAngleCalculator.clampAngleRange(Float.NaN, 60f))

        val (wideMin, wideMax) = PostureAngleCalculator.clampAngleRange(0f, 90f)
        assertTrue(PostureAngleCalculator.isAngleRangeSafe(wideMin, wideMax))

        val (narrowMin, narrowMax) = PostureAngleCalculator.clampAngleRange(40f, 40f)
        assertTrue(PostureAngleCalculator.isAngleRangeSafe(narrowMin, narrowMax))

        val (invertedMin, invertedMax) = PostureAngleCalculator.clampAngleRange(65f, 15f)
        assertTrue(PostureAngleCalculator.isAngleRangeSafe(invertedMin, invertedMax))
    }

    @Test
    fun isInQuietHours_handlesOvernightAndSameDayRanges() {
        // Overnight 23 -> 7
        assertTrue(PostureScheduleHelper.isInQuietHours(23, 23, 7))
        assertTrue(PostureScheduleHelper.isInQuietHours(0, 23, 7))
        assertTrue(PostureScheduleHelper.isInQuietHours(6, 23, 7))
        assertFalse(PostureScheduleHelper.isInQuietHours(7, 23, 7))
        assertFalse(PostureScheduleHelper.isInQuietHours(15, 23, 7))

        // Same day 9 -> 17
        assertTrue(PostureScheduleHelper.isInQuietHours(9, 9, 17))
        assertTrue(PostureScheduleHelper.isInQuietHours(16, 9, 17))
        assertFalse(PostureScheduleHelper.isInQuietHours(17, 9, 17))
        assertFalse(PostureScheduleHelper.isInQuietHours(8, 9, 17))

        // Equal start and end means disabled / never quiet
        assertFalse(PostureScheduleHelper.isInQuietHours(10, 10, 10))
    }

    @Test
    fun remainingPauseMinutes_roundsUpAndClampsToZero() {
        val now = 1_000_000L
        assertEquals(0, PostureScheduleHelper.remainingPauseMinutes(0L, now))
        assertEquals(0, PostureScheduleHelper.remainingPauseMinutes(now - 500L, now))
        assertEquals(1, PostureScheduleHelper.remainingPauseMinutes(now + 1_000L, now))
        assertEquals(30, PostureScheduleHelper.remainingPauseMinutes(now + 30 * 60_000L, now))
        assertFalse(PostureScheduleHelper.isPaused(now - 1L, now))
        assertTrue(PostureScheduleHelper.isPaused(now + 1L, now))
    }

    @Test
    fun formatHour_formatsFriendly12HourLabels() {
        assertEquals("12 AM", PostureScheduleHelper.formatHour(0))
        assertEquals("7 AM", PostureScheduleHelper.formatHour(7))
        assertEquals("12 PM", PostureScheduleHelper.formatHour(12))
        assertEquals("8 PM", PostureScheduleHelper.formatHour(20))
        assertEquals("11 PM", PostureScheduleHelper.formatHour(23))
    }

    @Test
    fun shouldIncrementStreak_requiresMonitoringOnPreviousDay() {
        assertTrue(PostureDataManager.shouldIncrementStreak(prevDayWarnings = 0, dayDiff = 1, wasMonitoredPrevDay = true))
        assertFalse(PostureDataManager.shouldIncrementStreak(prevDayWarnings = 0, dayDiff = 1, wasMonitoredPrevDay = false))
        assertFalse(PostureDataManager.shouldIncrementStreak(prevDayWarnings = 1, dayDiff = 1, wasMonitoredPrevDay = true))
        assertFalse(PostureDataManager.shouldIncrementStreak(prevDayWarnings = 0, dayDiff = 2, wasMonitoredPrevDay = true))
        assertFalse(PostureDataManager.shouldIncrementStreak(prevDayWarnings = 0, dayDiff = 0, wasMonitoredPrevDay = true))
    }
}
