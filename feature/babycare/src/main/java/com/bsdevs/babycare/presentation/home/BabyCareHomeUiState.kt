package com.bsdevs.babycare.presentation.home

import com.bsdevs.babycare.presentation.common.BabyActivity
import com.bsdevs.data.NetworkScreenData

sealed class HomeFeedItem {
    data class Header(
        val title: String,
        val feedingCount: Int,
        val nappyCount: Int,
        val temperatureCount: Int,
        val measurementCount: Int,
        val vaccinationCount: Int,
        val sleepCount: Int = 0
    ) : HomeFeedItem()

    data class ActivityRow(val activity: BabyActivity) : HomeFeedItem()

    data class PredictionCard(
        val predictions: Map<String, String>,
        val activeModel: String?
    ) : HomeFeedItem()
}

data class BabyCareHomeViewData(
    val lastNappyChange: String? = null,
    val lastFeeding: String? = null,
    val nextFeedingPrediction: String? = null,
    val lastTemperature: String? = null,
    val lastMeasurement: String? = null,
    val lastVaccination: String? = null,
    val lastSleep: String? = null,
    val nextSleepPrediction: String? = null,
    val activityFeed: List<HomeFeedItem> = emptyList(),
    val dynamicUi: List<NetworkScreenData> = emptyList(),
    val canLoadMore: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isRefreshing: Boolean = false,
    val currentFilter: ActivityFilter = ActivityFilter.NONE,
    val collapsedHeaders: Set<String> = emptySet(),
)

enum class ActivityFilter { NONE, NAPPY, FEEDING, TEMPERATURE, MEASUREMENT, VACCINATION, SLEEP }
