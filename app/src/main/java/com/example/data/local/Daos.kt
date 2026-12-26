package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {
    @Query("SELECT * FROM foods WHERE isCachedOffline = 1 ORDER BY lastUsedAt DESC")
    fun observeOfflineFoods(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM foods WHERE isFavorite = 1 ORDER BY name ASC")
    fun observeFavorites(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM foods WHERE source = 'CUSTOM' ORDER BY lastUsedAt DESC")
    fun observeCustomFoods(): Flow<List<FoodItemEntity>>

    @Query(
        "SELECT * FROM foods WHERE LOWER(name) LIKE '%' || LOWER(:query) || '%' " +
            "OR LOWER(brand) LIKE '%' || LOWER(:query) || '%' " +
            "OR barcode = :query ORDER BY isFavorite DESC, lastUsedAt DESC LIMIT 80"
    )
    suspend fun searchLocal(query: String): List<FoodItemEntity>

    @Query("SELECT * FROM foods WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): FoodItemEntity?

    @Query("SELECT * FROM foods WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): FoodItemEntity?

    @Query("SELECT COUNT(*) FROM foods")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(food: FoodItemEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(foods: List<FoodItemEntity>)

    @Query("UPDATE foods SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE foods SET isCachedOffline = :cached WHERE id = :id")
    suspend fun setCachedOffline(id: String, cached: Boolean)

    @Query("UPDATE foods SET lastUsedAt = :ts WHERE id = :id")
    suspend fun touchLastUsed(id: String, ts: Long = System.currentTimeMillis())

    @Query("UPDATE foods SET imageUrl = :imageUrl WHERE id = :id")
    suspend fun updateImageUrl(id: String, imageUrl: String?)

    @Delete
    suspend fun delete(food: FoodItemEntity)
}

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary_entries WHERE dateIso = :dateIso ORDER BY timestamp ASC")
    fun observeByDate(dateIso: String): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entries WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    fun observeBetween(startIso: String, endIso: String): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entries WHERE dateIso = :dateIso AND mealType = :mealType")
    suspend fun getByDateAndMeal(dateIso: String, mealType: String): List<DiaryEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: DiaryEntryEntity): Long

    @Update
    suspend fun update(entry: DiaryEntryEntity)

    @Query("DELETE FROM diary_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM diary_entries WHERE dateIso = :dateIso AND foodId = :foodId AND timestamp = :timestamp")
    suspend fun deleteByFoodIdAndTimestamp(dateIso: String, foodId: String, timestamp: Long)

    @Query("UPDATE diary_entries SET syncedToHealthConnect = 1 WHERE id = :id")
    suspend fun markSynced(id: Long)

    @Query("UPDATE diary_entries SET imageUrl = :imageUrl WHERE foodId = :foodId")
    suspend fun updateImageUrlByFoodId(foodId: String, imageUrl: String)

    @Query("SELECT * FROM diary_entries ORDER BY timestamp DESC LIMIT 200")
    fun observeRecent(): Flow<List<DiaryEntryEntity>>
}

@Dao
interface SavedMealDao {
    @Query("SELECT * FROM saved_meals ORDER BY isFavorite DESC, useCount DESC, createdAt DESC")
    fun observeAll(): Flow<List<SavedMealEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(meal: SavedMealEntity): Long

    @Query("UPDATE saved_meals SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE saved_meals SET useCount = useCount + 1 WHERE id = :id")
    suspend fun incrementUseCount(id: Long)

    @Query("DELETE FROM saved_meals WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface HydrationAndShakeDao {
    @Query("SELECT * FROM water_logs WHERE dateIso = :dateIso ORDER BY timestamp DESC")
    fun observeWaterByDate(dateIso: String): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs WHERE dateIso BETWEEN :startIso AND :endIso")
    fun observeWaterBetween(startIso: String, endIso: String): Flow<List<WaterLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWater(log: WaterLogEntity): Long

    @Query("DELETE FROM water_logs WHERE id = :id")
    suspend fun deleteWater(id: Long)

    // v1.1: undo auto-logged "supplement with water" entries by their label tag
    @Query("DELETE FROM water_logs WHERE dateIso = :dateIso AND label = :label")
    suspend fun deleteWaterByLabel(dateIso: String, label: String)

    @Query("SELECT * FROM water_logs WHERE dateIso = :dateIso ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestWater(dateIso: String): WaterLogEntity?

    @Query("SELECT * FROM protein_shake_logs WHERE dateIso = :dateIso ORDER BY timestamp DESC")
    fun observeShakesByDate(dateIso: String): Flow<List<ProteinShakeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShake(log: ProteinShakeLogEntity): Long

    @Query("DELETE FROM protein_shake_logs WHERE id = :id")
    suspend fun deleteShake(id: Long)

    @Query("SELECT * FROM protein_shake_logs WHERE dateIso = :dateIso ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestShake(dateIso: String): ProteinShakeLogEntity?
}

@Dao
interface SupplementDao {
    @Query("SELECT * FROM supplements WHERE isActive = 1 ORDER BY sortOrder ASC, id ASC")
    fun observeActive(): Flow<List<SupplementEntity>>

    @Query("SELECT * FROM supplement_logs WHERE dateIso = :dateIso")
    fun observeLogsForDate(dateIso: String): Flow<List<SupplementLogEntity>>

    @Query("SELECT * FROM supplement_logs WHERE dateIso BETWEEN :startIso AND :endIso")
    fun observeLogsBetween(startIso: String, endIso: String): Flow<List<SupplementLogEntity>>

    @Query("SELECT * FROM supplement_logs WHERE supplementId = :supplementId AND dateIso = :dateIso LIMIT 1")
    suspend fun getLog(supplementId: Long, dateIso: String): SupplementLogEntity?

    @Query("SELECT COUNT(*) FROM supplements")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSupplement(supplement: SupplementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(supplements: List<SupplementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SupplementLogEntity)

    @Query("DELETE FROM supplement_logs WHERE supplementId = :supplementId AND dateIso = :dateIso")
    suspend fun deleteLog(supplementId: Long, dateIso: String)

    @Query("UPDATE supplements SET stockCount = MAX(0, stockCount + :delta) WHERE id = :id")
    suspend fun adjustStock(id: Long, delta: Int)

    @Query("DELETE FROM supplements WHERE id = :id")
    suspend fun deleteSupplement(id: Long)

    // v1.1: purge history when a supplement is removed so logs don't orphan
    @Query("DELETE FROM supplement_logs WHERE supplementId = :supplementId")
    suspend fun deleteLogsForSupplement(supplementId: Long)
}

@Dao
interface BiometricsDao {
    @Query("SELECT * FROM weight_logs ORDER BY dateIso DESC, timestamp DESC")
    fun observeWeights(): Flow<List<WeightLogEntity>>

    @Query("SELECT * FROM weight_logs WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    fun observeWeightsBetween(startIso: String, endIso: String): Flow<List<WeightLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeight(log: WeightLogEntity)

    @Query("DELETE FROM weight_logs WHERE source = 'HEALTH_CONNECT' AND dateIso = :dateIso")
    suspend fun clearHcWeightForDate(dateIso: String)

    @Query("SELECT * FROM workout_burns WHERE dateIso = :dateIso ORDER BY timestamp DESC")
    fun observeWorkoutsByDate(dateIso: String): Flow<List<WorkoutBurnEntity>>

    @Query("SELECT * FROM workout_burns WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    fun observeWorkoutsBetween(startIso: String, endIso: String): Flow<List<WorkoutBurnEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkouts(workouts: List<WorkoutBurnEntity>)

    @Query("DELETE FROM workout_burns WHERE dateIso = :dateIso")
    suspend fun clearWorkoutsForDate(dateIso: String)
}

@Dao
interface MealPrepDao {
    @Query("SELECT * FROM meal_prep_batches ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MealPrepBatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(batch: MealPrepBatchEntity): Long

    @Query("UPDATE meal_prep_batches SET remainingServings = MAX(0, remainingServings - 1) WHERE id = :id")
    suspend fun decrementServing(id: Long)

    @Query("DELETE FROM meal_prep_batches WHERE id = :id")
    suspend fun deleteById(id: Long)
}
