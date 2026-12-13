package com.bsdevs.babycare.core.domain

import com.bsdevs.network.dto.BabyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class SleepPredictionEngineTest {

    private val engine = SleepPredictionEngine()

    @Test
    fun `predictNextSleep returns null when lastSleep is null`() {
        assertNull(engine.predictNextSleep(null))
    }

    @Test
    fun `predictNextSleep calculates age-based wake window for 4-month-old infant`() {
        val currentDate = LocalDate.of(2026, 9, 1)
        val birthDate = "2026-05-01" // 4 months old -> base wake window = 120 mins (2h)
        val lastSleep = BabyEvent.Sleep(
            time = "10:00",
            endTime = "11:00",
            durationMinutes = 60,
            sleepType = "Nap"
        )
        val currentTime = LocalTime.of(12, 0) // awake 60 mins

        val prediction = engine.predictNextSleep(
            lastSleep = lastSleep,
            birthDateString = birthDate,
            currentTime = currentTime,
            currentDate = currentDate
        )

        assertNotNull(prediction)
        assertEquals("1h 0m", prediction!!.currentWakeWindowFormatted)
        assertEquals("13:00", prediction.suggestedTimeFormatted)
    }

    @Test
    fun `predictNextSleep shortens next wake window after a catnap`() {
        val currentDate = LocalDate.of(2026, 9, 1)
        val birthDate = "2026-03-01" // 6 months old -> base wake window = 150 mins
        val catnap = BabyEvent.Sleep(
            time = "10:00",
            endTime = "10:30",
            durationMinutes = 30, // Catnap < 40 mins -> 0.8x multiplier (120 mins)
            sleepType = "Nap"
        )
        val currentTime = LocalTime.of(11, 0)

        val prediction = engine.predictNextSleep(
            lastSleep = catnap,
            birthDateString = birthDate,
            currentTime = currentTime,
            currentDate = currentDate
        )

        assertNotNull(prediction)
        assertTrue(prediction!!.recommendationMessage.contains("Short previous nap"))
    }

    @Test
    fun `predictNextSleep suggests night sleep transition when next sleep falls near bedtime threshold`() {
        val currentDate = LocalDate.of(2026, 9, 1)
        val birthDate = "2026-01-01" // 8 months old
        val lastNap = BabyEvent.Sleep(
            time = "17:00",
            endTime = "18:00",
            durationMinutes = 60,
            sleepType = "Nap"
        )
        val currentTime = LocalTime.of(19, 0)

        val prediction = engine.predictNextSleep(
            lastSleep = lastNap,
            birthDateString = birthDate,
            currentTime = currentTime,
            currentDate = currentDate
        )

        assertNotNull(prediction)
        assertTrue(prediction!!.isBedtimeSuggestion)
        assertTrue(prediction.recommendationMessage.contains("Night Sleep"))
    }

    @Test
    fun `predictNextSleep respects late bedtime after 21-30 for late sleeper`() {
        val currentDate = LocalDate.of(2026, 9, 1)
        val birthDate = "2026-01-01"
        val historicalNightSleep = BabyEvent.Sleep(
            time = "21:30",
            endTime = "07:00",
            durationMinutes = 570,
            sleepType = "Night"
        )
        val lateAfternoonNap = BabyEvent.Sleep(
            time = "16:00",
            endTime = "17:00",
            durationMinutes = 60,
            sleepType = "Nap"
        )
        val currentTime = LocalTime.of(18, 0)

        val prediction = engine.predictNextSleep(
            lastSleep = lateAfternoonNap,
            birthDateString = birthDate,
            recentSleepLogs = listOf(historicalNightSleep, lateAfternoonNap),
            currentTime = currentTime,
            currentDate = currentDate
        )

        assertNotNull(prediction)
        assertEquals("19:52", prediction!!.suggestedTimeFormatted)
    }
}
