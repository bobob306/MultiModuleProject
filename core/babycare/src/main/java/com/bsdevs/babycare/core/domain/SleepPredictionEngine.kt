package com.bsdevs.babycare.core.domain

import com.bsdevs.network.dto.BabyEvent
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

data class SleepPrediction(
    val currentWakeWindowFormatted: String,
    val suggestedTimeFormatted: String,
    val recommendationMessage: String,
    val targetWakeWindowMinutes: Long,
    val isBedtimeSuggestion: Boolean = false,
)

@Singleton
class SleepPredictionEngine @Inject constructor() {

    fun predictNextSleep(
        lastSleep: BabyEvent.Sleep?,
        birthDateString: String? = null,
        recentSleepLogs: List<BabyEvent.Sleep> = emptyList(),
        currentTime: LocalTime = LocalTime.now(),
        currentDate: LocalDate = LocalDate.now(),
    ): SleepPrediction? {
        if (lastSleep == null) return null

        val formatter = DateTimeFormatter.ofPattern("HH:mm")
        val startTime = try {
            LocalTime.parse(lastSleep.time, formatter)
        } catch (_: Exception) {
            currentTime
        }

        val endTime = if (!lastSleep.endTime.isNullOrBlank()) {
            try {
                LocalTime.parse(lastSleep.endTime, formatter)
            } catch (_: Exception) {
                startTime.plusMinutes(lastSleep.durationMinutes)
            }
        } else {
            startTime.plusMinutes(lastSleep.durationMinutes)
        }

        // 1. Age-Based Base Wake Window (in minutes)
        val babyAgeMonths = calculateAgeInMonths(birthDateString, currentDate)
        val ageBaseWakeWindow = getBaseWakeWindowForAge(babyAgeMonths)

        // 2. Personalized Time-of-Day Wake Window
        // Checks baby's actual historical wake windows for this specific time-of-day slot
        val historicalSlotAverage = calculateHistoricalSlotWakeWindow(recentSleepLogs, endTime)
        val overallHistoricalAverage = calculateHistoricalAverageWakeWindow(recentSleepLogs)

        val targetBaseMinutes = when {
            historicalSlotAverage != null -> {
                // 70% slot-specific baby history + 30% age baseline
                (historicalSlotAverage * 0.70f + ageBaseWakeWindow * 0.30f).toLong()
            }
            overallHistoricalAverage != null -> {
                // Fall back to overall historical average blended with age baseline
                val defaultMultiplier = getDefaultTimeOfDayMultiplier(endTime)
                ((overallHistoricalAverage * 0.60f + ageBaseWakeWindow * 0.40f) * defaultMultiplier).toLong()
            }
            else -> {
                // Default age baseline with standard progression
                (ageBaseWakeWindow * getDefaultTimeOfDayMultiplier(endTime)).toLong()
            }
        }

        // 3. Nap Duration / Quality Recovery Factor
        // Short catnaps (<40 mins) mean lower recovery -> shorter next wake window (80%)
        val napMultiplier = when {
            lastSleep.durationMinutes in 1..39 -> 0.80f
            lastSleep.durationMinutes >= 90 -> 1.10f
            else -> 1.0f
        }

        // Calculate Final Target Wake Window
        val targetWakeWindowMinutes = (targetBaseMinutes * napMultiplier).toLong()

        // Current Wake Window
        var wakeMinutes = Duration.between(endTime, currentTime).toMinutes()
        if (wakeMinutes < 0) wakeMinutes += 1440 // wrap midnight

        val wakeHours = wakeMinutes / 60
        val wakeMins = wakeMinutes % 60
        val wakeWindowStr = if (wakeHours > 0) "${wakeHours}h ${wakeMins}m" else "${wakeMins}m"

        val suggestedTime = endTime.plusMinutes(targetWakeWindowMinutes)

        // 5. Pre-bedtime / "Forbidden Zone" Guardrail
        // Dynamically detects baby's typical bedtime (defaulting to ~21:00 for late sleepers if unlogged)
        val bedtimeThreshold = calculateBedtimeThreshold(recentSleepLogs)
        val isBedtimeSuggestion = suggestedTime >= bedtimeThreshold &&
                (lastSleep.sleepType?.lowercase() == "nap" || currentTime >= bedtimeThreshold)

        val remainingMinutes = targetWakeWindowMinutes - wakeMinutes
        val recommendationMsg = buildRecommendationMessage(
            remainingMinutes = remainingMinutes,
            suggestedTimeFormatted = suggestedTime.format(formatter),
            wakeWindowStr = wakeWindowStr,
            isBedtimeSuggestion = isBedtimeSuggestion,
            lastSleepDuration = lastSleep.durationMinutes
        )

        return SleepPrediction(
            currentWakeWindowFormatted = wakeWindowStr,
            suggestedTimeFormatted = suggestedTime.format(formatter),
            recommendationMessage = recommendationMsg,
            targetWakeWindowMinutes = targetWakeWindowMinutes,
            isBedtimeSuggestion = isBedtimeSuggestion
        )
    }

    private fun calculateAgeInMonths(birthDateString: String?, currentDate: LocalDate): Double? {
        if (birthDateString.isNullOrBlank()) return null
        return try {
            val birthDate = LocalDate.parse(birthDateString)
            ChronoUnit.DAYS.between(birthDate, currentDate) / 30.4375
        } catch (_: Exception) {
            null
        }
    }

