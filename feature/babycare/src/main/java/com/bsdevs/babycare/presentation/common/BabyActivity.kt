package com.bsdevs.babycare.presentation.common

import com.bsdevs.network.dto.FeedingDto
import com.bsdevs.network.dto.MeasurementDto
import com.bsdevs.network.dto.NappyChangeDto
import com.bsdevs.network.dto.TemperatureDto
import com.bsdevs.network.dto.VaccinationDto

sealed class BabyActivity {
    abstract val id: String?
    abstract val date: String?
    abstract val time: String?
    abstract val dateTime: String
    abstract val comment: String?

    data class Nappy(val dto: NappyChangeDto) : BabyActivity() {
        override val id: String? = dto.id
        override val date: String? = dto.date
        override val time: String? = dto.time
        override val dateTime: String = dto.dateTime
        override val comment: String? = dto.comment
    }

    data class Feeding(
        val dto: FeedingDto,
        val showVitaminDToggle: Boolean = false
    ) : BabyActivity() {
        override val id: String? = dto.id
        override val date: String? = dto.date
        override val time: String? = dto.startTime
        override val dateTime: String = dto.dateTime
        override val comment: String? = dto.comment
        val hasVitaminD: Boolean = dto.hasVitaminD
    }

    data class Temperature(val dto: TemperatureDto) : BabyActivity() {
        override val id: String? = dto.id
        override val date: String? = dto.date
        override val time: String? = dto.time
        override val dateTime: String = dto.dateTime
        override val comment: String? = dto.comment
    }

    data class Measurement(val dto: MeasurementDto) : BabyActivity() {
        override val id: String? = dto.id
        override val date: String? = dto.date
        override val time: String? = dto.time
        override val dateTime: String = dto.dateTime
        override val comment: String? = dto.comment
    }

    data class Vaccination(val dto: VaccinationDto) : BabyActivity() {
        override val id: String? = dto.id
        override val date: String? = dto.date
        override val time: String? = dto.time
        override val dateTime: String = dto.dateTime
        override val comment: String? = dto.comment
    }

    data class Sleep(
        override val id: String?,
        override val date: String?,
        override val time: String?,
        override val dateTime: String,
        val durationMinutes: Long,
        val sleepType: String?,
        override val comment: String?
    ) : BabyActivity()

    val dateTimeString: String
        get() = "${date ?: ""}_${time ?: ""}"
}
