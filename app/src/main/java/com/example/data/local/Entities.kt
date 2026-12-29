package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "foods")
data class FoodItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val brand: String = "",
    val barcode: String? = null,
    val servingSizeG: Float = 100f,
    val kcalPer100g: Float,
    val proteinPer100g: Float,
    val carbsPer100g: Float,
    val fatPer100g: Float,
    val fiberPer100g: Float = 0f,
    val sugarPer100g: Float = 0f,
    val saturatedFatPer100g: Float = 0f,
    val sodiumMgPer100g: Float = 0f,
    val source: String = "CACHED",
    val proteinQualityScore: Int = 80,
    val pdcaas: Float = 0.9f,
    val diaas: Float = 0.9f,
    val leucinePer100g: Float = 1.0f,
    val proteinCategory: String = "COMPLETE_ANIMAL",
    val aminoProfileNote: String = "",
    val aminoCsv: String = "",
    val animalProteinPer100g: Float = 0f,
    val foodCategory: String = "",
    val imageUrl: String? = null,
    val isFavorite: Boolean = false,
    val isCachedOffline: Boolean = true,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "diary_entries")
data class DiaryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val mealType: String,
    val foodId: String,
    val foodName: String,
    val brand: String = "",
    val grams: Float,
    val kcal: Float,
    val proteinG: Float,
    val carbsG: Float,
    val fatG: Float,
    val fiberG: Float = 0f,
    val sugarG: Float = 0f,
    val sodiumMg: Float = 0f,
    val proteinQualityScore: Int = 80,
    val proteinCategory: String = "COMPLETE_ANIMAL",
    val leucineG: Float = 0f,
    val aminoCsv: String = "",
    val animalProteinG: Float = 0f,
    val foodCategory: String = "",
    val imageUrl: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val syncedToHealthConnect: Boolean = false
)

@Entity(tableName = "saved_meals")
data class SavedMealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mealType: String = "LUNCH",
    val totalKcal: Float,
    val totalProteinG: Float,
    val totalCarbsG: Float,
    val totalFatG: Float,
    val totalFiberG: Float = 0f,
    val avgProteinQuality: Int = 85,
    val itemsJson: String, // serialized list of meal items
    val isFavorite: Boolean = true,
    val useCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val amountMl: Int,
    val label: String = "Water",
    val timestamp: Long = System.currentTimeMillis(),
    val syncedToHealthConnect: Boolean = false
)

@Entity(tableName = "protein_shake_logs")
data class ProteinShakeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val scoops: Float,
    val proteinG: Float,
    val kcal: Float,
    val label: String = "Whey Isolate",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "supplements")
data class SupplementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dose: String,
    val timing: String = "MORNING",
    val stockCount: Int = 30,
    val lowStockThreshold: Int = 7,
    val trackStock: Boolean = false,
    val colorHex: Long = 0xFF93AE76,
    val sortOrder: Int = 0,
    val isActive: Boolean = true,
    // v1.1: schedule — either specific days of week or an every-N-days interval
    val scheduleType: String = "DAILY", // DAILY | DAYS_OF_WEEK | INTERVAL
    val scheduleDays: String = "",     // comma list of java.time.DayOfWeek values, e.g. "1,3,5" for Mon/Wed/Fri
    val intervalDays: Int = 1,         // every N days (INTERVAL mode), base date = createdAt
    val iconType: String = "MEDICINE", // MEDICINE | DRINK
    val waterWithTakeMl: Int = 0,      // ml of water logged automatically when taken
    // v1.1: user-entered nutrient content — CSV "nutrient:amount" pairs (empty = not tracked)
    val nutrientContentCsv: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    /** True when this supplement is scheduled for [date] per its schedule rules. */
    fun isScheduledFor(date: java.time.LocalDate): Boolean {
        return when (scheduleType) {
            "DAYS_OF_WEEK" -> {
                if (scheduleDays.isBlank()) true
                else date.dayOfWeek.value.toString() in scheduleDays.split(",").map { it.trim() }
            }
            "INTERVAL" -> {
                val n = intervalDays.coerceAtLeast(1)
                val created = java.time.Instant.ofEpochMilli(createdAt)
                    .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                val days = java.time.temporal.ChronoUnit.DAYS.between(created, date)
                days >= 0 && days % n == 0L
            }
            else -> true // DAILY
        }
    }
}

@Entity(tableName = "meal_prep_batches")
data class MealPrepBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val totalServings: Int,
    val remainingServings: Int,
    val kcalPerServing: Float,
    val proteinPerServing: Float,
    val carbsPerServing: Float,
    val fatPerServing: Float,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "supplement_logs")
data class SupplementLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val supplementId: Long,
    val dateIso: String,
    val taken: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

// v1.3.0: one weigh-in per calendar day. The unique index backs the app-level rule
// "edit or delete an existing entry instead of adding a second one for the same day",
// so duplicate rows can no longer exist no matter which code path inserts them.
@Entity(
    tableName = "weight_logs",
    indices = [Index(value = ["dateIso"], unique = true)]
)
data class WeightLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val weightKg: Float,
    val source: String = "LOCAL", // LOCAL or HEALTH_CONNECT
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "workout_burns")
data class WorkoutBurnEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val title: String,
    val exerciseType: String,
    val durationMinutes: Int,
    val caloriesBurned: Float,
    val sourceApp: String = "Health Connect",
    val timestamp: Long = System.currentTimeMillis()
)