    private fun getBaseWakeWindowForAge(ageMonths: Double?): Long {
        if (ageMonths == null) return 120L // default 2 hours if age unknown
        return when {
            ageMonths < 3.0 -> 75L    // 1h 15m (0-3 months)
            ageMonths < 6.0 -> 120L   // 2 hours (3-6 months)
            ageMonths < 9.0 -> 150L   // 2.5 hours (6-9 months)
            ageMonths < 12.0 -> 180L  // 3 hours (9-12 months)
            ageMonths < 18.0 -> 240L  // 4 hours (12-18 months)
            else -> 300L              // 5 hours (18+ months)
        }
    }

    private fun calculateHistoricalAverageWakeWindow(recentLogs: List<BabyEvent.Sleep>): Long? {
        if (recentLogs.size < 3) return null
        val sortedLogs = recentLogs.sortedBy { it.dateTimeString }
        val gaps = mutableListOf<Long>()
        val formatter = DateTimeFormatter.ofPattern("HH:mm")

        for (i in 0 until sortedLogs.size - 1) {
            val current = sortedLogs[i]
            val next = sortedLogs[i + 1]
            try {
                val endLocal = if (!current.endTime.isNullOrBlank()) {
                    LocalTime.parse(current.endTime, formatter)
                } else {
                    LocalTime.parse(current.time, formatter).plusMinutes(current.durationMinutes)
                }
                val nextStartLocal = LocalTime.parse(next.time, formatter)
                val gap = Duration.between(endLocal, nextStartLocal).toMinutes()
                if (gap in 30..360) {
                    gaps.add(gap)
                }
            } catch (_: Exception) { }
        }

        return if (gaps.isNotEmpty()) gaps.average().toLong() else null
    }

    private fun calculateHistoricalSlotWakeWindow(
        recentLogs: List<BabyEvent.Sleep>,
        endTime: LocalTime
    ): Float? {
        if (recentLogs.size < 2) return null
        val sortedLogs = recentLogs.sortedBy { it.dateTimeString }
        val slotGaps = mutableListOf<Long>()
        val formatter = DateTimeFormatter.ofPattern("HH:mm")

        for (i in 0 until sortedLogs.size - 1) {
            val current = sortedLogs[i]
            val next = sortedLogs[i + 1]
            try {
                val endLocal = if (!current.endTime.isNullOrBlank()) {
                    LocalTime.parse(current.endTime, formatter)
                } else {
                    LocalTime.parse(current.time, formatter).plusMinutes(current.durationMinutes)
                }
                if (isSameTimeOfDaySlot(endLocal, endTime)) {
                    val nextStartLocal = LocalTime.parse(next.time, formatter)
                    val gap = Duration.between(endLocal, nextStartLocal).toMinutes()
                    if (gap in 30..360) {
                        slotGaps.add(gap)
                    }
                }
            } catch (_: Exception) { }
        }

        return if (slotGaps.isNotEmpty()) slotGaps.average().toFloat() else null
    }

    private fun isSameTimeOfDaySlot(t1: LocalTime, t2: LocalTime): Boolean {
        fun getSlot(t: LocalTime) = when (t.hour) {
            in 5..10 -> 0   // Morning
            in 11..15 -> 1  // Midday / Early Afternoon
            in 16..21 -> 2  // Late Afternoon / Evening
            else -> 3       // Night
        }
        return getSlot(t1) == getSlot(t2)
    }

    private fun getDefaultTimeOfDayMultiplier(time: LocalTime): Float {
        return when (time.hour) {
            in 6..10 -> 0.90f
            in 11..16 -> 1.00f
            in 17..23 -> 1.15f
            else -> 1.00f
        }
    }

    private fun calculateBedtimeThreshold(recentLogs: List<BabyEvent.Sleep>): LocalTime {
        val formatter = DateTimeFormatter.ofPattern("HH:mm")
        val nightStarts = recentLogs.filter {
            it.sleepType?.lowercase() == "night" || (try { LocalTime.parse(it.time, formatter).hour >= 19 } catch (_: Exception) { false })
        }.mapNotNull {
            try { LocalTime.parse(it.time, formatter) } catch (_: Exception) { null }
        }

        if (nightStarts.isNotEmpty()) {
            val avgSecondOfDay = nightStarts.map { it.toSecondOfDay() }.average().toLong()
            // Threshold is 1 hour before typical night sleep start time (min 19:00)
            val thresholdSeconds = (avgSecondOfDay - 3600).coerceAtLeast(19 * 3600L)
            return LocalTime.ofSecondOfDay(thresholdSeconds % 86400)
        }

        // Default bedtime threshold to 20:30 (1h before late 21:30 sleep) for late-sleeping babies
        return LocalTime.of(20, 30)
    }

    private fun buildRecommendationMessage(
        remainingMinutes: Long,
        suggestedTimeFormatted: String,
        wakeWindowStr: String,
        isBedtimeSuggestion: Boolean,
        lastSleepDuration: Long
    ): String {
        val catnapPrefix = if (lastSleepDuration in 1..39) "Short previous nap (${lastSleepDuration}m). " else ""

        if (isBedtimeSuggestion) {
            return "${catnapPrefix}Late afternoon: consider transitioning directly to Night Sleep around $suggestedTimeFormatted instead of another nap."
        }

        return when {
            remainingMinutes > 15 -> "${catnapPrefix}Baby likely ready for next sleep around $suggestedTimeFormatted (in ${remainingMinutes}m)."
            remainingMinutes in -15..15 -> "${catnapPrefix}Optimal sleep window is right now ($suggestedTimeFormatted)."
            else -> "${catnapPrefix}Baby has been awake for $wakeWindowStr. Watch for sleepiness cues!"
        }
    }
}
