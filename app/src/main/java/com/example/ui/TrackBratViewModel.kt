package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.TrackBratRepository
import com.example.data.health.HealthConnectManager
import com.example.data.health.HealthConnectStatus
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.FoodImageCache
import com.example.data.local.FoodItemEntity
import com.example.data.local.MealPrepBatchEntity
import com.example.data.local.TrackBratDatabase
import com.example.data.local.ProteinShakeLogEntity
import com.example.data.local.SavedMealEntity
import com.example.data.local.SupplementEntity
import com.example.data.local.WaterLogEntity
import com.example.data.local.WeightLogEntity
import com.example.data.local.WorkoutBurnEntity
import com.example.data.model.ActivityLevel
import com.example.data.model.AminoAcidMath
import com.example.data.model.BiologicalSex
import com.example.data.model.DailyVitaminBreakdown
import com.example.data.model.DailyVitaminsSummary
import com.example.data.model.EssentialAminoAcid
import com.example.data.model.MealType
import com.example.data.model.MicronutrientEngine
import com.example.data.model.ProteinCategory
import com.example.data.model.VitaminNutrient
import com.example.data.prefs.UserGoals
import com.example.data.prefs.UserPreferencesStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ProteinProfileSummary(
    val totalProteinG: Float = 0f,
    val effectiveQualityProteinG: Float = 0f,
    val avgQualityScore: Int = 0,
    val avgPdcaas: Float = 0f,
    val avgDiaas: Float = 0f,
    val totalLeucineG: Float = 0f,
    val byCategory: Map<ProteinCategory, Float> = emptyMap(),
    val aminoScores: List<Float> = emptyList(),
    val limitingAmino: EssentialAminoAcid? = null,
    val animalProteinG: Float = 0f,
    val plantProteinG: Float = 0f,
    val aminoCoveragePct: Int = 0
)

data class DaySummary(
    val dateIso: String,
    val kcal: Float = 0f,
    val proteinG: Float = 0f,
    val effectiveProteinG: Float = 0f,
    val carbsG: Float = 0f,
    val fatG: Float = 0f,
    val fiberG: Float = 0f,
    val waterMl: Int = 0,
    val burnedKcal: Float = 0f,
    val supplementsTaken: Int = 0,
    val avgQualityScore: Int = 0
)

data class DailyNutritionUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val goals: UserGoals = UserGoals(),
    val diaryEntries: List<DiaryEntryEntity> = emptyList(),
    val waterLogs: List<WaterLogEntity> = emptyList(),
    val shakeLogs: List<ProteinShakeLogEntity> = emptyList(),
    val supplements: List<SupplementEntity> = emptyList(),
    val takenSupplementIds: Set<Long> = emptySet(),
    val workouts: List<WorkoutBurnEntity> = emptyList(),
    val latestWeight: WeightLogEntity? = null,
    val totalKcal: Float = 0f,
    val totalProteinG: Float = 0f,
    val totalCarbsG: Float = 0f,
    val totalFatG: Float = 0f,
    val totalFiberG: Float = 0f,
    val totalSugarG: Float = 0f,
    val totalSodiumMg: Float = 0f,
    val totalWaterMl: Int = 0,
    val totalShakeProteinG: Float = 0f,
    val totalShakeScoops: Float = 0f,
    val burnedKcal: Float = 0f,
    val proteinProfile: ProteinProfileSummary = ProteinProfileSummary(),
    val vitaminsSummary: DailyVitaminsSummary = DailyVitaminsSummary()
) {
    val effectiveKcalGoal: Int
        get() = if (goals.includeWorkoutBurnInBudget) {
            goals.dailyKcalGoal + burnedKcal.toInt()
        } else {
            goals.dailyKcalGoal
        }

    val remainingKcal: Int
        get() = effectiveKcalGoal - totalKcal.toInt()
}

data class FoodSearchUiState(
    val query: String = "",
    val isSearchingRemote: Boolean = false,
    val localResults: List<FoodItemEntity> = emptyList(),
    val remoteResults: List<FoodItemEntity> = emptyList(),
    val remoteError: String? = null,
    val activeFilter: SearchFilter = SearchFilter.ALL,
    val barcodeLookupLoading: Boolean = false,
    val barcodeLookupError: String? = null
)

enum class SearchFilter(val label: String) {
    ALL("All"),
    OFFLINE("Offline"),
    FAVORITES("Favorites"),
    HIGH_PROTEIN("High Protein")
}

