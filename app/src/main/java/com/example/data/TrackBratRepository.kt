package com.example.data

import com.example.data.health.HealthConnectManager
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.FoodImageCache
import com.example.data.local.FoodItemEntity
import com.example.data.local.MealPrepBatchEntity
import com.example.data.local.TrackBratDatabase
import com.example.data.local.ProteinShakeLogEntity
import com.example.data.local.SavedMealEntity
import com.example.data.local.SeedCatalog
import com.example.data.local.SupplementEntity
import com.example.data.local.SupplementLogEntity
import com.example.data.local.WaterLogEntity
import com.example.data.local.WeightLogEntity
import com.example.data.local.WorkoutBurnEntity
import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.GymManeFoodCatalog
import com.example.data.model.AminoAcidMath
import com.example.data.model.FoodSource
import com.example.data.model.MealType
import com.example.data.model.ProteinCategory
import com.example.data.model.ProteinQualityScorer
import com.example.data.prefs.UserGoals
import com.example.data.prefs.UserPreferencesStore
import com.example.data.remote.OpenFoodFactsClient
import com.example.data.remote.toFoodEntity
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

@JsonClass(generateAdapter = true)
data class SavedMealItemPayload(
    val foodId: String,
    val foodName: String,
    val brand: String,
    val grams: Float,
    val kcal: Float,
    val proteinG: Float,
    val carbsG: Float,
    val fatG: Float,
    val fiberG: Float,
    val sugarG: Float,
    val sodiumMg: Float,
    val proteinQualityScore: Int,
    val proteinCategory: String,
    val leucineG: Float,
    val aminoCsv: String = "",
    val animalProteinG: Float = 0f,
    val foodCategory: String = "",
    val imageUrl: String? = null
)

data class FoodSearchResult(
    val localMatches: List<FoodItemEntity>,
    val remoteMatches: List<FoodItemEntity>,
    val offlineError: String? = null
)

