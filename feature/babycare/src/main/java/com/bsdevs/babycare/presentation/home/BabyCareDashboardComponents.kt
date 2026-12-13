package com.bsdevs.babycare.presentation.home

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bsdevs.uicomponents.shimmer
import com.bsdevs.babycare.presentation.common.BabyActivity
import com.bsdevs.common.DateTimeUtils
import com.bsdevs.data.NetworkScreenData
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun BabyCareTileRowComponent(
    viewData: BabyCareHomeViewData?,
    tiles: List<NetworkScreenData.TileDataNetwork>,
    onDynamicClick: (String, String) -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
) {

    Row(
        modifier = Modifier
            .horizontalScroll(state = rememberScrollState(), enabled = true)
            .padding(top = 8.dp)
            .wrapContentHeight(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Spacer(modifier = Modifier.width(0.dp))
        tiles.forEach { tile ->
            val subtitle = when (tile.subtitleType) {
                "NAPPY" -> viewData?.lastNappyChange
                "FEEDING" -> {
                    val last = viewData?.lastFeeding
                    val next = viewData?.nextFeedingPrediction
                    if ((last != null) && (next != null)) "$last\n$next" else last ?: next
                }
                "SLEEP" -> {
                    val last = viewData?.lastSleep
                    val next = viewData?.nextSleepPrediction
                    if ((last != null) && (next != null)) "$last\n$next" else last ?: next
                }

                "TEMPERATURE" -> viewData?.lastTemperature
                "MEASUREMENT" -> viewData?.lastMeasurement
                "VACCINATION" -> viewData?.lastVaccination
                "ANALYSIS" -> "View Routine Insights"
                else -> null
            }
            BabyCareTile(
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(end = 12.dp)
                    .heightIn(max = 120.dp),
                title = tile.title,
                subtitle = subtitle,
                icon = mapIconNameToVector(tile.iconName),
                onClick = { onDynamicClick(tile.destination, tile.title) },
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                id = tile.sharedElementKey ?: "tile_${tile.index}",
                isLoading = viewData == null
            )
        }
        Spacer(modifier = Modifier.width(0.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
fun LazyListScope.activityFeedItems(
    viewData: BabyCareHomeViewData?,
    onToggleHeaderCollapse: (String) -> Unit,
    onToggleActivityFilter: (ActivityFilter) -> Unit,
    onDeleteActivity: (BabyActivity) -> Unit,
    onToggleVitaminD: (BabyActivity.Feeding) -> Unit,
    onLoadMore: () -> Unit,
    onNavigateToEditNappyChange: (String) -> Unit,
    onNavigateToEditFeeding: (String) -> Unit,
    onNavigateToEditTemperature: (String) -> Unit,
    onNavigateToEditMeasurement: (String) -> Unit,
    onNavigateToEditVaccination: (String) -> Unit,
    onNavigateToEditSleep: (String) -> Unit = {},
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
) {
    if (viewData == null) {
        // Show Shimmers
        repeat(5) { i ->
            item(key = "activity_shimmer_$i") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .padding(vertical = 4.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .shimmer()
                )
            }
        }
        return
    }

    val activityItems = viewData.activityFeed

    activityItems.forEach { feedItem ->
        when (feedItem) {
            is HomeFeedItem.Header -> {
                stickyHeader(key = "header_${feedItem.title}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { onToggleHeaderCollapse(feedItem.title) }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isCollapsed = viewData.collapsedHeaders.contains(feedItem.title)
                            Text(
                                text = if (isCollapsed) "▶ ${feedItem.title}" else "▼ ${feedItem.title}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.padding(start = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (feedItem.feedingCount > 0) Text(
                                text = "🍼 ${feedItem.feedingCount}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (feedItem.nappyCount > 0) Text(
                                text = "🍃 ${feedItem.nappyCount}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (feedItem.temperatureCount > 0) Text(
                                text = "🌡️ ${feedItem.temperatureCount}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (feedItem.measurementCount > 0) Text(
                                text = "⚖️ ${feedItem.measurementCount}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (feedItem.vaccinationCount > 0) Text(
                                text = "💉 ${feedItem.vaccinationCount}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            is HomeFeedItem.ActivityRow -> {
                val currentActivity = feedItem.activity

                item(key = "row_${currentActivity.id ?: "unknown_${feedItem.hashCode()}"}") {
                    // Pagination trigger
                    val allRows = activityItems.filterIsInstance<HomeFeedItem.ActivityRow>()
                    val globalIndex = allRows.indexOf(feedItem)
                    if ((globalIndex >= allRows.size - 1) && viewData.canLoadMore && !viewData.isLoadingMore) {
                        LaunchedEffect(Unit) { onLoadMore() }
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        val index = activityItems.indexOf(feedItem)
                        val animatedOffset = remember { Animatable(100f) }
                        val animatedAlpha = remember { Animatable(0f) }

                        LaunchedEffect(key1 = true) {
                            delay(((index % 10) * 50L).milliseconds)
                            animatedOffset.animateTo(
                                0f,
                                tween(durationMillis = 400, easing = LinearOutSlowInEasing)
                            )
                        }
                        LaunchedEffect(key1 = true) {
                            delay(((index % 10) * 50L).milliseconds)
                            animatedAlpha.animateTo(1f, tween(durationMillis = 400))
                        }

                        Box(
                            modifier = Modifier.graphicsLayer {
                                translationY = animatedOffset.value
                                alpha = animatedAlpha.value
                            },
                        ) {
                            ActivityFeedItem(
                                item = currentActivity,
                                onEdit = {
                                    val activityId = currentActivity.id
                                    activityId?.let {
                                        when (currentActivity) {
                                            is BabyActivity.Nappy -> onNavigateToEditNappyChange(
                                                activityId
                                            )

                                            is BabyActivity.Feeding -> onNavigateToEditFeeding(
                                                activityId
                                            )

                                            is BabyActivity.Temperature -> onNavigateToEditTemperature(
                                                activityId
                                            )

                                            is BabyActivity.Measurement -> onNavigateToEditMeasurement(
                                                activityId
                                            )

                                            is BabyActivity.Vaccination -> onNavigateToEditVaccination(
                                                activityId
                                            )

                                            is BabyActivity.Sleep -> onNavigateToEditSleep(
                                                activityId
                                            )
                                        }
                                    }
                                },
                                onIconClick = {
                                    val targetFilter = when (currentActivity) {
                                        is BabyActivity.Nappy -> ActivityFilter.NAPPY
                                        is BabyActivity.Feeding -> ActivityFilter.FEEDING
                                        is BabyActivity.Temperature -> ActivityFilter.TEMPERATURE
                                        is BabyActivity.Measurement -> ActivityFilter.MEASUREMENT
                                        is BabyActivity.Vaccination -> ActivityFilter.VACCINATION
                                        is BabyActivity.Sleep -> ActivityFilter.SLEEP
                                    }
                                    onToggleActivityFilter(targetFilter)
                                },
                                onDelete = { onDeleteActivity(currentActivity) },
                                onToggleVitaminD = onToggleVitaminD,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                        }
                    }
                }
            }

            is HomeFeedItem.PredictionCard -> {
                item(key = "prediction_card") {
                    PredictionCard(
                        predictions = feedItem.predictions,
                        activeModel = feedItem.activeModel,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }

    if (viewData.isLoadingMore) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            }
        }
    }

    if (activityItems.isEmpty() && !viewData.isRefreshing) {
        item {
            Text(
                text = "No recent activity recorded.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }
    }
}

// --- Dashboard Components ---

@Composable
fun PredictionCard(
    predictions: Map<String, String>,
    activeModel: String?,
    modifier: Modifier = Modifier
) {
    val zoneId = remember { ZoneId.systemDefault() }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoGraph,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Next Feed Predictions",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Sort models so active is always at the top, or just alpha sort
            val sortedModels = predictions.keys.sorted()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sortedModels.forEach { model ->
                    val timeStr = predictions[model]
                    val formattedTime = DateTimeUtils.formatIsoToTime(timeStr, zoneId) ?: "--:--"
                    val isActive = model == activeModel

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isActive) MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.1f)
                                else Color.Transparent
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isActive) {
                                Text(
                                    "★ ",
                                    color = Color(0xFFFBC02D),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Text(
                                text = model.replaceFirstChar { it.uppercase() },
                                style = if (isActive) MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                else MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            text = formattedTime,
                            style = if (isActive) MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            else MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }
    }
}

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalSharedTransitionApi::class,
    ExperimentalMaterial3Api::class
)
@Composable
fun ActivityFeedItem(
    item: BabyActivity,
    onEdit: () -> Unit,
    onIconClick: () -> Unit,
    onDelete: () -> Unit,
    onToggleVitaminD: (BabyActivity.Feeding) -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
) {
    val (icon, color, onColor) = when (item) {
        is BabyActivity.Nappy -> Triple(
            Icons.Default.ChildCare,
            Color(0xFFE8F5E9),
            Color(0xFF2E7D32)
        )

        is BabyActivity.Feeding -> Triple(
            Icons.Default.Restaurant,
            Color(0xFFE3F2FD),
            Color(0xFF1565C0)
        )

        is BabyActivity.Temperature -> Triple(
            Icons.Default.Thermostat,
            Color(0xFFFFF3E0),
            Color(0xFFE65100)
        )

        is BabyActivity.Measurement -> {
            if (item.dto.isMedical) {
                Triple(Icons.Default.MedicalServices, Color(0xFFFFEBEE), Color(0xFFEF5350))
            } else {
                Triple(Icons.Default.AutoGraph, Color(0xFFE3F2FD), Color(0xFF42A5F5))
            }
        }

        is BabyActivity.Vaccination -> Triple(
            Icons.Default.MedicalServices,
            Color(0xFFFCE4EC),
            Color(0xFFC2185B)
        )

        is BabyActivity.Sleep -> Triple(
            Icons.Default.Bedtime,
            Color(0xFFEDE7F6),
            Color(0xFF512DA8)
        )
    }

    val title = when (item) {
        is BabyActivity.Nappy -> "Nappy Change: ${item.dto.type}"
        is BabyActivity.Feeding -> {
            val side = when (item.dto.mainFeedingSide) {
                "Left" -> "L"
                "Right" -> "R"
                "Both" -> "L/R"
                "Bottle" -> "Bottle"
                else -> "L/R"
            }
            val minutes = item.dto.totalDuration / 60
            val seconds = item.dto.totalDuration % 60
            "Feed ($side) %02d:%02d".format(minutes, seconds)
        }

        is BabyActivity.Temperature -> "Temperature: ${item.dto.temperature}°C"
        is BabyActivity.Measurement -> {
            val weightStr = item.dto.weight?.let {
                "Weight: " + String.format(
                    Locale.getDefault(),
                    "%.2fkg",
                    it
                )
            } ?: ""
            val heightStr = item.dto.height?.let {
                "Height: " + String.format(
                    Locale.getDefault(),
                    "%.1fcm",
                    it
                )
            } ?: ""
            val headStr = item.dto.headCircumference?.let {
                "Head Circ.: " + String.format(
                    Locale.getDefault(),
                    "%.1fcm",
                    it
                )
            } ?: ""
            val typeStr = if (item.dto.isMedical) " (Medical)" else " (Self)"
            "Measurement: ${
                listOf(weightStr, heightStr, headStr).asSequence().filter { it.isNotEmpty() }.joinToString(", ")
            }$typeStr"
        }

        is BabyActivity.Vaccination -> "Vaccination: ${item.dto.vaccinationNames.joinToString(", ")}"
        is BabyActivity.Sleep -> {
            val typeStr = item.sleepType ?: "Nap"
            val hours = item.durationMinutes / 60
            val mins = item.durationMinutes % 60
            val durationStr = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
            "Sleep ($typeStr): $durationStr"
        }
    }

    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.StartToEnd) {
            onDelete(); dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        } else if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            onEdit(); dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            if (direction == SwipeToDismissBoxValue.Settled) return@SwipeToDismissBox
            val bgColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.errorContainer.copy(
                    alpha = 0.5f
                )

                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.primaryContainer.copy(
                    alpha = 0.5f
                )

            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CardDefaults.shape)
                    .background(bgColor)
                    .padding(horizontal = 24.dp),
                contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                val swipeIcon =
                    if (direction == SwipeToDismissBoxValue.StartToEnd) Icons.Default.Delete else Icons.Default.Edit
                Icon(
                    swipeIcon,
                    contentDescription = null,
                    tint = if (direction == SwipeToDismissBoxValue.StartToEnd) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }
    ) {
        with(sharedTransitionScope) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedElement(
                        rememberSharedContentState(key = "activity_card_${item.id}"),
                        animatedVisibilityScope
                    )
                    .combinedClickable(onClick = onEdit, onLongClick = onEdit),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .padding(12.dp)
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(color, CircleShape)
                            .clip(CircleShape)
                            .clickable { onIconClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            icon,
                            contentDescription = "Filter",
                            modifier = Modifier.size(24.dp),
                            tint = onColor
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = title, style = MaterialTheme.typography.bodyMedium)
                        item.comment?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    (item as? BabyActivity.Feeding)?.let { feeding ->
                        FeedingBar(
                            durationSeconds = feeding.dto.totalDuration,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }

                    if (item is BabyActivity.Feeding && item.showVitaminDToggle) {
                        IconButton(
                            onClick = { onToggleVitaminD(item) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (item.hasVitaminD) Icons.Default.WaterDrop else Icons.Outlined.WaterDrop,
                                contentDescription = "Vitamin D Drops",
                                tint = if (item.hasVitaminD) Color(0xFFFBC02D) else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = 0.5f
                                ),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Text(
                        text = item.time ?: "",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedingBar(durationSeconds: Long, modifier: Modifier = Modifier) {
    val durationMinutes = durationSeconds / 60f
    // Target 1.0 for a full 20 min green feed, and 1.2 to represent the transition to gold
    val targetProgress = when {
        durationMinutes > 20f -> 1.2f
        else -> (durationMinutes / 20f).coerceIn(0f, 1f)
    }

    var startAnimation by remember { mutableStateOf(value = false) }
    val animatedProgress by animateFloatAsState(
        targetValue = if (startAnimation) targetProgress else 0f,
        animationSpec = tween(
            durationMillis = if (durationMinutes > 20f) 2500 else 2000,
            delayMillis = 500,
            easing = LinearOutSlowInEasing,
        ),
        label = "FeedingFillAnimation",
    )

    LaunchedEffect(durationSeconds) {
        startAnimation = true
    }

    val brush = when {
        animatedProgress <= 0.5f -> SolidColor(Color.Red)
        animatedProgress <= 1.0f -> {
            val fraction = (animatedProgress - 0.5f) / 0.5f
            val topColor = lerp(Color.Red, Color.Green, fraction)
            Brush.verticalGradient(
                colors = listOf(topColor, Color.Red)
            )
        }

        else -> {
            val goldColor = Color(0xFFFFD700)
            val fraction = ((animatedProgress - 1.0f) / 0.2f).coerceIn(0f, 1f)
            val blendedColor = lerp(Color.Green, goldColor, fraction)
            SolidColor(blendedColor)
        }
    }

    Box(
        modifier = modifier
            .width(8.dp)
            .fillMaxHeight()
            .padding(vertical = 4.dp)
            .background(
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                RoundedCornerShape(4.dp)
            )
            .clip(RoundedCornerShape(4.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .graphicsLayer {
                    scaleY = animatedProgress.coerceAtMost(1f)
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
                .background(brush)
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun BabyCareTile(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    onClick: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    id: String,
    isLoading: Boolean = false
) {
    with(sharedTransitionScope) {
        Card(
            onClick = onClick,
            modifier = modifier.sharedElement(
                rememberSharedContentState(key = "tile_$id"),
                animatedVisibilityScope
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(8.dp)
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isLoading) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .width(60.dp)
                                .height(12.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .shimmer()
                        )
                    } else {
                        subtitle?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 2.dp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun mapIconNameToVector(iconName: String): ImageVector {
    return when (iconName) {
        "ChildCare" -> Icons.Default.ChildCare
        "Restaurant" -> Icons.Default.Restaurant
        "Thermostat" -> Icons.Default.Thermostat
        "AutoGraph" -> Icons.Default.AutoGraph
        "Scale" -> Icons.Default.AutoGraph
        "Vaccines" -> Icons.Default.MedicalServices
        else -> Icons.Default.ChildCare
    }
}