@OptIn(ExperimentalCoroutinesApi::class)
class TrackBratViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TrackBratDatabase.getInstance(application)
    private val prefs = UserPreferencesStore(application)
    val healthConnect = HealthConnectManager(application)
    val imageCache = FoodImageCache(application)
    val repository = TrackBratRepository(db, prefs, healthConnect, imageCache)

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _trendRangeDays = MutableStateFlow(7)
    val trendRangeDays: StateFlow<Int> = _trendRangeDays.asStateFlow()

    private val _hcStatus = MutableStateFlow(HealthConnectStatus())
    val hcStatus: StateFlow<HealthConnectStatus> = _hcStatus.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _searchState = MutableStateFlow(FoodSearchUiState())
    val searchState: StateFlow<FoodSearchUiState> = _searchState.asStateFlow()

    private val _selectedFoodForDetail = MutableStateFlow<FoodItemEntity?>(null)
    val selectedFoodForDetail: StateFlow<FoodItemEntity?> = _selectedFoodForDetail.asStateFlow()

    private val _targetMealForAdd = MutableStateFlow(MealType.LUNCH)
    val targetMealForAdd: StateFlow<MealType> = _targetMealForAdd.asStateFlow()

    private var remoteSearchJob: Job? = null

    val goals: StateFlow<UserGoals> = repository.goalsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), UserGoals()
    )

    val offlineFoods: StateFlow<List<FoodItemEntity>> = repository.observeOfflineFoods().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val favoriteFoods: StateFlow<List<FoodItemEntity>> = repository.observeFavoriteFoods().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val customFoods: StateFlow<List<FoodItemEntity>> = repository.observeCustomFoods().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val savedMeals: StateFlow<List<SavedMealEntity>> = repository.observeSavedMeals().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val weightLogs: StateFlow<List<WeightLogEntity>> = repository.observeWeights().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val mealPrepBatches: StateFlow<List<MealPrepBatchEntity>> = repository.observeMealPrepBatches().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val dailyState: StateFlow<DailyNutritionUiState> = combine(
        _selectedDate,
        goals,
        _selectedDate.flatMapLatest { repository.observeDiary(it.toString()) },
        _selectedDate.flatMapLatest { repository.observeWater(it.toString()) },
        _selectedDate.flatMapLatest { repository.observeShakes(it.toString()) }
    ) { date, userGoals, diary, water, shakes ->
        Quint(date, userGoals, diary, water, shakes)
    }.combine(
        combine(
            repository.observeSupplements(),
            _selectedDate.flatMapLatest { repository.observeSupplementLogs(it.toString()) },
            _selectedDate.flatMapLatest { repository.observeWorkouts(it.toString()) },
            weightLogs
        ) { supps, suppLogs, workouts, weights ->
            Quad(supps, suppLogs, workouts, weights)
        }
    ) { core, extra ->
        val (date, userGoals, diary, water, shakes) = core
        val (supps, suppLogs, workouts, weights) = extra

        val totalKcal = diary.sumOf { it.kcal.toDouble() }.toFloat()
        val totalProtein = diary.sumOf { it.proteinG.toDouble() }.toFloat()
        val totalCarbs = diary.sumOf { it.carbsG.toDouble() }.toFloat()
        val totalFat = diary.sumOf { it.fatG.toDouble() }.toFloat()
        val totalFiber = diary.sumOf { it.fiberG.toDouble() }.toFloat()
        val totalSugar = diary.sumOf { it.sugarG.toDouble() }.toFloat()
        val totalSodium = diary.sumOf { it.sodiumMg.toDouble() }.toFloat()
        val totalWaterMl = water.sumOf { it.amountMl }
        val totalShakeP = shakes.sumOf { it.proteinG.toDouble() }.toFloat()
        val totalShakeScoops = shakes.sumOf { it.scoops.toDouble() }.toFloat()
        val burned = workouts.sumOf { it.caloriesBurned.toDouble() }.toFloat()

        val takenIds = suppLogs.filter { it.taken }.map { it.supplementId }.toSet()
        // v1.1: only show supplements whose schedule includes the selected day
        val scheduledSupps = supps.filter { it.isScheduledFor(date) }
        val profile = computeProteinProfile(diary)
        val vitamins = computeVitaminsSummary(userGoals, diary, scheduledSupps, takenIds)

        DailyNutritionUiState(
            selectedDate = date,
            goals = userGoals,
            diaryEntries = diary,
            waterLogs = water,
            shakeLogs = shakes,
            supplements = scheduledSupps,
            takenSupplementIds = takenIds,
            workouts = workouts,
            latestWeight = weights.firstOrNull(),
            totalKcal = totalKcal,
            totalProteinG = totalProtein,
            totalCarbsG = totalCarbs,
            totalFatG = totalFat,
            totalFiberG = totalFiber,
            totalSugarG = totalSugar,
            totalSodiumMg = totalSodium,
            totalWaterMl = totalWaterMl,
            totalShakeProteinG = totalShakeP,
            totalShakeScoops = totalShakeScoops,
            burnedKcal = burned,
            proteinProfile = profile,
            vitaminsSummary = vitamins
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyNutritionUiState())

    val trendSummaries: StateFlow<List<DaySummary>> = _trendRangeDays.flatMapLatest { days ->
        val end = LocalDate.now()
        val start = end.minusDays((days - 1).toLong())
        val startIso = start.toString()
        val endIso = end.toString()
        combine(
            repository.observeDiaryRange(startIso, endIso),
            repository.observeWaterRange(startIso, endIso),
            repository.observeWorkoutsRange(startIso, endIso),
            repository.observeSupplementLogsRange(startIso, endIso)
        ) { diary, water, workouts, suppLogs ->
            val diaryByDate = diary.groupBy { it.dateIso }
            val waterByDate = water.groupBy { it.dateIso }
            val workoutsByDate = workouts.groupBy { it.dateIso }
            val suppsByDate = suppLogs.groupBy { it.dateIso }
            (0 until days).map { offset ->
                val d = start.plusDays(offset.toLong())
                val iso = d.toString()
                val dayDiary = diaryByDate[iso].orEmpty()
                val profile = computeProteinProfile(dayDiary)
                DaySummary(
                    dateIso = iso,
                    kcal = dayDiary.sumOf { it.kcal.toDouble() }.toFloat(),
                    proteinG = profile.totalProteinG,
                    effectiveProteinG = profile.effectiveQualityProteinG,
                    carbsG = dayDiary.sumOf { it.carbsG.toDouble() }.toFloat(),
                    fatG = dayDiary.sumOf { it.fatG.toDouble() }.toFloat(),
                    fiberG = dayDiary.sumOf { it.fiberG.toDouble() }.toFloat(),
                    waterMl = waterByDate[iso].orEmpty().sumOf { it.amountMl },
                    burnedKcal = workoutsByDate[iso].orEmpty().sumOf { it.caloriesBurned.toDouble() }.toFloat(),
                    supplementsTaken = suppsByDate[iso].orEmpty().count { it.taken },
                    avgQualityScore = profile.avgQualityScore
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureSeeded(application)
            refreshHealthConnectStatus()
            if (_hcStatus.value.isConnected && goals.value.autoSyncHealthConnect) {
                syncHealthConnect(silent = true)
            }
        }
    }

    private fun computeProteinProfile(entries: List<DiaryEntryEntity>): ProteinProfileSummary {
        if (entries.isEmpty()) return ProteinProfileSummary()
        val totalP = entries.sumOf { it.proteinG.toDouble() }.toFloat()
        if (totalP <= 0.01f) return ProteinProfileSummary()
        val byCat = entries.groupBy { ProteinCategory.fromName(it.proteinCategory) }
            .mapValues { (_, list) -> list.sumOf { it.proteinG.toDouble() }.toFloat() }
        val avgQ = (entries.sumOf { (it.proteinQualityScore * it.proteinG).toDouble() } / totalP)
            .toInt().coerceIn(0, 100)
        val avgPdcaas = (entries.sumOf {
            (ProteinCategory.fromName(it.proteinCategory).defaultPdcaas * it.proteinG).toDouble()
        } / totalP).toFloat()
        val avgDiaas = (entries.sumOf {
            (ProteinCategory.fromName(it.proteinCategory).defaultDiaas * it.proteinG).toDouble()
        } / totalP).toFloat()
        val effectiveP = entries.sumOf {
            val cat = ProteinCategory.fromName(it.proteinCategory)
            (it.proteinG * cat.defaultDiaas.coerceAtMost(1.05f)).toDouble()
        }.toFloat()
        val totalLeucine = entries.sumOf { it.leucineG.toDouble() }.toFloat()

        // Aggregate real 9-essential-amino-acid scores matching GymMane's radar chart
        val aminoTotals = FloatArray(EssentialAminoAcid.entries.size)
        var aminoProteinG = 0f
        var animalP = 0f
        entries.forEach { entry ->
            val cat = ProteinCategory.fromName(entry.proteinCategory)
            animalP += if (entry.animalProteinG > 0f) {
                entry.animalProteinG
            } else if (cat == ProteinCategory.DAIRY_WHEY || cat == ProteinCategory.COMPLETE_ANIMAL) {
                entry.proteinG
            } else 0f

            val parsed = AminoAcidMath.parseCsv(entry.aminoCsv)
            if (parsed != null) {
                for (i in aminoTotals.indices) aminoTotals[i] += parsed[i]
                aminoProteinG += entry.proteinG
            } else if (entry.proteinG > 0.2f) {
                // Estimate profile for foods without explicit amino CSV (e.g., Open Food Facts)
                val qualityScale = cat.defaultDiaas.coerceIn(0.15f, 1.15f)
                EssentialAminoAcid.entries.forEachIndexed { idx, aa ->
                    val frac = when (aa) {
                        EssentialAminoAcid.LEU -> cat.leucineFraction
                        EssentialAminoAcid.LYS -> if (cat == ProteinCategory.PLANT_COMPLEMENT) 0.032f else (aa.needMgPerGProtein / 1000f) * qualityScale * 1.1f
                        EssentialAminoAcid.TRP -> if (cat == ProteinCategory.COLLAGEN) 0.000f else (aa.needMgPerGProtein / 1000f) * qualityScale * 1.12f
                        else -> (aa.needMgPerGProtein / 1000f) * qualityScale * 1.15f
                    }
                    aminoTotals[idx] += entry.proteinG * frac
                }
                aminoProteinG += entry.proteinG
            }
        }
        val scores = AminoAcidMath.computeScores(aminoTotals, aminoProteinG)
        val limitingIdx = if (scores.isNotEmpty()) {
            scores.indices.minByOrNull { scores[it] }
        } else null
        val limiting = if (limitingIdx != null && scores[limitingIdx] < 1f) {
            EssentialAminoAcid.entries[limitingIdx]
        } else null
        val minScore = scores.minOrNull()?.coerceIn(0f, 1f) ?: (avgQ / 100f)
        val radarScore = if (scores.isNotEmpty()) (minScore * 100f).toInt().coerceIn(0, 100) else avgQ
        val coverage = ((aminoProteinG / totalP) * 100f).toInt().coerceIn(0, 100)

        return ProteinProfileSummary(
            totalProteinG = totalP,
            effectiveQualityProteinG = effectiveP,
            avgQualityScore = radarScore,
            avgPdcaas = avgPdcaas,
            avgDiaas = avgDiaas,
            totalLeucineG = totalLeucine,
            byCategory = byCat,
            aminoScores = scores,
            limitingAmino = limiting,
            animalProteinG = animalP.coerceIn(0f, totalP),
            plantProteinG = (totalP - animalP).coerceAtLeast(0f),
            aminoCoveragePct = coverage
        )
    }

    private fun computeVitaminsSummary(
        goals: UserGoals,
        diary: List<DiaryEntryEntity>,
        supplements: List<SupplementEntity>,
        takenIds: Set<Long>
    ): DailyVitaminsSummary {
        val sex = BiologicalSex.fromName(goals.sex)
        val activity = ActivityLevel.fromName(goals.activityLevel)
        val targets = MicronutrientEngine.personalizedTargets(sex, goals.age, goals.weightKg, activity)

        val foodTotals = mutableMapOf<VitaminNutrient, Float>()
        // v1.2.1: plant / animal source split of the food contribution
        val plantTotals = mutableMapOf<VitaminNutrient, Float>()
        val animalTotals = mutableMapOf<VitaminNutrient, Float>()
        diary.forEach { e ->
            val est = MicronutrientEngine.estimateFromDiaryEntry(
                name = e.foodName,
                foodCategory = e.foodCategory,
                grams = e.grams,
                kcal = e.kcal,
                proteinG = e.proteinG,
                fatG = e.fatG,
                fiberG = e.fiberG
            )
            val isPlant = MicronutrientEngine.isPlantSource(e.foodCategory, e.foodName)
            est.forEach { (k, v) ->
                foodTotals[k] = (foodTotals[k] ?: 0f) + v
                if (isPlant) plantTotals[k] = (plantTotals[k] ?: 0f) + v
                else animalTotals[k] = (animalTotals[k] ?: 0f) + v
            }
        }

        val suppTotals = mutableMapOf<VitaminNutrient, Float>()
        var userContentUsed = false
        supplements.filter { it.id in takenIds }.forEach { s ->
            // v1.1: user-entered nutrient content takes precedence; the old name/dose
            // heuristic only applies to supplements created before content existed.
            val est = if (s.nutrientContentCsv.isNotBlank()) {
                userContentUsed = true
                MicronutrientEngine.parseNutrientContentCsv(s.nutrientContentCsv)
            } else {
                MicronutrientEngine.legacyEstimateFromSupplement(s.name, s.dose)
            }
            est.forEach { (k, v) -> suppTotals[k] = (suppTotals[k] ?: 0f) + v }
        }

        val items = VitaminNutrient.entries.map { n ->
            DailyVitaminBreakdown(
                nutrient = n,
                fromFood = foodTotals[n] ?: 0f,
                fromSupplements = suppTotals[n] ?: 0f,
                target = targets[n] ?: 100f
            )
        }
        val sexLbl = if (sex == BiologicalSex.MALE) "Male" else "Female"
        val suppNote = when {
            userContentUsed -> "your supplement label content"
            suppTotals.isNotEmpty() -> "estimated supplement doses — enter label content in the supplement editor for accuracy"
            else -> "no supplement data"
        }
        val note = "Personalized for $sexLbl, ${goals.age}y, ${goals.weightKg.toInt()} kg (${activity.label}) • Food estimates • $suppNote"
        return DailyVitaminsSummary(
            items = items,
            targetNote = note,
            plantByNutrient = plantTotals,
            animalByNutrient = animalTotals
        )
    }

    // Navigation / UI helpers
    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        if (_hcStatus.value.isConnected && goals.value.autoSyncHealthConnect) {
            viewModelScope.launch { repository.syncHealthConnect(date) }
        }
    }

    fun shiftDate(days: Long) = selectDate(_selectedDate.value.plusDays(days))
    fun setTrendRange(days: Int) { _trendRangeDays.value = days }
    fun setTargetMeal(mealType: MealType) { _targetMealForAdd.value = mealType }
    fun clearToast() { _toastMessage.value = null }
    fun showToast(msg: String) { _toastMessage.value = msg }

    fun openFoodDetail(food: FoodItemEntity, mealType: MealType? = null) {
        if (mealType != null) _targetMealForAdd.value = mealType
        _selectedFoodForDetail.value = food
        if (FoodImageCache.isRemoteUrl(food.imageUrl)) {
            viewModelScope.launch {
                val cached = repository.cacheOnlineFoodAndImage(food)
                if (_selectedFoodForDetail.value?.id == food.id) {
                    _selectedFoodForDetail.value = cached
                }
                // Update matching item inside current remoteResults so thumbnail switches to local cache
                _searchState.value = _searchState.value.copy(
                    remoteResults = _searchState.value.remoteResults.map {
                        if (it.id == cached.id) cached else it
                    }
                )
            }
        }
    }

    fun closeFoodDetail() { _selectedFoodForDetail.value = null }

    // Water & Protein Shake tiles
    fun addWater(amountMl: Int, label: String = "Water") {
        viewModelScope.launch {
            repository.addWater(
                dateIso = _selectedDate.value.toString(),
                amountMl = amountMl,
                label = label,
                autoSyncHc = _hcStatus.value.isConnected && goals.value.autoSyncHealthConnect
            )
            _toastMessage.value = "+${amountMl} ml logged"
        }
    }

    fun undoWater() {
        viewModelScope.launch {
            repository.removeLatestWater(_selectedDate.value.toString())
        }
    }

    fun addProteinShake(scoops: Float = 1f, customProteinG: Float? = null, customKcal: Float? = null, label: String? = null) {
        viewModelScope.launch {
            val g = goals.value
            val protein = customProteinG ?: (g.defaultScoopProteinG * scoops)
            val kcal = customKcal ?: (g.defaultScoopKcal * scoops)
            repository.addProteinShake(
                dateIso = _selectedDate.value.toString(),
                scoops = scoops,
                proteinG = protein,
                kcal = kcal,
                label = label ?: g.defaultShakeLabel,
                autoSyncHc = _hcStatus.value.isConnected && g.autoSyncHealthConnect
            )
            _toastMessage.value = "+${protein.toInt()}g protein shake logged"
        }
    }

    fun undoShake() {
        viewModelScope.launch {
            repository.removeLatestShake(_selectedDate.value.toString())
        }
    }

    // Supplements
    fun toggleSupplement(supplement: SupplementEntity) {
        viewModelScope.launch {
            repository.toggleSupplementTaken(supplement, _selectedDate.value.toString())
        }
    }

    fun addSupplement(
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
    ) {
        viewModelScope.launch {
            repository.addSupplement(
                name, dose, timing, stock, trackStock, colorHex,
                scheduleType, scheduleDays, intervalDays,
                iconType, waterWithTakeMl, nutrientContentCsv
            )
            _toastMessage.value = "Added $name"
        }
    }

    fun updateSupplement(supplement: SupplementEntity) {
        viewModelScope.launch {
            repository.updateSupplement(supplement)
            _toastMessage.value = "Updated ${supplement.name}"
        }
    }

    fun restockSupplement(id: Long, amount: Int) {
        viewModelScope.launch { repository.restockSupplement(id, amount) }
    }

    fun deleteSupplement(supplement: SupplementEntity) {
        viewModelScope.launch {
            repository.deleteSupplement(supplement.id)
            _toastMessage.value = "Removed ${supplement.name}"
        }
    }

    fun addMealPrepBatch(
        name: String,
        totalServings: Int,
        kcalPerServing: Float,
        proteinPerServing: Float,
        carbsPerServing: Float,
        fatPerServing: Float
    ) {
        viewModelScope.launch {
            repository.addMealPrepBatch(name, totalServings, kcalPerServing, proteinPerServing, carbsPerServing, fatPerServing)
            _toastMessage.value = "Saved batch \"$name\" ($totalServings servings)"
        }
    }

    fun logMealPrepServing(batch: MealPrepBatchEntity, mealType: MealType) {
        viewModelScope.launch {
            repository.logMealPrepServing(
                batch = batch,
                dateIso = _selectedDate.value.toString(),
                mealType = mealType,
                autoSyncHc = _hcStatus.value.isConnected && goals.value.autoSyncHealthConnect
            )
            _toastMessage.value = "Logged 1 serving of ${batch.name}"
        }
    }

    fun deleteMealPrepBatch(id: Long) {
        viewModelScope.launch { repository.deleteMealPrepBatch(id) }
    }

    // Search & Barcode (OpenNutriTracker style + offline first)
    fun updateSearchQuery(query: String) {
        _searchState.value = _searchState.value.copy(query = query, remoteError = null)
        remoteSearchJob?.cancel()
        if (query.isBlank()) {
            _searchState.value = _searchState.value.copy(
                localResults = emptyList(),
                remoteResults = emptyList(),
                isSearchingRemote = false
            )
            return
        }
        viewModelScope.launch {
            val local = repository.searchLocalFoods(query)
            _searchState.value = _searchState.value.copy(localResults = local)
        }
        if (query.trim().length >= 2) {
            remoteSearchJob = viewModelScope.launch {
                delay(420)
                _searchState.value = _searchState.value.copy(isSearchingRemote = true)
                val res = repository.searchOpenFoodFacts(query)
                res.fold(
                    onSuccess = { remote ->
                        val localIds = _searchState.value.localResults.map { it.id }.toSet()
                        _searchState.value = _searchState.value.copy(
                            remoteResults = remote.filterNot { it.id in localIds },
                            isSearchingRemote = false,
                            remoteError = null
                        )
                    },
                    onFailure = {
                        _searchState.value = _searchState.value.copy(
                            isSearchingRemote = false,
                            remoteError = "Offline — showing locally saved foods"
                        )
                    }
                )
            }
        }
    }

    fun setSearchFilter(filter: SearchFilter) {
        _searchState.value = _searchState.value.copy(activeFilter = filter)
    }

    fun lookupBarcode(barcode: String, onFound: (FoodItemEntity) -> Unit) {
        viewModelScope.launch {
            _searchState.value = _searchState.value.copy(
                barcodeLookupLoading = true,
                barcodeLookupError = null
            )
            val res = repository.lookupBarcode(barcode)
            res.fold(
                onSuccess = { food ->
                    if (food != null) {
                        _searchState.value = _searchState.value.copy(
                            barcodeLookupLoading = false,
                            barcodeLookupError = null
                        )
                        onFound(food)
                    } else {
                        _searchState.value = _searchState.value.copy(
                            barcodeLookupLoading = false,
                            barcodeLookupError = "No product found for barcode $barcode"
                        )
                    }
                },
                onFailure = {
                    _searchState.value = _searchState.value.copy(
                        barcodeLookupLoading = false,
                        barcodeLookupError = "Offline or lookup failed for $barcode"
                    )
                }
            )
        }
    }

    fun clearBarcodeError() {
        _searchState.value = _searchState.value.copy(barcodeLookupError = null)
    }

    // Diary & Foods CRUD
    fun logFood(food: FoodItemEntity, mealType: MealType, grams: Float) {
        viewModelScope.launch {
            repository.logFoodToDiary(
                food = food,
                dateIso = _selectedDate.value.toString(),
                mealType = mealType,
                grams = grams,
                autoSyncHc = _hcStatus.value.isConnected && goals.value.autoSyncHealthConnect
            )
            _selectedFoodForDetail.value = null
            _toastMessage.value = "${food.name} saved to ${mealType.displayName} & offline library"
        }
    }

    fun updateDiaryGrams(entry: DiaryEntryEntity, grams: Float) {
        viewModelScope.launch { repository.updateDiaryEntryGrams(entry, grams) }
    }

    fun deleteDiaryEntry(id: Long) {
        viewModelScope.launch { repository.deleteDiaryEntry(id) }
    }

    fun toggleFavoriteFood(food: FoodItemEntity) {
        viewModelScope.launch {
            repository.toggleFoodFavorite(food)
            // Keep detail sheet synced if open
            if (_selectedFoodForDetail.value?.id == food.id) {
                _selectedFoodForDetail.value = _selectedFoodForDetail.value?.copy(
                    isFavorite = !food.isFavorite,
                    isCachedOffline = true
                )
            }
            // Refresh search list item copy
            _searchState.value = _searchState.value.copy(
                localResults = _searchState.value.localResults.map {
                    if (it.id == food.id) it.copy(isFavorite = !food.isFavorite, isCachedOffline = true) else it
                },
                remoteResults = _searchState.value.remoteResults.map {
                    if (it.id == food.id) it.copy(isFavorite = !food.isFavorite, isCachedOffline = true) else it
                }
            )
        }
    }

    fun toggleOfflineCache(food: FoodItemEntity) {
        viewModelScope.launch {
            val next = !food.isCachedOffline
            repository.cacheFoodOffline(food, next)
            _toastMessage.value = if (next) "Saved for offline use" else "Removed from offline cache"
        }
    }

    fun createCustomFood(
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
        isFavorite: Boolean,
        andOpenDetail: Boolean = false
    ) {
        viewModelScope.launch {
            val saved = repository.createCustomFood(
                name, brand, barcode, servingSizeG, kcalPer100g, proteinPer100g,
                carbsPer100g, fatPer100g, fiberPer100g, sugarPer100g, sodiumMgPer100g,
                proteinCategory, isFavorite
            )
            _toastMessage.value = "Saved \"${saved.name}\" offline"
            if (andOpenDetail) _selectedFoodForDetail.value = saved
        }
    }

    fun deleteFood(food: FoodItemEntity) {
        viewModelScope.launch { repository.deleteFood(food) }
    }

    // Saved Meals (GymMane combos)
    fun saveMealFromDiary(name: String, mealType: MealType) {
        viewModelScope.launch {
            val entries = dailyState.value.diaryEntries.filter { it.mealType == mealType.name }
            if (repository.saveMealCombo(name, mealType, entries)) {
                _toastMessage.value = "Saved meal \"$name\" to favorites"
            } else {
                _toastMessage.value = "Add foods to ${mealType.displayName} first"
            }
        }
    }

    fun logSavedMeal(meal: SavedMealEntity, targetMeal: MealType = MealType.fromName(meal.mealType)) {
        viewModelScope.launch {
            repository.logSavedMeal(
                meal = meal,
                dateIso = _selectedDate.value.toString(),
                targetMeal = targetMeal,
                autoSyncHc = _hcStatus.value.isConnected && goals.value.autoSyncHealthConnect
            )
            _toastMessage.value = "Logged \"${meal.name}\" (${meal.totalKcal.toInt()} kcal)"
        }
    }

    fun toggleSavedMealFavorite(meal: SavedMealEntity) {
        viewModelScope.launch { repository.toggleMealFavorite(meal) }
    }

    fun deleteSavedMeal(id: Long) {
        viewModelScope.launch { repository.deleteSavedMeal(id) }
    }

    // Weight & Health Connect — auto-recalculates daily kcal & protein from latest weight when enabled!
    fun logWeight(weightKg: Float) {
        viewModelScope.launch {
            val g = goals.value
            repository.logWeight(
                dateIso = _selectedDate.value.toString(),
                weightKg = weightKg,
                autoSyncHc = _hcStatus.value.isConnected && g.autoSyncHealthConnect
            )
            if (g.autoAdjustDailyFromWeight) {
                val updated = g.recalculatedForWeight(weightKg)
                prefs.updateGoals(updated)
                _toastMessage.value = "Weight ${"%.1f".format(weightKg)} kg • Updated targets to ${updated.dailyKcalGoal} kcal / ${updated.proteinGoalG}g P"
            } else {
                _toastMessage.value = "Logged weight ${"%.1f".format(weightKg)} kg"
            }
        }
    }

    fun completeOnboarding(profileGoals: UserGoals, initialWeightKg: Float) {
        viewModelScope.launch {
            val recalculated = profileGoals.recalculatedForWeight(initialWeightKg)
                .copy(onboardingCompleted = true)
            prefs.updateGoals(recalculated)
            repository.logWeight(
                dateIso = LocalDate.now().toString(),
                weightKg = initialWeightKg,
                autoSyncHc = _hcStatus.value.isConnected && recalculated.autoSyncHealthConnect
            )
            _toastMessage.value = "Plan ready: ${recalculated.dailyKcalGoal} kcal • ${recalculated.proteinGoalG}g protein"
        }
    }

    fun toggleShowSupplementStock(show: Boolean) {
        viewModelScope.launch { prefs.setShowSupplementStock(show) }
    }

    fun refreshHealthConnectStatus() {
        viewModelScope.launch {
            val avail = healthConnect.getAvailability()
            val granted = healthConnect.getGrantedPermissions()
            val connected = avail == com.example.data.health.HealthConnectAvailability.AVAILABLE &&
                granted.isNotEmpty()
            _hcStatus.value = _hcStatus.value.copy(
                availability = avail,
                grantedPermissions = granted,
                isConnected = connected,
                lastSyncEpochMs = goals.value.lastHcSyncEpochMs
            )
        }
    }

    fun syncHealthConnect(silent: Boolean = false) {
        viewModelScope.launch {
            refreshHealthConnectStatus()
            if (!_hcStatus.value.isConnected) {
                if (!silent) _toastMessage.value = "Connect Google Health Connect first"
                return@launch
            }
            // v1.1: on the first sync after connecting (or after 7+ days without a sync),
            // bulk-backfill 30 days of past workouts & weights in one pass so all history
            // shows up immediately instead of trickling in day by day.
            val lastSync = goals.value.lastHcSyncEpochMs
            val shouldBackfill = lastSync == 0L ||
                (System.currentTimeMillis() - lastSync) > 7L * 24 * 60 * 60 * 1000
            val res = if (shouldBackfill) {
                repository.backfillHealthConnect(LocalDate.now().minusDays(29), LocalDate.now())
            } else {
                repository.syncHealthConnect(_selectedDate.value)
            }
            res.fold(
                onSuccess = { summary ->
                    // Auto-adjust daily targets from the latest synced weight if enabled
                    val latestWt = weightLogs.value.firstOrNull()?.weightKg
                    val g = goals.value
                    if (g.autoAdjustDailyFromWeight && latestWt != null && kotlin.math.abs(latestWt - g.weightKg) >= 0.1f) {
                        prefs.updateGoals(g.recalculatedForWeight(latestWt))
                    }
                    _hcStatus.value = _hcStatus.value.copy(
                        lastSyncEpochMs = System.currentTimeMillis(),
                        lastSyncMessage = summary
                    )
                    if (!silent) _toastMessage.value = summary
                },
                onFailure = { err ->
                    val msg = err.message ?: "Health Connect sync failed"
                    _hcStatus.value = _hcStatus.value.copy(lastSyncMessage = msg)
                    if (!silent) _toastMessage.value = msg
                }
            )
        }
    }

    fun updateGoals(newGoals: UserGoals) {
        viewModelScope.launch {
            prefs.updateGoals(newGoals)
            _toastMessage.value = "Goals updated"
        }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            prefs.setDarkTheme(!goals.value.darkThemeEnabled)
        }
    }

    // v1.2: live theme switching — applies instantly, no full goal save needed
    fun setAppTheme(themeId: String, accent: Int? = null, accent2: Int? = null, accent3: Int? = null) {
        viewModelScope.launch {
            prefs.setAppTheme(themeId, accent, accent2, accent3)
            _toastMessage.value = when (themeId) {
                "MATTE" -> "Theme: Matte Graphite"
                "LIGHT" -> "Theme: Daylight"
                "NEON" -> "Theme: Neon"
                "BLOSSOM" -> "Theme: Blossom 🌸"
                "OCEAN" -> "Theme: Ocean"
                "FOREST" -> "Theme: Forest"
                "CB_PROTAN" -> "Theme: Protan colour-blind safe"
                "CB_DEUTAN" -> "Theme: Deutan colour-blind safe"
                "CB_TRITAN" -> "Theme: Tritan colour-blind safe"
                "CUSTOM" -> "Theme: Custom accents"
                else -> "Theme updated"
            }
        }
    }
}

private data class Quint<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
