package com.example.data.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.MealType as HcMealType
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Volume
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.WeightLogEntity
import com.example.data.local.WorkoutBurnEntity
import com.example.data.model.MealType
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.roundToInt

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthConnectStatus(
    val availability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val grantedPermissions: Set<String> = emptySet(),
    val isConnected: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
    val lastSyncMessage: String? = null
) {
    val allRequiredGranted: Boolean
        get() = grantedPermissions.containsAll(HealthConnectManager.REQUIRED_PERMISSIONS)
}

data class HealthConnectPullResult(
    val workouts: List<WorkoutBurnEntity>,
    val activeCaloriesForDate: Float,
    val weights: List<WeightLogEntity>
)

class HealthConnectManager(private val context: Context) {

    companion object {
        val REQUIRED_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(ExerciseSessionRecord::class),
            HealthPermission.getReadPermission(WeightRecord::class),
            HealthPermission.getWritePermission(WeightRecord::class),
            HealthPermission.getReadPermission(NutritionRecord::class),
            HealthPermission.getWritePermission(NutritionRecord::class),
            HealthPermission.getReadPermission(HydrationRecord::class),
            HealthPermission.getWritePermission(HydrationRecord::class)
        )
    }

    fun getAvailability(): HealthConnectAvailability {
        return try {
            when (HealthConnectClient.getSdkStatus(context)) {
                HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                    HealthConnectAvailability.UPDATE_REQUIRED
                else -> HealthConnectAvailability.UNAVAILABLE
            }
        } catch (_: Throwable) {
            HealthConnectAvailability.UNAVAILABLE
        }
    }

    private fun getClientOrNull(): HealthConnectClient? {
        if (getAvailability() != HealthConnectAvailability.AVAILABLE) return null
        return try {
            HealthConnectClient.getOrCreate(context)
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun getGrantedPermissions(): Set<String> {
        val client = getClientOrNull() ?: return emptySet()
        return try {
            client.permissionController.getGrantedPermissions()
        } catch (_: Throwable) {
            emptySet()
        }
    }

    fun buildInstallOrSettingsIntent(): Intent {
        val providerPackage = "com.google.android.apps.healthdata"
        return when (getAvailability()) {
            HealthConnectAvailability.UPDATE_REQUIRED -> Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$providerPackage&url=healthconnect%3A%2F%2Fonboarding")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            else -> Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    suspend fun pullForDateAndRecentWeights(date: LocalDate): Result<HealthConnectPullResult> =
        pullRange(date, date)

    /**
     * v1.1: reads Health Connect data for a whole date range in bulk (one request per
     * record type instead of one per day) — used for the initial backfill of past data.
     * The returned [HealthConnectPullResult.workouts] carry their own dateIso per record.
     */
    suspend fun pullRange(start: LocalDate, endInclusive: LocalDate): Result<HealthConnectPullResult> {
        val client = getClientOrNull()
            ?: return Result.failure(IllegalStateException("Health Connect is unavailable on this device."))
        return try {
            val zone = ZoneId.systemDefault()
            val startInstant = start.atStartOfDay(zone).toInstant()
            val endInstant = endInclusive.plusDays(1).atStartOfDay(zone).toInstant()
            val granted = client.permissionController.getGrantedPermissions()

            val workouts = mutableListOf<WorkoutBurnEntity>()
            var activeKcal = 0f

            if (granted.contains(HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class))) {
                val activeResp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = ActiveCaloriesBurnedRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
                    )
                )
                // group per-day so residual-burn logic still works per date
                val byDay = activeResp.records.groupBy { it.startTime.atZone(zone).toLocalDate() }
                byDay.forEach { (d, recs) ->
                    val dayActive = recs.sumOf { it.energy.inKilocalories }.toFloat()
                    dayActiveKcal[d] = dayActive
                    activeKcal += dayActive
                }
            }

            if (granted.contains(HealthPermission.getReadPermission(ExerciseSessionRecord::class))) {
                val sessionsResp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = ExerciseSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
                    )
                )
                for (session in sessionsResp.records) {
                    val sessionCalories = if (
                        granted.contains(HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class))
                    ) {
                        val calResp = client.readRecords(
                            ReadRecordsRequest(
                                recordType = TotalCaloriesBurnedRecord::class,
                                timeRangeFilter = TimeRangeFilter.between(session.startTime, session.endTime)
                            )
                        )
                        calResp.records.sumOf { it.energy.inKilocalories }.toFloat()
                    } else 0f

                    val durationMin = Duration.between(session.startTime, session.endTime)
                        .toMinutes().toInt().coerceAtLeast(1)
                    val d = session.startTime.atZone(zone).toLocalDate()
                    workouts.add(
                        WorkoutBurnEntity(
                            id = "hc_${session.metadata.id}",
                            dateIso = d.toString(),
                            title = session.title?.takeIf { it.isNotBlank() }
                                ?: exerciseTypeLabel(session.exerciseType),
                            exerciseType = exerciseTypeLabel(session.exerciseType),
                            durationMinutes = durationMin,
                            caloriesBurned = sessionCalories,
                            sourceApp = session.metadata.dataOrigin.packageName
                                .substringAfterLast('.').replaceFirstChar { it.uppercase() },
                            timestamp = session.startTime.toEpochMilli()
                        )
                    )
                }
            }

            // Residual active burn per day (wearable activity without a session)
            val sessionKcalByDay = workouts.groupBy { it.dateIso }
                .mapValues { (_, list) -> list.sumOf { it.caloriesBurned.toDouble() }.toFloat() }
            dayActiveKcal.forEach { (d, dayActive) ->
                val sessionSum = sessionKcalByDay[d.toString()] ?: 0f
                if (dayActive > 1f && dayActive > sessionSum) {
                    workouts.add(
                        WorkoutBurnEntity(
                            id = "hc_active_${d}",
                            dateIso = d.toString(),
                            title = "Active Movement Burn",
                            exerciseType = "Daily Activity",
                            durationMinutes = 0,
                            caloriesBurned = (dayActive - sessionSum).coerceAtLeast(0f),
                            sourceApp = "Health Connect",
                            timestamp = d.atStartOfDay(zone).toInstant().toEpochMilli()
                        )
                    )
                }
            }

            val weights = mutableListOf<WeightLogEntity>()
            if (granted.contains(HealthPermission.getReadPermission(WeightRecord::class))) {
                val weightResp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = WeightRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
                    )
                )
                for (w in weightResp.records) {
                    val d = w.time.atZone(zone).toLocalDate()
                    weights.add(
                        WeightLogEntity(
                            dateIso = d.toString(),
                            weightKg = w.weight.inKilograms.toFloat(),
                            source = "HEALTH_CONNECT",
                            timestamp = w.time.toEpochMilli()
                        )
                    )
                }
            }

            dayActiveKcal.clear()
            Result.success(
                HealthConnectPullResult(
                    workouts = workouts,
                    activeCaloriesForDate = maxOf(activeKcal, workouts.sumOf { it.caloriesBurned.toDouble() }.toFloat()),
                    weights = weights
                )
            )
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    // per-day active kcal accumulator for range pulls
    private val dayActiveKcal = mutableMapOf<LocalDate, Float>()

    suspend fun writeNutritionEntry(entry: DiaryEntryEntity): Boolean {
        val client = getClientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.contains(HealthPermission.getWritePermission(NutritionRecord::class))) {
                return false
            }
            val start = Instant.ofEpochMilli(entry.timestamp)
            val end = start.plusSeconds(60)
            val offset = ZoneOffset.systemDefault().rules.getOffset(start)
            val hcMeal = when (MealType.fromName(entry.mealType)) {
                MealType.BREAKFAST -> HcMealType.MEAL_TYPE_BREAKFAST
                MealType.LUNCH -> HcMealType.MEAL_TYPE_LUNCH
                MealType.DINNER -> HcMealType.MEAL_TYPE_DINNER
                MealType.SNACK -> HcMealType.MEAL_TYPE_SNACK
            }
            val record = NutritionRecord(
                startTime = start,
                startZoneOffset = offset,
                endTime = end,
                endZoneOffset = offset,
                name = entry.foodName,
                mealType = hcMeal,
                energy = Energy.kilocalories(entry.kcal.toDouble()),
                protein = Mass.grams(entry.proteinG.toDouble()),
                totalCarbohydrate = Mass.grams(entry.carbsG.toDouble()),
                totalFat = Mass.grams(entry.fatG.toDouble()),
                dietaryFiber = Mass.grams(entry.fiberG.toDouble()),
                sugar = Mass.grams(entry.sugarG.toDouble()),
                sodium = Mass.milligrams(entry.sodiumMg.toDouble()),
                metadata = Metadata.manualEntry()
            )
            client.insertRecords(listOf(record))
            true
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun writeHydration(amountMl: Int, timestampMs: Long): Boolean {
        val client = getClientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.contains(HealthPermission.getWritePermission(HydrationRecord::class))) {
                return false
            }
            val start = Instant.ofEpochMilli(timestampMs)
            val end = start.plusSeconds(30)
            val offset = ZoneOffset.systemDefault().rules.getOffset(start)
            val record = HydrationRecord(
                startTime = start,
                startZoneOffset = offset,
                endTime = end,
                endZoneOffset = offset,
                volume = Volume.liters(amountMl / 1000.0),
                metadata = Metadata.manualEntry()
            )
            client.insertRecords(listOf(record))
            true
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun writeWeight(weightKg: Float, timestampMs: Long): Boolean {
        val client = getClientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.contains(HealthPermission.getWritePermission(WeightRecord::class))) {
                return false
            }
            val time = Instant.ofEpochMilli(timestampMs)
            val offset = ZoneOffset.systemDefault().rules.getOffset(time)
            val record = WeightRecord(
                time = time,
                zoneOffset = offset,
                weight = Mass.kilograms(weightKg.toDouble()),
                metadata = Metadata.manualEntry()
            )
            client.insertRecords(listOf(record))
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun exerciseTypeLabel(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Running"
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Walking"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Strength Training"
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> "Weightlifting"
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "HIIT"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Swimming"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "Hiking"
        ExerciseSessionRecord.EXERCISE_TYPE_ROWING -> "Rowing"
        else -> "Workout"
    }

    // -------------------------------------------------------------------------
    // v1.3.0: weigh-in housekeeping + "import from Health Connect" reads
    // -------------------------------------------------------------------------

    /**
     * Removes the weight records this app wrote on [date]. Health Connect only lets an
     * app delete its own records, so weigh-ins written by other apps (scales, fitness
     * trackers) are left untouched.
     */
    suspend fun deleteOwnWeightForDay(date: LocalDate): Boolean {
        val client = getClientOrNull() ?: return false
        return try {
            val zone = ZoneId.systemDefault()
            val start = date.atStartOfDay(zone).toInstant()
            val end = date.plusDays(1).atStartOfDay(zone).toInstant()
            client.deleteRecords(WeightRecord::class, TimeRangeFilter.between(start, end))
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * v1.3.0: removes the hydration record this app wrote at [timestampMs] (±1 s), so undoing
     * a drink in TrackBrat also retracts it from Health Connect. Records from other apps stay.
     */
    suspend fun deleteOwnHydrationNear(timestampMs: Long): Boolean {
        val client = getClientOrNull() ?: return false
        return try {
            client.deleteRecords(
                HydrationRecord::class,
                TimeRangeFilter.between(
                    Instant.ofEpochMilli(timestampMs - 1_000L),
                    Instant.ofEpochMilli(timestampMs + 1_000L)
                )
            )
            true
        } catch (_: Throwable) {
            false
        }
    }

    /** Plain nutrition reading used by the Health Connect import. */
    data class HcNutrition(
        val name: String,
        val mealType: Int,
        val startMs: Long,
        val kcal: Float,
        val proteinG: Float,
        val carbsG: Float,
        val fatG: Float,
        val fiberG: Float,
        val sugarG: Float,
        val sodiumMg: Float,
        val sourceApp: String
    )

    /** Reads every nutrition record any app stored in [start, endInclusive]. */
    suspend fun readNutritionRange(start: LocalDate, endInclusive: LocalDate): List<HcNutrition> {
        val client = getClientOrNull() ?: return emptyList()
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.contains(HealthPermission.getReadPermission(NutritionRecord::class))) return emptyList()
            val zone = ZoneId.systemDefault()
            val startInstant = start.atStartOfDay(zone).toInstant()
            val endInstant = endInclusive.plusDays(1).atStartOfDay(zone).toInstant()
            val resp = client.readRecords(
                ReadRecordsRequest(
                    recordType = NutritionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
                )
            )
            resp.records.mapNotNull { r ->
                val kcal = r.energy?.inKilocalories?.toFloat() ?: return@mapNotNull null
                HcNutrition(
                    name = r.name?.takeIf { it.isNotBlank() } ?: "Food",
                    mealType = r.mealType,
                    startMs = r.startTime.toEpochMilli(),
                    kcal = kcal,
                    proteinG = r.protein?.inGrams?.toFloat() ?: 0f,
                    carbsG = r.totalCarbohydrate?.inGrams?.toFloat() ?: 0f,
                    fatG = r.totalFat?.inGrams?.toFloat() ?: 0f,
                    fiberG = r.dietaryFiber?.inGrams?.toFloat() ?: 0f,
                    sugarG = r.sugar?.inGrams?.toFloat() ?: 0f,
                    sodiumMg = r.sodium?.inMilligrams?.toFloat() ?: 0f,
                    sourceApp = r.metadata.dataOrigin.packageName
                )
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /** Reads every hydration record any app stored in [start, endInclusive] as (startMs, ml). */
    suspend fun readHydrationRange(start: LocalDate, endInclusive: LocalDate): List<Pair<Long, Int>> {
        val client = getClientOrNull() ?: return emptyList()
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.contains(HealthPermission.getReadPermission(HydrationRecord::class))) return emptyList()
            val zone = ZoneId.systemDefault()
            val startInstant = start.atStartOfDay(zone).toInstant()
            val endInstant = endInclusive.plusDays(1).atStartOfDay(zone).toInstant()
            val resp = client.readRecords(
                ReadRecordsRequest(
                    recordType = HydrationRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
                )
            )
            resp.records.map { it.startTime.toEpochMilli() to (it.volume.inLiters * 1000.0).roundToInt() }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /** Reads every weight record any app stored in [start, endInclusive] as (epochDay, kg, timeMs). */
    suspend fun readWeightRange(start: LocalDate, endInclusive: LocalDate): List<Triple<LocalDate, Float, Long>> {
        val client = getClientOrNull() ?: return emptyList()
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.contains(HealthPermission.getReadPermission(WeightRecord::class))) return emptyList()
            val zone = ZoneId.systemDefault()
            val startInstant = start.atStartOfDay(zone).toInstant()
            val endInstant = endInclusive.plusDays(1).atStartOfDay(zone).toInstant()
            val resp = client.readRecords(
                ReadRecordsRequest(
                    recordType = WeightRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
                )
            )
            resp.records.map { Triple(it.time.atZone(zone).toLocalDate(), it.weight.inKilograms.toFloat(), it.time.toEpochMilli()) }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
