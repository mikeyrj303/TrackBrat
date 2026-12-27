package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ActivityLevel
import com.example.data.model.BiologicalSex
import com.example.data.model.BodyMetricsCalculator
import com.example.data.model.FitnessGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "trackbrat_prefs")

data class UserGoals(
    // Onboarding & body profile (drives automatic daily kcal & protein calculation)
    val onboardingCompleted: Boolean = false,
    val sex: String = BiologicalSex.MALE.name,
    val age: Int = 26,
    val heightCm: Float = 178f,
    val weightKg: Float = 80f,
    val neckCm: Float = 38f,
    val waistCm: Float = 84f,
    val hipCm: Float = 96f,
    val bodyFatPct: Float = 16f,
    val useManualBodyFat: Boolean = false,
    val activityLevel: String = ActivityLevel.MODERATE.name,
    val fitnessGoal: String = FitnessGoal.MAINTAIN.name,
    val proteinPerKgLbm: Float = 2.1f,
    val autoAdjustDailyFromWeight: Boolean = true,

    // Active nutrition targets (recomputed daily from latest weight when autoAdjust is enabled)
    val dailyKcalGoal: Int = 2400,
    val proteinGoalG: Int = 155,
    val carbsGoalG: Int = 260,
    val fatGoalG: Int = 72,
    val waterGoalMl: Int = 3000,
    val sugarGoalG: Int = 50,
    val sodiumGoalMg: Int = 2300,

    // Protein shaker settings
    val shakeProteinGoalG: Int = 50,
    val defaultScoopProteinG: Float = 25f,
    val defaultScoopKcal: Float = 115f,
    val defaultShakeLabel: String = "Whey protein",

    // Biometrics & UI preferences
    val targetWeightKg: Float = 76f,
    val includeWorkoutBurnInBudget: Boolean = true,
    val autoSyncHealthConnect: Boolean = true,
    val darkThemeEnabled: Boolean = true,
    // v1.2: full theme engine — preset id + custom RGB accents
    val appTheme: String = "MATTE",
    val customAccent: Int = 0xFF6DA8D2.toInt(),
    val customAccent2: Int = 0xFFD1926A.toInt(),
    val customAccent3: Int = 0xFF93AE76.toInt(),
    val useMetricUnits: Boolean = true,
    val showSupplementStockCounter: Boolean = false, // Optional per user request!
    val showTopNutritionSummary: Boolean = true,
    val showWeekDayStrip: Boolean = true,
    val showQuickSearchBar: Boolean = true,
    val showQuickCollections: Boolean = true,
    val showWaterCard: Boolean = true,
    val showProteinCard: Boolean = true,
    val showSupplementsCard: Boolean = true,
    val showMealPrepCard: Boolean = true,
    val showMealPlansCard: Boolean = true,
    val showInDetailCards: Boolean = true,
    val showProteinQualityCard: Boolean = true,
    val showVitaminsCard: Boolean = true,
    val showTrendCharts: Boolean = true,
    val lastHcSyncEpochMs: Long = 0L
) {
    fun recalculatedForWeight(newWeightKg: Float): UserGoals {
        val sexEnum = BiologicalSex.fromName(sex)
        val computedBf = if (useManualBodyFat) {
            bodyFatPct
        } else {
            BodyMetricsCalculator.calculateNavyBodyFatPct(sexEnum, heightCm, neckCm, waistCm, hipCm)
                ?: bodyFatPct
        }
        val targets = BodyMetricsCalculator.calculateTargets(
            sex = sexEnum,
            age = age,
            heightCm = heightCm,
            weightKg = newWeightKg,
            bodyFatPct = computedBf,
            activityLevel = ActivityLevel.fromName(activityLevel),
            goal = FitnessGoal.fromName(fitnessGoal),
            proteinPerKgLbmOverride = proteinPerKgLbm
        )
        return copy(
            weightKg = newWeightKg,
            bodyFatPct = targets.bodyFatPct,
            dailyKcalGoal = targets.targetKcal,
            proteinGoalG = targets.proteinG,
            carbsGoalG = targets.carbsG,
            fatGoalG = targets.fatG,
            waterGoalMl = targets.waterMl,
            sugarGoalG = targets.sugarLimitG,
            sodiumGoalMg = targets.sodiumLimitMg
        )
    }
}

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val SEX = stringPreferencesKey("bio_sex")
        val AGE = intPreferencesKey("bio_age")
        val HEIGHT_CM = floatPreferencesKey("bio_height_cm")
        val WEIGHT_KG = floatPreferencesKey("bio_weight_kg")
        val NECK_CM = floatPreferencesKey("bio_neck_cm")
        val WAIST_CM = floatPreferencesKey("bio_waist_cm")
        val HIP_CM = floatPreferencesKey("bio_hip_cm")
        val BODY_FAT_PCT = floatPreferencesKey("bio_bf_pct")
        val MANUAL_BF = booleanPreferencesKey("bio_manual_bf")
        val ACTIVITY = stringPreferencesKey("bio_activity")
        val FITNESS_GOAL = stringPreferencesKey("bio_goal")
        val PROTEIN_PER_LBM = floatPreferencesKey("bio_protein_per_lbm")
        val AUTO_ADJUST_WEIGHT = booleanPreferencesKey("auto_adjust_weight")

        val KCAL_GOAL = intPreferencesKey("kcal_goal")
        val PROTEIN_GOAL = intPreferencesKey("protein_goal")
        val CARBS_GOAL = intPreferencesKey("carbs_goal")
        val FAT_GOAL = intPreferencesKey("fat_goal")
        val WATER_GOAL = intPreferencesKey("water_goal")
        val SUGAR_GOAL = intPreferencesKey("sugar_goal")
        val SODIUM_GOAL = intPreferencesKey("sodium_goal")

        val SHAKE_GOAL = intPreferencesKey("shake_goal")
        val SCOOP_PROTEIN = floatPreferencesKey("scoop_protein")
        val SCOOP_KCAL = floatPreferencesKey("scoop_kcal")
        val SHAKE_LABEL = stringPreferencesKey("shake_label")
        val TARGET_WEIGHT = floatPreferencesKey("target_weight_kg")
        val INCLUDE_BURN = booleanPreferencesKey("include_burn")
        val AUTO_SYNC_HC = booleanPreferencesKey("auto_sync_hc")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val APP_THEME = stringPreferencesKey("app_theme")
        val CUSTOM_ACCENT = intPreferencesKey("custom_accent")
        val CUSTOM_ACCENT2 = intPreferencesKey("custom_accent2")
        val CUSTOM_ACCENT3 = intPreferencesKey("custom_accent3")
        val USE_METRIC = booleanPreferencesKey("use_metric")
        val SHOW_SUPP_STOCK = booleanPreferencesKey("show_supp_stock")
        val SHOW_TOP_SUMMARY = booleanPreferencesKey("show_top_summary")
        val SHOW_WEEK_STRIP = booleanPreferencesKey("show_week_strip")
        val SHOW_QUICK_SEARCH = booleanPreferencesKey("show_quick_search")
        val SHOW_COLLECTIONS = booleanPreferencesKey("show_collections")
        val SHOW_WATER_CARD = booleanPreferencesKey("show_water_card")
        val SHOW_PROTEIN_CARD = booleanPreferencesKey("show_protein_card")
        val SHOW_SUPP_CARD = booleanPreferencesKey("show_supp_card")
        val SHOW_MEAL_PREP = booleanPreferencesKey("show_meal_prep")
        val SHOW_MEAL_PLANS = booleanPreferencesKey("show_meal_plans")
        val SHOW_IN_DETAIL = booleanPreferencesKey("show_in_detail")
        val SHOW_PROTEIN_QUALITY = booleanPreferencesKey("show_protein_quality")
        val SHOW_VITAMINS = booleanPreferencesKey("show_vitamins")
        val SHOW_TREND_CHARTS = booleanPreferencesKey("show_trend_charts")
        val LAST_HC_SYNC = longPreferencesKey("last_hc_sync")
    }

    val goalsFlow: Flow<UserGoals> = context.dataStore.data.map { p ->
        UserGoals(
            onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
            sex = p[Keys.SEX] ?: BiologicalSex.MALE.name,
            age = p[Keys.AGE] ?: 26,
            heightCm = p[Keys.HEIGHT_CM] ?: 178f,
            weightKg = p[Keys.WEIGHT_KG] ?: 80f,
            neckCm = p[Keys.NECK_CM] ?: 38f,
            waistCm = p[Keys.WAIST_CM] ?: 84f,
            hipCm = p[Keys.HIP_CM] ?: 96f,
            bodyFatPct = p[Keys.BODY_FAT_PCT] ?: 16f,
            useManualBodyFat = p[Keys.MANUAL_BF] ?: false,
            activityLevel = p[Keys.ACTIVITY] ?: ActivityLevel.MODERATE.name,
            fitnessGoal = p[Keys.FITNESS_GOAL] ?: FitnessGoal.MAINTAIN.name,
            proteinPerKgLbm = p[Keys.PROTEIN_PER_LBM] ?: 2.1f,
            autoAdjustDailyFromWeight = p[Keys.AUTO_ADJUST_WEIGHT] ?: true,

            dailyKcalGoal = p[Keys.KCAL_GOAL] ?: 2400,
            proteinGoalG = p[Keys.PROTEIN_GOAL] ?: 155,
            carbsGoalG = p[Keys.CARBS_GOAL] ?: 260,
            fatGoalG = p[Keys.FAT_GOAL] ?: 72,
            waterGoalMl = p[Keys.WATER_GOAL] ?: 3000,
            sugarGoalG = p[Keys.SUGAR_GOAL] ?: 50,
            sodiumGoalMg = p[Keys.SODIUM_GOAL] ?: 2300,

            shakeProteinGoalG = p[Keys.SHAKE_GOAL] ?: 50,
            defaultScoopProteinG = p[Keys.SCOOP_PROTEIN] ?: 25f,
            defaultScoopKcal = p[Keys.SCOOP_KCAL] ?: 115f,
            defaultShakeLabel = p[Keys.SHAKE_LABEL] ?: "Whey protein",
            targetWeightKg = p[Keys.TARGET_WEIGHT] ?: 76f,
            includeWorkoutBurnInBudget = p[Keys.INCLUDE_BURN] ?: true,
            autoSyncHealthConnect = p[Keys.AUTO_SYNC_HC] ?: true,
            darkThemeEnabled = p[Keys.DARK_THEME] ?: true,
            appTheme = p[Keys.APP_THEME] ?: "MATTE",
            customAccent = p[Keys.CUSTOM_ACCENT] ?: 0xFF6DA8D2.toInt(),
            customAccent2 = p[Keys.CUSTOM_ACCENT2] ?: 0xFFD1926A.toInt(),
            customAccent3 = p[Keys.CUSTOM_ACCENT3] ?: 0xFF93AE76.toInt(),
            useMetricUnits = p[Keys.USE_METRIC] ?: true,
            showSupplementStockCounter = p[Keys.SHOW_SUPP_STOCK] ?: false,
            showTopNutritionSummary = p[Keys.SHOW_TOP_SUMMARY] ?: true,
            showWeekDayStrip = p[Keys.SHOW_WEEK_STRIP] ?: true,
            showQuickSearchBar = p[Keys.SHOW_QUICK_SEARCH] ?: true,
            showQuickCollections = p[Keys.SHOW_COLLECTIONS] ?: true,
            showWaterCard = p[Keys.SHOW_WATER_CARD] ?: true,
            showProteinCard = p[Keys.SHOW_PROTEIN_CARD] ?: true,
            showSupplementsCard = p[Keys.SHOW_SUPP_CARD] ?: true,
            showMealPrepCard = p[Keys.SHOW_MEAL_PREP] ?: true,
            showMealPlansCard = p[Keys.SHOW_MEAL_PLANS] ?: true,
            showInDetailCards = p[Keys.SHOW_IN_DETAIL] ?: true,
            showProteinQualityCard = p[Keys.SHOW_PROTEIN_QUALITY] ?: true,
            showVitaminsCard = p[Keys.SHOW_VITAMINS] ?: true,
            showTrendCharts = p[Keys.SHOW_TREND_CHARTS] ?: true,
            lastHcSyncEpochMs = p[Keys.LAST_HC_SYNC] ?: 0L
        )
    }

    suspend fun updateGoals(goals: UserGoals) {
        context.dataStore.edit { p ->
            p[Keys.ONBOARDING_DONE] = goals.onboardingCompleted
            p[Keys.SEX] = goals.sex
            p[Keys.AGE] = goals.age
            p[Keys.HEIGHT_CM] = goals.heightCm
            p[Keys.WEIGHT_KG] = goals.weightKg
            p[Keys.NECK_CM] = goals.neckCm
            p[Keys.WAIST_CM] = goals.waistCm
            p[Keys.HIP_CM] = goals.hipCm
            p[Keys.BODY_FAT_PCT] = goals.bodyFatPct
            p[Keys.MANUAL_BF] = goals.useManualBodyFat
            p[Keys.ACTIVITY] = goals.activityLevel
            p[Keys.FITNESS_GOAL] = goals.fitnessGoal
            p[Keys.PROTEIN_PER_LBM] = goals.proteinPerKgLbm
            p[Keys.AUTO_ADJUST_WEIGHT] = goals.autoAdjustDailyFromWeight

            p[Keys.KCAL_GOAL] = goals.dailyKcalGoal
            p[Keys.PROTEIN_GOAL] = goals.proteinGoalG
            p[Keys.CARBS_GOAL] = goals.carbsGoalG
            p[Keys.FAT_GOAL] = goals.fatGoalG
            p[Keys.WATER_GOAL] = goals.waterGoalMl
            p[Keys.SUGAR_GOAL] = goals.sugarGoalG
            p[Keys.SODIUM_GOAL] = goals.sodiumGoalMg

            p[Keys.SHAKE_GOAL] = goals.shakeProteinGoalG
            p[Keys.SCOOP_PROTEIN] = goals.defaultScoopProteinG
            p[Keys.SCOOP_KCAL] = goals.defaultScoopKcal
            p[Keys.SHAKE_LABEL] = goals.defaultShakeLabel
            p[Keys.TARGET_WEIGHT] = goals.targetWeightKg
            p[Keys.INCLUDE_BURN] = goals.includeWorkoutBurnInBudget
            p[Keys.AUTO_SYNC_HC] = goals.autoSyncHealthConnect
            p[Keys.DARK_THEME] = goals.darkThemeEnabled
            p[Keys.APP_THEME] = goals.appTheme
            p[Keys.CUSTOM_ACCENT] = goals.customAccent
            p[Keys.CUSTOM_ACCENT2] = goals.customAccent2
            p[Keys.CUSTOM_ACCENT3] = goals.customAccent3
            p[Keys.USE_METRIC] = goals.useMetricUnits
            p[Keys.SHOW_SUPP_STOCK] = goals.showSupplementStockCounter
            p[Keys.SHOW_TOP_SUMMARY] = goals.showTopNutritionSummary
            p[Keys.SHOW_WEEK_STRIP] = goals.showWeekDayStrip
            p[Keys.SHOW_QUICK_SEARCH] = goals.showQuickSearchBar
            p[Keys.SHOW_COLLECTIONS] = goals.showQuickCollections
            p[Keys.SHOW_WATER_CARD] = goals.showWaterCard
            p[Keys.SHOW_PROTEIN_CARD] = goals.showProteinCard
            p[Keys.SHOW_SUPP_CARD] = goals.showSupplementsCard
            p[Keys.SHOW_MEAL_PREP] = goals.showMealPrepCard
            p[Keys.SHOW_MEAL_PLANS] = goals.showMealPlansCard
            p[Keys.SHOW_IN_DETAIL] = goals.showInDetailCards
            p[Keys.SHOW_PROTEIN_QUALITY] = goals.showProteinQualityCard
            p[Keys.SHOW_VITAMINS] = goals.showVitaminsCard
            p[Keys.SHOW_TREND_CHARTS] = goals.showTrendCharts
        }
    }

    suspend fun setLastHcSync(epochMs: Long) {
        context.dataStore.edit { p -> p[Keys.LAST_HC_SYNC] = epochMs }
    }

    suspend fun setShowSupplementStock(show: Boolean) {
        context.dataStore.edit { p -> p[Keys.SHOW_SUPP_STOCK] = show }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { p -> p[Keys.DARK_THEME] = enabled }
    }

    // v1.2: immediate theme switching without waiting for a full goal save
    suspend fun setAppTheme(themeId: String, accent: Int? = null, accent2: Int? = null, accent3: Int? = null) {
        context.dataStore.edit { p ->
            p[Keys.APP_THEME] = themeId
            if (accent != null) p[Keys.CUSTOM_ACCENT] = accent
            if (accent2 != null) p[Keys.CUSTOM_ACCENT2] = accent2
            if (accent3 != null) p[Keys.CUSTOM_ACCENT3] = accent3
        }
    }
}
