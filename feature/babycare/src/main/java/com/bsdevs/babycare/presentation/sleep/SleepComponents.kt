package com.bsdevs.babycare.presentation.sleep

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bsdevs.babycare.core.domain.SleepPredictionEngine
import com.bsdevs.network.dto.BabyEvent
import com.bsdevs.network.dto.DailyLogDto
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SleepInsightCardComponent(
    cachedDays: List<DailyLogDto>,
    birthDate: String? = null,
    onLogSleepClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val predictionEngine = remember { SleepPredictionEngine() }
    val sleepEvents = remember(cachedDays) {
        cachedDays.flatMap { day ->
            day.events.filterIsInstance<BabyEvent.Sleep>()
        }.sortedByDescending { it.dateTimeString }
    }

    val lastSleep = sleepEvents.firstOrNull()

    val nextSleepSuggestion = remember(lastSleep, birthDate) {
        if (lastSleep == null) null
        else predictionEngine.predictNextSleep(
            lastSleep = lastSleep,
            birthDateString = birthDate,
            recentSleepLogs = sleepEvents
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Bedtime,
                        contentDescription = "Sleep Insight",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sleep & Wake Window",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (nextSleepSuggestion != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Current Wake Window",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                        Text(
                            text = nextSleepSuggestion.currentWakeWindowFormatted,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Suggested Next Sleep",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                        Text(
                            text = nextSleepSuggestion.suggestedTimeFormatted,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = nextSleepSuggestion.recommendationMessage,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                Text(
                    text = "No sleep logs recorded yet. Tap + to log your baby's sleep and get sleep window predictions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
fun SleepChartComponent(
    cachedDays: List<DailyLogDto>,
    modifier: Modifier = Modifier
) {
    val dailySleepSummaries = remember(cachedDays) {
        cachedDays.map { day ->
            val sleepEvents = day.events.filterIsInstance<BabyEvent.Sleep>()
            val totalMinutes = sleepEvents.sumOf { it.durationMinutes }
            val napsCount = sleepEvents.count { it.sleepType?.lowercase() == "nap" }
            val nightCount = sleepEvents.count { it.sleepType?.lowercase() == "night" }
            DailySleepSummary(
                date = day.date,
                totalMinutes = totalMinutes,
                napsCount = napsCount,
                nightCount = nightCount,
                events = sleepEvents
            )
        }.filter { it.totalMinutes > 0 }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Sleep History",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (dailySleepSummaries.isEmpty()) {
                Text(
                    text = "No sleep history available.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    dailySleepSummaries.forEach { summary ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatDateMMMdd(summary.date),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.width(65.dp)
                            )

                            val maxMinutes = 720f // 12h scale
                            val progress = (summary.totalMinutes.toFloat() / maxMinutes).coerceIn(0.05f, 1f)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(20.dp)
                                    .padding(horizontal = 8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .height(20.dp)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }

                            val hours = summary.totalMinutes / 60
                            val mins = summary.totalMinutes % 60
                            Text(
                                text = if (summary.totalMinutes > 0) "${hours}h ${mins}m" else "0m",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(60.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatDateMMMdd(dateString: String): String {
    return try {
        val cleanDate = dateString.substringBefore("T").substringBefore(" ")
        val localDate = LocalDate.parse(cleanDate)
        localDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
    } catch (_: Exception) {
        dateString.takeLast(5)
    }
}

data class DailySleepSummary(
    val date: String,
    val totalMinutes: Long,
    val napsCount: Int,
    val nightCount: Int,
    val events: List<BabyEvent.Sleep>
)
