package com.bsdevs.forms.impl

import com.bsdevs.babycare.core.domain.BabyCareRepository
import com.bsdevs.network.dto.BabyEvent
import com.bsdevs.coffeescreen.data.CoffeeRepository
import com.bsdevs.network.dto.CoffeeDto
import com.bsdevs.common.result.Result
import com.bsdevs.data.repository.FormSubmitter
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject

class FormSubmitterImpl @Inject constructor(
    private val coffeeRepository: CoffeeRepository,
    private val babyCareRepository: BabyCareRepository,
) : FormSubmitter {
    override suspend fun submit(userId: String, target: String, entityId: String?, values: Map<String, Any>): Result<Unit> = when (target) {
        "coffeeLog" -> submitCoffee(userId, entityId, values)
        "nappyLog" -> submitNappy(userId, entityId, values)
        "feedingLog" -> submitFeeding(userId, entityId, values)
        "temperatureLog" -> submitTemperature(userId, entityId, values)
        "measurementLog" -> submitMeasurement(userId, entityId, values)
        "vaccinationLog" -> submitVaccination(userId, entityId, values)
        "sleepLog" -> submitSleep(userId, entityId, values)
        else -> Result.Error(IllegalArgumentException("Unknown submit target: $target"))
    }

    private suspend fun submitCoffee(userId: String, entityId: String?, values: Map<String, Any>): Result<Unit> = try {
        val roaster = values["roaster"] as? String ?: ""
        val origins = (values["origin_countries"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        val method = (values["preparation_method"] as? List<*>)?.filterIsInstance<String>()?.firstOrNull() ?: ""
        val roastDate = values["roast_date"] as? String ?: ""
        val label = "$roaster ${origins.joinToString(", ")} $method $roastDate".trim()

        coffeeRepository.uploadCoffee(
            userId = userId,
            coffee = CoffeeDto(
                userId = userId,
                roastDate = roastDate,
                roaster = roaster,
                label = label,
                isDecaf = values["is_decaf"] == "Decaffeinated",
                beanTypes = (values["bean_types"] as? List<*>)?.filterIsInstance<String>(),
                originCountries = origins,
                tastingNotes = (values["tasting_notes"] as? List<*>)?.filterIsInstance<String>(),
                beanPreparationMethod = listOfNotNull(method).ifEmpty { null },
                id = entityId ?: UUID.randomUUID().toString(),
            )
        )
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Error(e)
    }

    private suspend fun submitNappy(userId: String, entityId: String?, values: Map<String, Any>): Result<Unit> = try {
        val date = values["date"] as? String
            ?: return Result.Error(IllegalArgumentException("nappyLog requires 'date' field"))
        val time = values["time"] as? String ?: "00:00"
        
        val utcDateTimeString = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(time))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toString()

        val event = BabyEvent.Nappy(
            id = entityId ?: UUID.randomUUID().toString(),
            time = time,
            dateTimeString = utcDateTimeString,
            nappyType = values["nappy_type"] as? String,
            comment = values["comment"] as? String,
            isPendingSync = true
        )
        entityId?.let {
            babyCareRepository.updateActivityEvent(userId, date, it, event)
        } ?: babyCareRepository.saveActivityEvent(userId, date, event)
        
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Error(e)
    }

    private suspend fun submitTemperature(userId: String, entityId: String?, values: Map<String, Any>): Result<Unit> = try {
        val date = values["date"] as? String
            ?: return Result.Error(IllegalArgumentException("temperatureLog requires 'date' field"))
        val tNum = values["temperature_value"] as? Number
            ?: return Result.Error(IllegalArgumentException("temperatureLog requires 'temperature_value' field"))
        val time = values["time"] as? String ?: "00:00"

        val utcDateTimeString = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(time))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toString()

        val event = BabyEvent.Temperature(
            id = entityId ?: UUID.randomUUID().toString(),
            time = time,
            dateTimeString = utcDateTimeString,
            temperature = tNum.toDouble() / 10.0,
            comment = values["comment"] as? String,
            isPendingSync = true
        )
        entityId?.let {
            babyCareRepository.updateActivityEvent(userId, date, it, event)
        } ?: babyCareRepository.saveActivityEvent(userId, date, event)

        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Error(e)
    }

    private suspend fun submitMeasurement(userId: String, entityId: String?, values: Map<String, Any>): Result<Unit> = try {
        val date = values["date"] as? String
            ?: return Result.Error(IllegalArgumentException("measurementLog requires 'date' field"))
        
        val recordHeight = values["record_height"] == true
        val recordWeight = values["record_weight"] == true
        val recordHead = values["record_head_circumference"] == true
        
        if (!recordHeight && !recordWeight && !recordHead) {
            return Result.Error(IllegalArgumentException("Please record at least height, weight or head circumference"))
        }

        val hNum = values["height_value"] as? Number
        val wNum = values["weight_value"] as? Number
        val hcNum = values["head_circumference_value"] as? Number
        val time = values["time"] as? String ?: "00:00"

        val utcDateTimeString = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(time))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toString()

        val event = BabyEvent.Measurement(
            id = entityId ?: UUID.randomUUID().toString(),
            time = time,
            dateTimeString = utcDateTimeString,
            height = if (recordHeight) (hNum?.toDouble()?.div(10.0) ?: 50.0) else null,
            weight = if (recordWeight) (wNum?.toDouble()?.div(100.0) ?: 3.5) else null,
            headCircumference = if (recordHead) (hcNum?.toDouble()?.div(10.0) ?: 40.0) else null,
            isMedical = values["is_medical"] == true,
            comment = values["comment"] as? String,
            isPendingSync = true
        )
        entityId?.let {
            babyCareRepository.updateActivityEvent(userId, date, it, event)
        } ?: babyCareRepository.saveActivityEvent(userId, date, event)

        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Error(e)
    }

    private suspend fun submitFeeding(userId: String, entityId: String?, values: Map<String, Any>): Result<Unit> = try {
        val date = values["date"] as? String
            ?: return Result.Error(IllegalArgumentException("feedingLog requires 'date' field"))
        
        val bottleStr = values["bottle_amount_ml"] as? String
        val time = values["start_time"] as? String ?: "00:00"

        val utcDateTimeString = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(time))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toString()
        
        val event = BabyEvent.Feeding(
            id = entityId ?: UUID.randomUUID().toString(),
            time = time,
            dateTimeString = utcDateTimeString,
            mainFeedingSide = values["feeding_side"] as? String,
            bottleAmountMl = bottleStr?.toIntOrNull(),
            comment = values["comment"] as? String,
            isPendingSync = true
        )
        entityId?.let {
            babyCareRepository.updateActivityEvent(userId, date, it, event)
        } ?: babyCareRepository.saveActivityEvent(userId, date, event)

        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Error(e)
    }

    private suspend fun submitVaccination(userId: String, entityId: String?, values: Map<String, Any>): Result<Unit> = try {
        val date = values["date"] as? String
            ?: return Result.Error(IllegalArgumentException("vaccinationLog requires 'date' field"))
        val names = (values["vaccination_names"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        val sIdRaw = values["series_id"] as? String
        val seriesId = if (!sIdRaw.isNullOrBlank()) sIdRaw
            else names.firstOrNull()?.replace(Regex("[^a-zA-Z0-9]"), "_")?.lowercase()
            ?: UUID.randomUUID().toString()
        val time = values["time"] as? String ?: "00:00"

        val utcDateTimeString = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(time))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toString()

        val event = BabyEvent.Vaccination(
            id = entityId ?: UUID.randomUUID().toString(),
            time = time,
            dateTimeString = utcDateTimeString,
            vaccinationNames = names,
            location = values["location"] as? String,
            seriesId = seriesId,
            comment = values["comment"] as? String,
            isPendingSync = true
        )
        entityId?.let {
            babyCareRepository.updateActivityEvent(userId, date, it, event)
        } ?: babyCareRepository.saveActivityEvent(userId, date, event)

        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Error(e)
    }

    private suspend fun submitSleep(userId: String, entityId: String?, values: Map<String, Any>): Result<Unit> = try {
        val date = values["date"] as? String
            ?: return Result.Error(IllegalArgumentException("sleepLog requires 'date' field"))
        val time = values["start_time"] as? String ?: values["time"] as? String ?: "00:00"
        val endTime = values["end_time"] as? String

        val duration = if (!endTime.isNullOrBlank()) {
            try {
                val startLocal = LocalTime.parse(time)
                val endLocal = LocalTime.parse(endTime)
                var diff = Duration.between(startLocal, endLocal).toMinutes()
                if (diff < 0) diff += 1440
                diff
            } catch (_: Exception) {
                (values["duration_minutes"] as? Number)?.toLong() ?: 0L
            }
        } else {
            (values["duration_minutes"] as? Number)?.toLong() ?: 0L
        }

        val utcDateTimeString = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(time))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toString()

        val event = BabyEvent.Sleep(
            id = entityId ?: UUID.randomUUID().toString(),
            time = time,
            dateTimeString = utcDateTimeString,
            durationMinutes = duration,
            sleepType = values["sleep_type"] as? String,
            endTime = endTime,
            comment = values["comment"] as? String,
            isPendingSync = true
        )
        entityId?.let {
            babyCareRepository.updateActivityEvent(userId, date, it, event)
        } ?: babyCareRepository.saveActivityEvent(userId, date, event)

        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Error(e)
    }
}