class TrackBratRepository(
    private val db: TrackBratDatabase,
    val prefs: UserPreferencesStore,
    val healthConnect: HealthConnectManager,
    val imageCache: FoodImageCache
) {
    private val foodDao = db.foodDao()
    private val diaryDao = db.diaryDao()
    private val savedMealDao = db.savedMealDao()
    private val hydrationDao = db.hydrationDao()
    private val supplementDao = db.supplementDao()
    private val biometricsDao = db.biometricsDao()
    private val mealPrepDao = db.mealPrepDao()

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val mealItemListAdapter = moshi.adapter<List<SavedMealItemPayload>>(
        Types.newParameterizedType(List::class.java, SavedMealItemPayload::class.java)
    )

    val goalsFlow: Flow<UserGoals> = prefs.goalsFlow

    suspend fun ensureSeeded(context: Context) = withContext(Dispatchers.IO) {
        val builtins = SeedCatalog.buildBuiltinFoods()
        foodDao.insertAllIgnore(builtins)
        // Ensure existing built-in rows always carry their GymMane 3D food image
        builtins.forEach { b ->
            val existing = foodDao.findById(b.id)
            if (existing != null && existing.imageUrl.isNullOrBlank() && !b.imageUrl.isNullOrBlank()) {
                foodDao.updateImageUrl(b.id, b.imageUrl)
            }
        }
        // Import all 561 open-source offline foods from GymMane's assets/data/foods.tsv
        if (foodDao.findById("gm_banana") == null) {
            val gymManeFoods = GymManeFoodCatalog.loadAll(context)
            if (gymManeFoods.isNotEmpty()) {
                gymManeFoods.chunked(200).forEach { batch ->
                    foodDao.insertAllIgnore(batch)
                }
            }
        }
        if (supplementDao.count() == 0) {
            supplementDao.insertAll(SeedCatalog.buildDefaultSupplements())
        }
    }

    // Reactive streams
    fun observeDiary(dateIso: String): Flow<List<DiaryEntryEntity>> = diaryDao.observeByDate(dateIso)
    fun observeDiaryRange(startIso: String, endIso: String): Flow<List<DiaryEntryEntity>> =
        diaryDao.observeBetween(startIso, endIso)
    fun observeWater(dateIso: String): Flow<List<WaterLogEntity>> = hydrationDao.observeWaterByDate(dateIso)
    fun observeWaterRange(startIso: String, endIso: String): Flow<List<WaterLogEntity>> =
        hydrationDao.observeWaterBetween(startIso, endIso)
    fun observeShakes(dateIso: String): Flow<List<ProteinShakeLogEntity>> = hydrationDao.observeShakesByDate(dateIso)
    fun observeSupplements(): Flow<List<SupplementEntity>> = supplementDao.observeActive()
    fun observeSupplementLogs(dateIso: String): Flow<List<SupplementLogEntity>> =
        supplementDao.observeLogsForDate(dateIso)
    fun observeSupplementLogsRange(startIso: String, endIso: String): Flow<List<SupplementLogEntity>> =
        supplementDao.observeLogsBetween(startIso, endIso)
    fun observeOfflineFoods(): Flow<List<FoodItemEntity>> = foodDao.observeOfflineFoods()
    fun observeFavoriteFoods(): Flow<List<FoodItemEntity>> = foodDao.observeFavorites()
    fun observeCustomFoods(): Flow<List<FoodItemEntity>> = foodDao.observeCustomFoods()
    fun observeSavedMeals(): Flow<List<SavedMealEntity>> = savedMealDao.observeAll()
    fun observeWeights(): Flow<List<WeightLogEntity>> = biometricsDao.observeWeights()
    fun observeWorkouts(dateIso: String): Flow<List<WorkoutBurnEntity>> = biometricsDao.observeWorkoutsByDate(dateIso)
    fun observeWorkoutsRange(startIso: String, endIso: String): Flow<List<WorkoutBurnEntity>> =
        biometricsDao.observeWorkoutsBetween(startIso, endIso)
    fun observeMealPrepBatches(): Flow<List<MealPrepBatchEntity>> = mealPrepDao.observeAll()

    // Search offline + Open Food Facts
    suspend fun searchLocalFoods(query: String): List<FoodItemEntity> = withContext(Dispatchers.IO) {
        if (query.isBlank()) emptyList() else foodDao.searchLocal(query.trim())
    }

    suspend fun searchOpenFoodFacts(query: String): Result<List<FoodItemEntity>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext Result.success(emptyList())
        return@withContext try {
            val response = OpenFoodFactsClient.api.searchProducts(query = clean)
            val parsed = response.products.mapNotNull { it.toFoodEntity() }
                .distinctBy { it.id }
            Result.success(parsed)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private suspend fun ensureImageCached(food: FoodItemEntity): FoodItemEntity {
        val cachedUrl = imageCache.cacheImageIfRemote(food.id, food.imageUrl)
        return if (cachedUrl != food.imageUrl) {
            if (cachedUrl != null) {
                foodDao.updateImageUrl(food.id, cachedUrl)
                diaryDao.updateImageUrlByFoodId(food.id, cachedUrl)
            }
            food.copy(imageUrl = cachedUrl)
        } else {
            food
        }
    }

    suspend fun cacheOnlineFoodAndImage(food: FoodItemEntity): FoodItemEntity = withContext(Dispatchers.IO) {
        val cachedImg = imageCache.cacheImageIfRemote(food.id, food.imageUrl)
        val existing = foodDao.findById(food.id)
        val updated = food.copy(imageUrl = cachedImg ?: food.imageUrl, lastUsedAt = System.currentTimeMillis())
        if (existing == null) {
            foodDao.upsert(updated.copy(isCachedOffline = true))
        } else if (cachedImg != null && existing.imageUrl != cachedImg) {
            foodDao.updateImageUrl(food.id, cachedImg)
            diaryDao.updateImageUrlByFoodId(food.id, cachedImg)
        }
        updated.copy(isCachedOffline = true)
    }

    suspend fun lookupBarcode(rawBarcode: String): Result<FoodItemEntity?> = withContext(Dispatchers.IO) {
        val barcode = rawBarcode.trim()
        if (barcode.isEmpty()) return@withContext Result.success(null)
        // Always check local offline cache first
        foodDao.findByBarcode(barcode)?.let { cached ->
            val withImg = ensureImageCached(cached)
            return@withContext Result.success(withImg)
        }
        return@withContext try {
            val resp = OpenFoodFactsClient.api.getProductByBarcode(barcode)
            val entity = if (resp.status == 1 && resp.product != null) {
                resp.product.toFoodEntity(fallbackBarcode = barcode)?.copy(isCachedOffline = true)
            } else null
            val savedEntity = if (entity != null) {
                val withImg = ensureImageCached(entity)
                foodDao.upsert(withImg)
                withImg
            } else null
            Result.success(savedEntity)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun cacheFoodOffline(food: FoodItemEntity, cached: Boolean = true) = withContext(Dispatchers.IO) {
        val withImg = if (cached) ensureImageCached(food) else food
        val existing = foodDao.findById(food.id)
        if (existing != null) {
            foodDao.setCachedOffline(food.id, cached)
            if (withImg.imageUrl != null && existing.imageUrl != withImg.imageUrl) {
                foodDao.updateImageUrl(food.id, withImg.imageUrl)
            }
        } else {
            foodDao.upsert(withImg.copy(isCachedOffline = cached, lastUsedAt = System.currentTimeMillis()))
        }
    }

    suspend fun toggleFoodFavorite(food: FoodItemEntity) = withContext(Dispatchers.IO) {
        val existing = foodDao.findById(food.id)
        val nextFav = !(existing?.isFavorite ?: food.isFavorite)
        val withImg = if (nextFav) ensureImageCached(food) else food
        if (existing == null) {
            foodDao.upsert(withImg.copy(isFavorite = nextFav, isCachedOffline = true))
        } else {
            foodDao.setFavorite(food.id, nextFav)
            if (nextFav) {
                foodDao.setCachedOffline(food.id, true)
                if (withImg.imageUrl != null && existing.imageUrl != withImg.imageUrl) {
                    foodDao.updateImageUrl(food.id, withImg.imageUrl)
                }
            }
        }
    }

    suspend fun createCustomFood(
        name: String,
        brand: String,
        barcode: String?,
        servingSizeG: Float,
        kcalPer100g: Float,
        proteinPer100g: Float,
        carbsPer100g: Float,
        fatPer100g: Float,
        fiberPer100g: Float,
        sugarPer100g: Float,
        sodiumMgPer100g: Float,
        proteinCategory: ProteinCategory,
        isFavorite: Boolean
    ): FoodItemEntity = withContext(Dispatchers.IO) {
        val assessment = ProteinQualityScorer.assess(
            name = name,
            brand = brand,
            proteinPer100g = proteinPer100g,
            kcalPer100g = kcalPer100g,
            explicitCategory = proteinCategory
        )
        val entity = FoodItemEntity(
            id = "custom_${UUID.randomUUID()}",
            name = name.trim(),
            brand = brand.trim(),
            barcode = barcode?.trim()?.takeIf { it.isNotEmpty() },
            servingSizeG = servingSizeG.coerceAtLeast(1f),
            kcalPer100g = kcalPer100g.coerceAtLeast(0f),
            proteinPer100g = proteinPer100g.coerceAtLeast(0f),
            carbsPer100g = carbsPer100g.coerceAtLeast(0f),
            fatPer100g = fatPer100g.coerceAtLeast(0f),
            fiberPer100g = fiberPer100g.coerceAtLeast(0f),
            sugarPer100g = sugarPer100g.coerceAtLeast(0f),
            sodiumMgPer100g = sodiumMgPer100g.coerceAtLeast(0f),
            source = FoodSource.CUSTOM.name,
            proteinQualityScore = assessment.score,
            pdcaas = assessment.pdcaas,
            diaas = assessment.diaas,
            leucinePer100g = assessment.leucinePer100g,
            proteinCategory = assessment.category.name,
            aminoProfileNote = assessment.note,
            isFavorite = isFavorite,
            isCachedOffline = true,
            lastUsedAt = System.currentTimeMillis()
        )
        foodDao.upsert(entity)
        entity
    }

    suspend fun deleteFood(food: FoodItemEntity) = withContext(Dispatchers.IO) {
        foodDao.delete(food)
    }

    // Diary operations — automatically caches the added food offline for future offline logging!
    suspend fun logFoodToDiary(
        food: FoodItemEntity,
        dateIso: String,
        mealType: MealType,
        grams: Float,
        autoSyncHc: Boolean
    ): DiaryEntryEntity = withContext(Dispatchers.IO) {
        val factor = grams / 100f
        // v1.1: retry the download even if a previous attempt left a remote URL behind,
        // so the photo eventually lands in offline storage instead of staying remote-only.
        val localImg = if (FoodImageCache.isRemoteUrl(food.imageUrl)) {
            imageCache.cacheImageIfRemote(food.id, food.imageUrl)
        } else {
            food.imageUrl
        } ?: food.imageUrl
        val cachedFood = food.copy(
            imageUrl = localImg,
            isCachedOffline = true,
            lastUsedAt = System.currentTimeMillis()
        )
        val existing = foodDao.findById(food.id)
        if (existing == null) {
            foodDao.upsert(cachedFood)
        } else {
            foodDao.upsert(
                existing.copy(
                    // never trade a working local file URI for a remote URL
                    imageUrl = localImg ?: existing.imageUrl,
                    isCachedOffline = true,
                    lastUsedAt = System.currentTimeMillis()
                )
            )
        }
        // v1.1: retro-fix older diary rows that still point at the remote URL
        if (localImg != null && localImg != food.imageUrl) {
            diaryDao.updateImageUrlByFoodId(food.id, localImg)
        }

        val entry = DiaryEntryEntity(
            dateIso = dateIso,
            mealType = mealType.name,
            foodId = food.id,
            foodName = food.name,
            brand = food.brand,
            grams = grams,
            kcal = food.kcalPer100g * factor,
            proteinG = food.proteinPer100g * factor,
            carbsG = food.carbsPer100g * factor,
            fatG = food.fatPer100g * factor,
            fiberG = food.fiberPer100g * factor,
            sugarG = food.sugarPer100g * factor,
            sodiumMg = food.sodiumMgPer100g * factor,
            proteinQualityScore = food.proteinQualityScore,
            proteinCategory = food.proteinCategory,
            leucineG = food.leucinePer100g * factor,
            aminoCsv = AminoAcidMath.scaleCsv(food.aminoCsv, factor),
            animalProteinG = if (food.animalProteinPer100g > 0f) {
                food.animalProteinPer100g * factor
            } else {
                val cat = ProteinCategory.fromName(food.proteinCategory)
                if (cat == ProteinCategory.DAIRY_WHEY || cat == ProteinCategory.COMPLETE_ANIMAL) food.proteinPer100g * factor else 0f
            },
            foodCategory = food.foodCategory.ifBlank { inferFoodCategory(food.name, food.brand) },
            imageUrl = localImg,
            timestamp = System.currentTimeMillis()
        )
        val id = diaryDao.insert(entry)
        val saved = entry.copy(id = id)
        if (autoSyncHc && healthConnect.writeNutritionEntry(saved)) {
            diaryDao.markSynced(id)
            saved.copy(syncedToHealthConnect = true)
        } else {
            saved
        }
    }

    suspend fun updateDiaryEntryGrams(entry: DiaryEntryEntity, newGrams: Float) = withContext(Dispatchers.IO) {
        if (entry.grams <= 0f || newGrams <= 0f) return@withContext
        val ratio = newGrams / entry.grams
        diaryDao.update(
            entry.copy(
                grams = newGrams,
                kcal = entry.kcal * ratio,
                proteinG = entry.proteinG * ratio,
                carbsG = entry.carbsG * ratio,
                fatG = entry.fatG * ratio,
                fiberG = entry.fiberG * ratio,
                sugarG = entry.sugarG * ratio,
                sodiumMg = entry.sodiumMg * ratio,
                leucineG = entry.leucineG * ratio,
                aminoCsv = AminoAcidMath.scaleCsv(entry.aminoCsv, ratio),
                animalProteinG = entry.animalProteinG * ratio
            )
        )
    }

    suspend fun deleteDiaryEntry(id: Long) = withContext(Dispatchers.IO) {
        diaryDao.deleteById(id)
    }

    /** v1.3.0: every diary entry on a day (used when editing a day from the weekly history). */
    suspend fun diaryEntriesFor(dateIso: String): List<DiaryEntryEntity> = withContext(Dispatchers.IO) {
        diaryDao.getEntriesForDate(dateIso)
    }

    // Saved Meals (GymMane favorite & save meal combo feature!)
    suspend fun saveMealCombo(
        name: String,
        mealType: MealType,
        entries: List<DiaryEntryEntity>
    ): Boolean = withContext(Dispatchers.IO) {
        if (entries.isEmpty() || name.isBlank()) return@withContext false
        val payloads = entries.map { e ->
            SavedMealItemPayload(
                foodId = e.foodId,
                foodName = e.foodName,
                brand = e.brand,
                grams = e.grams,
                kcal = e.kcal,
                proteinG = e.proteinG,
                carbsG = e.carbsG,
                fatG = e.fatG,
                fiberG = e.fiberG,
                sugarG = e.sugarG,
                sodiumMg = e.sodiumMg,
                proteinQualityScore = e.proteinQualityScore,
                proteinCategory = e.proteinCategory,
                leucineG = e.leucineG,
                aminoCsv = e.aminoCsv,
                animalProteinG = e.animalProteinG,
                foodCategory = e.foodCategory,
                imageUrl = e.imageUrl
            )
        }
        val totalP = entries.sumOf { it.proteinG.toDouble() }.toFloat()
        val avgQ = if (totalP > 0f) {
            (entries.sumOf { (it.proteinQualityScore * it.proteinG).toDouble() } / totalP).toInt()
        } else {
            entries.map { it.proteinQualityScore }.average().toInt()
        }
        savedMealDao.insert(
            SavedMealEntity(
                name = name.trim(),
                mealType = mealType.name,
                totalKcal = entries.sumOf { it.kcal.toDouble() }.toFloat(),
                totalProteinG = totalP,
                totalCarbsG = entries.sumOf { it.carbsG.toDouble() }.toFloat(),
                totalFatG = entries.sumOf { it.fatG.toDouble() }.toFloat(),
                totalFiberG = entries.sumOf { it.fiberG.toDouble() }.toFloat(),
                avgProteinQuality = avgQ.coerceIn(0, 100),
                itemsJson = mealItemListAdapter.toJson(payloads),
                isFavorite = true
            )
        )
        true
    }

    suspend fun logSavedMeal(
        meal: SavedMealEntity,
        dateIso: String,
        targetMeal: MealType,
        autoSyncHc: Boolean
    ) = withContext(Dispatchers.IO) {
        val items = runCatching { mealItemListAdapter.fromJson(meal.itemsJson) }.getOrNull().orEmpty()
        val now = System.currentTimeMillis()
        items.forEachIndexed { idx, item ->
            val entry = DiaryEntryEntity(
                dateIso = dateIso,
                mealType = targetMeal.name,
                foodId = item.foodId,
                foodName = item.foodName,
                brand = item.brand,
                grams = item.grams,
                kcal = item.kcal,
                proteinG = item.proteinG,
                carbsG = item.carbsG,
                fatG = item.fatG,
                fiberG = item.fiberG,
                sugarG = item.sugarG,
                sodiumMg = item.sodiumMg,
                proteinQualityScore = item.proteinQualityScore,
                proteinCategory = item.proteinCategory,
                leucineG = item.leucineG,
                aminoCsv = item.aminoCsv,
                animalProteinG = item.animalProteinG,
                foodCategory = item.foodCategory,
                imageUrl = item.imageUrl,
                timestamp = now + idx
            )
            val id = diaryDao.insert(entry)
            if (autoSyncHc && healthConnect.writeNutritionEntry(entry.copy(id = id))) {
                diaryDao.markSynced(id)
            }
        }
        savedMealDao.incrementUseCount(meal.id)
    }

    suspend fun toggleMealFavorite(meal: SavedMealEntity) = withContext(Dispatchers.IO) {
        savedMealDao.setFavorite(meal.id, !meal.isFavorite)
    }

    suspend fun deleteSavedMeal(id: Long) = withContext(Dispatchers.IO) {
        savedMealDao.deleteById(id)
    }

    fun decodeMealItems(meal: SavedMealEntity): List<SavedMealItemPayload> =
        runCatching { mealItemListAdapter.fromJson(meal.itemsJson) }.getOrNull().orEmpty()

    // Hydration & Protein Shake logs
    suspend fun addWater(dateIso: String, amountMl: Int, label: String = "Water", autoSyncHc: Boolean) =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val synced = if (autoSyncHc && amountMl > 0) healthConnect.writeHydration(amountMl, now) else false
            hydrationDao.insertWater(
                WaterLogEntity(
                    dateIso = dateIso,
                    amountMl = amountMl,
                    label = label,
                    timestamp = now,
                    syncedToHealthConnect = synced
                )
            )
        }

    /** v1.3.0: removes the most recent drink of the day and returns it (for "Removed X ml"). */
    suspend fun removeLatestWater(dateIso: String): WaterLogEntity? = withContext(Dispatchers.IO) {
        val latest = hydrationDao.getLatestWater(dateIso) ?: return@withContext null
        hydrationDao.deleteWater(latest.id)
        healthConnect.deleteOwnHydrationNear(latest.timestamp)
        latest
    }

    /** v1.3.0: removes one specific drink (mis-tap cleanup from the water log list). */
    suspend fun deleteWater(id: Long) = withContext(Dispatchers.IO) {
        val entry = hydrationDao.getWaterById(id) ?: return@withContext
        hydrationDao.deleteWater(id)
        healthConnect.deleteOwnHydrationNear(entry.timestamp)
    }

    /** v1.3.0: every drink logged on a day, newest first (for the water log editor). */
    suspend fun waterEntriesFor(dateIso: String): List<WaterLogEntity> = withContext(Dispatchers.IO) {
        hydrationDao.getWaterForDate(dateIso)
    }

    suspend fun addProteinShake(
        dateIso: String,
        scoops: Float,
        proteinG: Float,
        kcal: Float,
        label: String,
        autoSyncHc: Boolean
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        hydrationDao.insertShake(
            ProteinShakeLogEntity(
                dateIso = dateIso,
                scoops = scoops,
                proteinG = proteinG,
                kcal = kcal,
                label = label,
                timestamp = now
            )
        )
        // Also mirror into Diary as a high-quality Whey/Dairy snack entry so totals & Protein Profile stay unified!
        val entry = DiaryEntryEntity(
            dateIso = dateIso,
            mealType = MealType.SNACK.name,
            foodId = "shake_quick",
            foodName = "$label (${if (scoops % 1f == 0f) scoops.toInt() else scoops} scoop)",
            brand = "Protein Shake",
            grams = scoops * 30f,
            kcal = kcal,
            proteinG = proteinG,
            carbsG = (kcal - proteinG * 4f).coerceAtLeast(0f) * 0.5f / 4f,
            fatG = (kcal - proteinG * 4f).coerceAtLeast(0f) * 0.5f / 9f,
            proteinQualityScore = 98,
            proteinCategory = ProteinCategory.DAIRY_WHEY.name,
            leucineG = proteinG * ProteinCategory.DAIRY_WHEY.leucineFraction,
            imageUrl = "res://peek_shake",
            timestamp = now
        )
        val id = diaryDao.insert(entry)
        if (autoSyncHc && healthConnect.writeNutritionEntry(entry.copy(id = id))) {
            diaryDao.markSynced(id)
        }
    }

    suspend fun removeLatestShake(dateIso: String) = withContext(Dispatchers.IO) {
        hydrationDao.getLatestShake(dateIso)?.let { latest ->
            hydrationDao.deleteShake(latest.id)
            diaryDao.deleteByFoodIdAndTimestamp(dateIso, "shake_quick", latest.timestamp)
        }
    }

    // Supplements
    suspend fun toggleSupplementTaken(supplement: SupplementEntity, dateIso: String) =
        withContext(Dispatchers.IO) {
            val existing = supplementDao.getLog(supplement.id, dateIso)
            if (existing != null) {
                supplementDao.deleteLog(supplement.id, dateIso)
                supplementDao.adjustStock(supplement.id, +1)
                // v1.1: undo the water that was auto-logged with this take
                if (supplement.waterWithTakeMl > 0) {
                    hydrationDao.deleteWaterByLabel(dateIso, "supp_${supplement.id}")
                }
            } else {
                supplementDao.insertLog(
                    SupplementLogEntity(
                        supplementId = supplement.id,
                        dateIso = dateIso,
                        taken = true
                    )
                )
                supplementDao.adjustStock(supplement.id, -1)
                // v1.1: "add with water" — log the paired water amount automatically
                if (supplement.waterWithTakeMl > 0) {
                    hydrationDao.insertWater(
                        WaterLogEntity(
                            dateIso = dateIso,
                            amountMl = supplement.waterWithTakeMl,
                            label = "supp_${supplement.id}",
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
            }
        }

    suspend fun addSupplement(
        name: String,
        dose: String,
        timing: String,
        stock: Int,
        trackStock: Boolean,
        colorHex: Long,
        scheduleType: String = "DAILY",
        scheduleDays: String = "",
        intervalDays: Int = 1,
        iconType: String = "MEDICINE",
        waterWithTakeMl: Int = 0,
        nutrientContentCsv: String = ""
    ) = withContext(Dispatchers.IO) {
        supplementDao.upsertSupplement(
            SupplementEntity(
                name = name.trim(),
                dose = dose.trim(),
                timing = timing,
                stockCount = stock.coerceAtLeast(0),
                trackStock = trackStock,
                colorHex = colorHex,
                scheduleType = scheduleType,
                scheduleDays = scheduleDays,
                intervalDays = intervalDays.coerceAtLeast(1),
                iconType = iconType,
                waterWithTakeMl = waterWithTakeMl.coerceIn(0, 2000),
                nutrientContentCsv = nutrientContentCsv.trim()
            )
        )
    }

    suspend fun updateSupplement(supplement: SupplementEntity) = withContext(Dispatchers.IO) {
        supplementDao.upsertSupplement(supplement)
    }

    suspend fun restockSupplement(id: Long, amount: Int) = withContext(Dispatchers.IO) {
        supplementDao.adjustStock(id, amount)
    }

    suspend fun deleteSupplement(id: Long) = withContext(Dispatchers.IO) {
        // v1.1: purge history so logs don't orphan
        supplementDao.deleteLogsForSupplement(id)
        supplementDao.deleteSupplement(id)
    }

    // Meal Prep Batches (GymMane Meal Prep card)
    suspend fun addMealPrepBatch(
        name: String,
        totalServings: Int,
        kcalPerServing: Float,
        proteinPerServing: Float,
        carbsPerServing: Float,
        fatPerServing: Float
    ) = withContext(Dispatchers.IO) {
        val servings = totalServings.coerceIn(1, 50)
        mealPrepDao.insert(
            MealPrepBatchEntity(
                name = name.trim(),
                totalServings = servings,
                remainingServings = servings,
                kcalPerServing = kcalPerServing.coerceAtLeast(0f),
                proteinPerServing = proteinPerServing.coerceAtLeast(0f),
                carbsPerServing = carbsPerServing.coerceAtLeast(0f),
                fatPerServing = fatPerServing.coerceAtLeast(0f)
            )
        )
    }

    suspend fun logMealPrepServing(
        batch: MealPrepBatchEntity,
        dateIso: String,
        mealType: MealType,
        autoSyncHc: Boolean
    ) = withContext(Dispatchers.IO) {
        if (batch.remainingServings <= 0) return@withContext
        val assessment = ProteinQualityScorer.assess(
            name = batch.name,
            proteinPer100g = batch.proteinPerServing,
            kcalPer100g = batch.kcalPerServing
        )
        val entry = DiaryEntryEntity(
            dateIso = dateIso,
            mealType = mealType.name,
            foodId = "prep_${batch.id}",
            foodName = "${batch.name} (1 serving)",
            brand = "Meal Prep",
            grams = 100f,
            kcal = batch.kcalPerServing,
            proteinG = batch.proteinPerServing,
            carbsG = batch.carbsPerServing,
            fatG = batch.fatPerServing,
            proteinQualityScore = assessment.score,
            proteinCategory = assessment.category.name,
            leucineG = assessment.leucinePer100g,
            imageUrl = "res://food_chicken_breast",
            timestamp = System.currentTimeMillis()
        )
        val id = diaryDao.insert(entry)
        mealPrepDao.decrementServing(batch.id)
        if (autoSyncHc && healthConnect.writeNutritionEntry(entry.copy(id = id))) {
            diaryDao.markSynced(id)
        }
    }

    suspend fun deleteMealPrepBatch(id: Long) = withContext(Dispatchers.IO) {
        mealPrepDao.deleteById(id)
    }

    /** v1.3.0: first day that holds any log (diary, drink, shake, weigh-in or supplement). */
    suspend fun earliestLogDate(): LocalDate? = withContext(Dispatchers.IO) {
        listOfNotNull(
            diaryDao.getEarliestDate(),
            hydrationDao.getEarliestWaterDate(),
            hydrationDao.getEarliestShakeDate(),
            biometricsDao.getEarliestWeightDate(),
            supplementDao.getEarliestLogDate()
        ).mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.minOrNull()
    }

    // Weight & Health Connect Sync — v1.3.0: one weigh-in per calendar day.
    // Logging a day that already has an entry edits that entry instead of adding a
    // second row (the unique dateIso index in Room enforces the same rule).
    suspend fun logWeight(dateIso: String, weightKg: Float, autoSyncHc: Boolean): WeightLogEntity =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val stored = db.withTransaction {
                val existing = biometricsDao.getWeightForDate(dateIso)
                if (existing != null) {
                    val updated = existing.copy(weightKg = weightKg, source = "LOCAL", timestamp = now)
                    biometricsDao.updateWeight(updated)
                    updated
                } else {
                    val row = WeightLogEntity(
                        dateIso = dateIso,
                        weightKg = weightKg,
                        source = "LOCAL",
                        timestamp = now
                    )
                    row.copy(id = biometricsDao.insertWeight(row))
                }
            }
            if (autoSyncHc) {
                // keep Health Connect consistent with the single daily entry
                healthConnect.deleteOwnWeightForDay(LocalDate.parse(dateIso))
                healthConnect.writeWeight(weightKg, now)
            }
            syncProfileWeightToLatestLog()
            stored
        }

    /** v1.3.0: edits the value of an existing weigh-in (keeps its date). */
    suspend fun updateWeight(id: Long, weightKg: Float, autoSyncHc: Boolean) = withContext(Dispatchers.IO) {
        val existing = biometricsDao.getWeightById(id) ?: return@withContext
        val now = System.currentTimeMillis()
        biometricsDao.updateWeight(existing.copy(weightKg = weightKg, timestamp = now))
        if (autoSyncHc) {
            runCatching { LocalDate.parse(existing.dateIso) }.getOrNull()?.let { day ->
                healthConnect.deleteOwnWeightForDay(day)
                healthConnect.writeWeight(weightKg, now)
            }
        }
        syncProfileWeightToLatestLog()
    }

    /** v1.3.0: deletes a weigh-in and the matching record this app wrote to Health Connect. */
    suspend fun deleteWeight(id: Long) = withContext(Dispatchers.IO) {
        val existing = biometricsDao.getWeightById(id) ?: return@withContext
        biometricsDao.deleteWeightById(id)
        runCatching { LocalDate.parse(existing.dateIso) }.getOrNull()?.let { healthConnect.deleteOwnWeightForDay(it) }
        syncProfileWeightToLatestLog()
    }

    /**
     * v1.3.0: the body-profile weight in Settings always mirrors the most recent weigh-in,
     * whether it was logged by hand, edited, deleted or synced from Health Connect.
     * Daily targets are recomputed only while "Auto-update daily from weight logs" is on.
     */
    suspend fun syncProfileWeightToLatestLog() {
        val latest = biometricsDao.getLatestWeight() ?: return
        val g = prefs.goalsFlow.first()
        if (kotlin.math.abs(latest.weightKg - g.weightKg) < 0.05f) return
        val updated = if (g.autoAdjustDailyFromWeight) {
            g.recalculatedForWeight(latest.weightKg)
        } else {
            g.copy(weightKg = latest.weightKg)
        }
        prefs.updateGoals(updated)
    }

    /**
     * v1.3.0: folds Health Connect readings into the log with one row per day. A manually
     * entered weigh-in wins over a synced reading for the same day; otherwise the latest
     * reading of the day replaces the synced row.
     */
    private suspend fun mergeHealthConnectWeights(weights: List<WeightLogEntity>) {
        if (weights.isEmpty()) return
        val latestPerDay = weights
            .filter { runCatching { LocalDate.parse(it.dateIso) }.isSuccess }
            .groupBy { it.dateIso }
            .mapValues { (_, list) -> list.maxByOrNull { it.timestamp } ?: return }
        db.withTransaction {
            latestPerDay.values.forEach { w ->
                val existing = biometricsDao.getWeightForDate(w.dateIso)
                when {
                    existing == null -> biometricsDao.insertWeight(w)
                    existing.source == "HEALTH_CONNECT" ->
                        biometricsDao.updateWeight(existing.copy(weightKg = w.weightKg, timestamp = w.timestamp))
                    // else: keep the manual entry for that day
                }
            }
        }
        syncProfileWeightToLatestLog()
    }

    /** v1.3.0: removes everything logged on a day (used by the weekly history editor). */
    suspend fun deleteDayLogs(dateIso: String) = withContext(Dispatchers.IO) {
        db.withTransaction {
            diaryDao.deleteByDate(dateIso)
            hydrationDao.deleteWaterByDate(dateIso)
            hydrationDao.deleteShakesByDate(dateIso)
        }
    }

    suspend fun syncHealthConnect(date: LocalDate): Result<String> = withContext(Dispatchers.IO) {
        val res = healthConnect.pullForDateAndRecentWeights(date)
        res.fold(
            onSuccess = { pull ->
                biometricsDao.clearWorkoutsForDate(date.toString())
                if (pull.workouts.isNotEmpty()) {
                    biometricsDao.upsertWorkouts(pull.workouts)
                }
                mergeHealthConnectWeights(pull.weights)
                val now = System.currentTimeMillis()
                prefs.setLastHcSync(now)
                Result.success(
                    "Synced ${pull.workouts.size} activity item(s) • ${pull.activeCaloriesForDate.toInt()} kcal burned • ${pull.weights.size} weight reading(s)"
                )
            },
            onFailure = { err -> Result.failure(err) }
        )
    }

    /**
     * v1.1: bulk historical backfill — one read per record type across the whole range
     * (much faster than per-day syncs) and replaces stored workout data per date.
     */
    suspend fun backfillHealthConnect(start: LocalDate, endInclusive: LocalDate): Result<String> =
        withContext(Dispatchers.IO) {
            val res = healthConnect.pullRange(start, endInclusive)
            res.fold(
                onSuccess = { pull ->
                    val dates = pull.workouts.map { it.dateIso }.distinct()
                    dates.forEach { iso -> biometricsDao.clearWorkoutsForDate(iso) }
                    if (pull.workouts.isNotEmpty()) {
                        biometricsDao.upsertWorkouts(pull.workouts)
                    }
                    mergeHealthConnectWeights(pull.weights)
                    prefs.setLastHcSync(System.currentTimeMillis())
                    val days = java.time.temporal.ChronoUnit.DAYS.between(start, endInclusive) + 1
                    Result.success(
                        "Backfilled $days day(s): ${pull.workouts.size} activity item(s) • ${pull.activeCaloriesForDate.toInt()} kcal burned • ${pull.weights.size} weight reading(s)"
                    )
                },
                onFailure = { err -> Result.failure(err) }
            )
        }

    private fun inferFoodCategory(name: String, brand: String): String = inferFoodCategoryShared(name, brand)
}

/** v1.3.0: shared with the CSV importer so imported foods land in the same categories. */
internal fun inferFoodCategoryShared(name: String, brand: String): String {
    val t = "$name $brand".lowercase()
    return when {
        listOf("salmon", "tuna", "cod", "fish", "shrimp", "sardine", "mackerel", "seafood").any { t.contains(it) } -> "fish"
        listOf("egg").any { t.contains(it) } -> "egg"
        listOf("chicken", "turkey", "beef", "steak", "pork", "lamb", "meat", "poultry").any { t.contains(it) } -> "meat"
        listOf("milk", "yogurt", "yoghurt", "skyr", "cheese", "dairy", "whey", "casein", "quark").any { t.contains(it) } -> "dairy"
        listOf("banana", "apple", "berry", "berries", "orange", "peach", "mango", "kiwi", "grape", "fruit").any { t.contains(it) } -> "fruit"
        listOf("broccoli", "spinach", "kale", "carrot", "pepper", "tomato", "lettuce", "potato", "avocado", "veg", "produce").any { t.contains(it) } -> "veg"
        listOf("tofu", "lentil", "bean", "edamame", "tempeh", "chickpea", "legume").any { t.contains(it) } -> "legume"
        listOf("oat", "rice", "quinoa", "pasta", "bread", "grain").any { t.contains(it) } -> "grain"
        listOf("almond", "peanut", "walnut", "cashew", "seed", "nut").any { t.contains(it) } -> "nut"
        listOf("oil", "butter").any { t.contains(it) } -> "oil"
        else -> ""
    }
}
