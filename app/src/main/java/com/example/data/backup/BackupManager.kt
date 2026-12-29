package com.example.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.health.HealthConnectManager
import com.example.data.inferFoodCategoryShared
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.FoodItemEntity
import com.example.data.local.MealPrepBatchEntity
import com.example.data.local.ProteinShakeLogEntity
import com.example.data.local.SavedMealEntity
import com.example.data.local.SupplementEntity
import com.example.data.local.SupplementLogEntity
import com.example.data.local.TrackBratDatabase
import com.example.data.local.WaterLogEntity
import com.example.data.local.WeightLogEntity
import com.example.data.local.WorkoutBurnEntity
import com.example.data.model.MealType
import com.example.data.model.ProteinCategory
import com.example.data.model.ProteinQualityScorer
import com.example.data.prefs.UserGoals
import com.example.data.prefs.UserPreferencesStore
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/** Everything TrackBrat stores, in one JSON document. Unknown/missing fields default safely. */
@JsonClass(generateAdapter = true)
data class BackupPayload(
    val format: String = "trackbrat-backup",
    val backupVersion: Int = 1,
    val exportedAt: String = "",
    val appVersion: String = "",
    val goals: UserGoals? = null,
    val foods: List<FoodItemEntity> = emptyList(),
    val diaryEntries: List<DiaryEntryEntity> = emptyList(),
    val savedMeals: List<SavedMealEntity> = emptyList(),
    val waterLogs: List<WaterLogEntity> = emptyList(),
    val proteinShakeLogs: List<ProteinShakeLogEntity> = emptyList(),
    val supplements: List<SupplementEntity> = emptyList(),
    val supplementLogs: List<SupplementLogEntity> = emptyList(),
    val weightLogs: List<WeightLogEntity> = emptyList(),
    val workoutBurns: List<WorkoutBurnEntity> = emptyList(),
    val mealPrepBatches: List<MealPrepBatchEntity> = emptyList()
)

/** Which parts of a backup to restore, and whether existing rows should be replaced. */
data class RestoreSelection(
    val goals: Boolean = true,
    val diary: Boolean = true,
    val hydration: Boolean = true,
    val weights: Boolean = true,
    val supplements: Boolean = true,
    val meals: Boolean = true,
    val workouts: Boolean = true,
    val replaceExisting: Boolean = false
)

/** Row counts written by an import; [skipped] counts rows that already existed. */
data class ImportCounts(
    val goals: Int = 0,
    val foods: Int = 0,
    val diaryEntries: Int = 0,
    val waterLogs: Int = 0,
    val shakes: Int = 0,
    val supplements: Int = 0,
    val supplementLogs: Int = 0,
    val weightLogs: Int = 0,
    val workouts: Int = 0,
    val savedMeals: Int = 0,
    val mealPrepBatches: Int = 0,
    val skipped: Int = 0,
    val invalid: Int = 0
) {
    val total: Int
        get() = goals + foods + diaryEntries + waterLogs + shakes + supplements + supplementLogs +
            weightLogs + workouts + savedMeals + mealPrepBatches

    fun summary(): String {
        val parts = buildList {
            if (goals > 0) add("profile & settings")
            if (weightLogs > 0) add("$weightLogs weigh-in(s)")
            if (diaryEntries > 0) add("$diaryEntries food entr${if (diaryEntries == 1) "y" else "ies"}")
            if (waterLogs > 0) add("$waterLogs drink(s)")
            if (shakes > 0) add("$shakes shake(s)")
            if (supplements > 0) add("$supplements supplement(s)")
            if (supplementLogs > 0) add("$supplementLogs supplement log(s)")
            if (savedMeals > 0) add("$savedMeals meal plan(s)")
            if (mealPrepBatches > 0) add("$mealPrepBatches meal prep batch(es)")
            if (workouts > 0) add("$workouts workout(s)")
            if (foods > 0) add("$foods food(s)")
        }
        val head = if (parts.isEmpty()) "Nothing new to import" else "Imported " + parts.joinToString(" • ")
        val tail = buildList {
            if (skipped > 0) add("$skipped already existed and were kept")
            if (invalid > 0) add("$invalid row(s) could not be read")
        }.joinToString(", ")
        return if (tail.isBlank()) head else "$head ($tail)"
    }
}

class BackupManager(
    private val db: TrackBratDatabase,
    private val prefs: UserPreferencesStore,
    private val healthConnect: HealthConnectManager,
    private val appVersion: String
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val backupAdapter = moshi.adapter(BackupPayload::class.java).indent("  ")

    // ------------------------------------------------------------------ export

    suspend fun buildBackupJson(): String = withContext(Dispatchers.IO) {
        val payload = BackupPayload(
            exportedAt = LocalDateTime.now().withNano(0).toString(),
            appVersion = appVersion,
            goals = prefs.goalsFlow.first(),
            foods = db.foodDao().getUserOwnedFoods(),
            diaryEntries = db.diaryDao().getAllEntries(),
            savedMeals = db.savedMealDao().getAll(),
            waterLogs = db.hydrationDao().getAllWater(),
            proteinShakeLogs = db.hydrationDao().getAllShakes(),
            supplements = db.supplementDao().getAllSupplements(),
            supplementLogs = db.supplementDao().getAllLogs(),
            weightLogs = db.biometricsDao().getAllWeights(),
            workoutBurns = db.biometricsDao().getAllWorkouts(),
            mealPrepBatches = db.mealPrepDao().getAll()
        )
        backupAdapter.toJson(payload)
    }

    suspend fun buildWeightCsv(): String = withContext(Dispatchers.IO) {
        buildString {
            appendLine(CsvUtil.csvRow("Date", "Weight (kg)", "Source"))
            db.biometricsDao().getAllWeights().forEach { w ->
                appendLine(
                    CsvUtil.csvRow(
                        w.dateIso,
                        String.format(Locale.US, "%.2f", w.weightKg),
                        if (w.source == "HEALTH_CONNECT") "Health Connect" else "Manual"
                    )
                )
            }
        }
    }

    suspend fun buildDiaryCsv(): String = withContext(Dispatchers.IO) {
        val zone = ZoneId.systemDefault()
        buildString {
            appendLine(
                CsvUtil.csvRow(
                    "Date", "Time", "Meal", "Food", "Brand", "Amount (g)", "Calories (kcal)",
                    "Protein (g)", "Carbs (g)", "Fat (g)", "Fiber (g)", "Sugar (g)", "Sodium (mg)"
                )
            )
            db.diaryDao().getAllEntries().forEach { e ->
                val time = runCatching {
                    LocalDateTime.ofInstant(Instant.ofEpochMilli(e.timestamp), zone)
                }.getOrNull()
                appendLine(
                    CsvUtil.csvRow(
                        e.dateIso,
                        time?.let { String.format(Locale.US, "%02d:%02d", it.hour, it.minute) } ?: "",
                        MealType.fromName(e.mealType).displayName,
                        e.foodName,
                        e.brand,
                        e.grams.toInt().toString(),
                        e.kcal.toInt().toString(),
                        fmt(e.proteinG), fmt(e.carbsG), fmt(e.fatG), fmt(e.fiberG), fmt(e.sugarG), e.sodiumMg.toInt().toString()
                    )
                )
            }
        }
    }

    // ------------------------------------------------------------------ file I/O

    suspend fun writeText(context: Context, uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter()?.use { it.write(text) }
                ?: error("Could not open file for writing")
        }.isSuccess
    }

    suspend fun readText(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("Could not open file")
    }

    fun parseBackup(json: String): BackupPayload {
        val payload = try {
            backupAdapter.fromJson(json) ?: error("Empty backup file")
        } catch (t: Throwable) {
            throw IllegalArgumentException("This is not a TrackBrat backup file (${t.message ?: "unreadable"})")
        }
        require(payload.format == "trackbrat-backup") {
            "This is not a TrackBrat backup file (format: ${payload.format.ifBlank { "unknown" }})"
        }
        return payload
    }

    // ------------------------------------------------------------------ restore

    suspend fun restore(payload: BackupPayload, sel: RestoreSelection): ImportCounts = withContext(Dispatchers.IO) {
        var foods = 0
        var diary = 0
        var water = 0
        var shakes = 0
        var supps = 0
        var suppLogs = 0
        var weights = 0
        var workouts = 0
        var savedMeals = 0
        var mealPrep = 0
        var skipped = 0

        db.withTransaction {
            if (sel.replaceExisting) {
                if (sel.diary) db.diaryDao().clearAll()
                if (sel.hydration) {
                    db.hydrationDao().clearAllWater()
                    db.hydrationDao().clearAllShakes()
                }
                if (sel.weights) db.biometricsDao().clearAllWeights()
                if (sel.workouts) db.biometricsDao().clearAllWorkouts()
                if (sel.supplements) {
                    db.supplementDao().clearAllLogs()
                    db.supplementDao().clearAllSupplements()
                }
                if (sel.meals) {
                    db.savedMealDao().clearAll()
                    db.mealPrepDao().clearAll()
                }
            }

            // Foods: never overwrite catalog rows; just make sure starred items stay starred.
            val userFoods = payload.foods.filter { it.id.isNotBlank() }
            if (userFoods.isNotEmpty()) {
                db.foodDao().insertAllIgnore(userFoods)
                userFoods.filter { it.isFavorite }.forEach { db.foodDao().setFavorite(it.id, true) }
                foods = userFoods.size
            }

            if (sel.diary) {
                val existingKeys = if (sel.replaceExisting) emptySet() else {
                    db.diaryDao().getAllEntries().map { Triple(it.dateIso, it.foodId, it.timestamp) }.toHashSet()
                }
                val rows = payload.diaryEntries.filter { it.dateIso.isValidIsoDate() && it.dateIso.isNotBlank() }
                val toInsert = rows.filter { sel.replaceExisting || Triple(it.dateIso, it.foodId, it.timestamp) !in existingKeys }
                if (toInsert.isNotEmpty()) {
                    db.diaryDao().insertAll(if (sel.replaceExisting) toInsert else toInsert.map { it.copy(id = 0) })
                }
                diary = toInsert.size
                skipped += rows.size - toInsert.size
            }

            if (sel.hydration) {
                val existingWater = if (sel.replaceExisting) emptySet() else {
                    db.hydrationDao().getAllWater().map { it.timestamp to it.amountMl }.toHashSet()
                }
                val waterRows = payload.waterLogs.filter { it.dateIso.isValidIsoDate() }
                val waterToInsert = waterRows.filter { sel.replaceExisting || (it.timestamp to it.amountMl) !in existingWater }
                if (waterToInsert.isNotEmpty()) {
                    db.hydrationDao().insertWaterAll(if (sel.replaceExisting) waterToInsert else waterToInsert.map { it.copy(id = 0) })
                }
                water = waterToInsert.size
                skipped += waterRows.size - waterToInsert.size

                val existingShakes = if (sel.replaceExisting) emptySet() else {
                    db.hydrationDao().getAllShakes().map { it.timestamp to it.scoops }.toHashSet()
                }
                val shakeRows = payload.proteinShakeLogs.filter { it.dateIso.isValidIsoDate() }
                val shakeToInsert = shakeRows.filter { sel.replaceExisting || (it.timestamp to it.scoops) !in existingShakes }
                if (shakeToInsert.isNotEmpty()) {
                    db.hydrationDao().insertShakes(if (sel.replaceExisting) shakeToInsert else shakeToInsert.map { it.copy(id = 0) })
                }
                shakes = shakeToInsert.size
                skipped += shakeRows.size - shakeToInsert.size
            }

            if (sel.supplements) {
                val byName = if (sel.replaceExisting) emptyMap() else {
                    db.supplementDao().getAllSupplements().associateBy { it.name.trim().lowercase(Locale.ROOT) }
                }
                val idMap = HashMap<Long, Long>()
                payload.supplements.forEach { s ->
                    val match = byName[s.name.trim().lowercase(Locale.ROOT)]
                    val localId = when {
                        sel.replaceExisting -> db.supplementDao().upsertSupplement(s)
                        match != null -> match.id
                        else -> db.supplementDao().upsertSupplement(s.copy(id = 0))
                    }
                    idMap[s.id] = localId
                    if (sel.replaceExisting || match == null) supps++
                }
                val existingLogs = if (sel.replaceExisting) emptySet() else {
                    db.supplementDao().getAllLogs().map { it.supplementId to it.dateIso }.toHashSet()
                }
                payload.supplementLogs.forEach { log ->
                    val localSuppId = idMap[log.supplementId] ?: return@forEach
                    if (!log.dateIso.isValidIsoDate()) return@forEach
                    if (!sel.replaceExisting && (localSuppId to log.dateIso) in existingLogs) {
                        skipped++
                        return@forEach
                    }
                    db.supplementDao().insertLog(log.copy(id = if (sel.replaceExisting) log.id else 0L, supplementId = localSuppId))
                    suppLogs++
                }
            }

            if (sel.weights) {
                val existingDates = if (sel.replaceExisting) emptySet() else {
                    db.biometricsDao().getAllWeights().map { it.dateIso }.toHashSet()
                }
                // one entry per day — the newest reading of each day wins inside the backup too
                val perDay = payload.weightLogs
                    .filter { it.dateIso.isValidIsoDate() && it.weightKg > 0f }
                    .groupBy { it.dateIso }
                    .mapNotNull { (_, list) -> list.maxByOrNull { it.timestamp } }
                    .sortedBy { it.dateIso }
                val toInsert = perDay.filter { sel.replaceExisting || it.dateIso !in existingDates }
                if (toInsert.isNotEmpty()) {
                    db.biometricsDao().insertWeights(if (sel.replaceExisting) toInsert else toInsert.map { it.copy(id = 0) })
                }
                weights = toInsert.size
                skipped += perDay.size - toInsert.size
            }

            if (sel.workouts) {
                val rows = payload.workoutBurns.filter { it.id.isNotBlank() && it.dateIso.isValidIsoDate() }
                if (rows.isNotEmpty()) db.biometricsDao().upsertWorkouts(rows)
                workouts = rows.size
            }

            if (sel.meals) {
                val existingMealNames = if (sel.replaceExisting) emptySet() else {
                    db.savedMealDao().getAll().map { it.name.trim().lowercase(Locale.ROOT) }.toHashSet()
                }
                val mealRows = payload.savedMeals.filter { sel.replaceExisting || it.name.trim().lowercase(Locale.ROOT) !in existingMealNames }
                if (mealRows.isNotEmpty()) {
                    db.savedMealDao().insertAll(if (sel.replaceExisting) mealRows else mealRows.map { it.copy(id = 0) })
                }
                savedMeals = mealRows.size
                skipped += payload.savedMeals.size - mealRows.size

                val batchRows = payload.mealPrepBatches
                if (batchRows.isNotEmpty()) {
                    db.mealPrepDao().insertAll(if (sel.replaceExisting) batchRows else batchRows.map { it.copy(id = 0) })
                }
                mealPrep = batchRows.size
            }
        }

        var goals = 0
        if (sel.goals) {
            payload.goals?.let { g ->
                prefs.updateGoals(g)
                goals = 1
            }
        }

        ImportCounts(
            goals = goals, foods = foods, diaryEntries = diary, waterLogs = water, shakes = shakes,
            supplements = supps, supplementLogs = suppLogs, weightLogs = weights, workouts = workouts,
            savedMeals = savedMeals, mealPrepBatches = mealPrep, skipped = skipped
        )
    }

    // ------------------------------------------------------------------ CSV import (other trackers)

    private val dateAliases = setOf(
        "date", "datetime", "day", "dateandtime", "dateconsumed", "consumedat", "loggedat", "entrydate",
        "weighindate", "dateweighed", "weighedon", "timestamp", "time"
    )
    private val timeAliases = setOf("time", "timeofday", "consumedtime", "loggedtime")
    private val weightAliases = setOf(
        "weight", "weightkg", "kg", "kgs", "kilograms", "kilogram", "pounds", "lb", "lbs", "weightlb",
        "weightlbs", "weightpounds", "bodyweight", "weightkg", "weightkgs", "currentweight"
    )
    private val mealAliases = setOf("meal", "mealtype", "mealname", "category", "mealcategory")
    private val nameAliases = setOf(
        "food", "foodname", "name", "fooditem", "item", "description", "product", "dish", "fooddescription",
        "itemname", "mealitem", "ingredient"
    )
    private val qtyAliases = setOf(
        "quantity", "amount", "qty", "serving", "servingamount", "portion", "grams", "weight", "volume",
        "servingsize", "quantityamount", "numberofservings"
    )
    private val unitAliases = setOf("unit", "servingunit", "measure", "quantityunit", "servingdescription", "unitname", "servingtext")
    private val kcalAliases = setOf(
        "calories", "kcal", "energy", "energycalories", "calorieskcal", "energykcal", "cal", "caloriescal",
        "kilocalories", "energykcal", "kcal", "caloriescalories", "calories kcal", "totalcalories", "caloriescount"
    )
    private val proteinAliases = setOf("protein", "proteing", "proteingrams", "protein grams", "proteins", "proteincontent")
    private val carbsAliases = setOf(
        "carbohydrates", "carbohydrate", "carbs", "carbohydratesg", "carbsg", "carbohydrateg", "carbg",
        "totalcarbohydrates", "totalcarbs", "totalcarbohydrate", "carbohydrate", "carbs", "carbohydratesg"
    )
    private val fatAliases = setOf("fat", "fatg", "totalfat", "fatgrams", "totalfatg", "fats")
    private val fiberAliases = setOf("fiber", "fiberg", "dietaryfiber", "dietaryfiberg", "fibre", "fibreg", "fibergrams")
    private val sugarAliases = setOf("sugar", "sugars", "sugarg", "sugarsg", "totalsugar", "sugargrams", "addedsugars")
    private val sodiumAliases = setOf("sodium", "sodiummg", "salt", "sodiummilligrams", "sodiummg")

    /**
     * Imports a weight history exported by another tracker. The date and weight columns are
     * found by header (falling back to the first two columns) and duplicate days are skipped.
     */
    suspend fun importWeightCsv(text: String, dateOrder: DateOrder, preferPounds: Boolean?): ImportCounts =
        withContext(Dispatchers.IO) {
            val rows = CsvUtil.parse(text)
            require(rows.size >= 2) { "The file has no data rows" }
            val header = rows.first()
            val dateIdx = CsvUtil.findColumn(header, dateAliases) ?: 0
            val weightIdx = CsvUtil.findColumn(header, weightAliases) ?: 1
            require(header.size > dateIdx && header.size > weightIdx) { "Could not find date and weight columns" }

            val values = rows.drop(1).mapNotNull { CsvUtil.parseNumber(it.getOrNull(weightIdx)) }
            val headerSaysPounds = CsvUtil.looksLikePounds(header.getOrNull(weightIdx))
            val headerSaysKg = header.getOrNull(weightIdx)?.lowercase(Locale.ROOT)?.contains("kg") == true
            val pounds = preferPounds ?: when {
                headerSaysPounds -> true
                headerSaysKg -> false
                // a typical adult weighs 40–160 kg; 130+ "kg" readings usually mean pounds
                else -> values.isNotEmpty() && values.filter { it > 15f }.let { v -> v.isNotEmpty() && v.sorted()[v.size / 2] > 130f }
            }

            val perDay = sortedMapOf<String, Float>()
            var invalid = 0
            rows.drop(1).forEach { r ->
                if (r.size <= maxOf(dateIdx, weightIdx)) {
                    invalid++
                    return@forEach
                }
                val parsed = CsvUtil.parseDate(r[dateIdx], dateOrder)
                var kg = CsvUtil.parseNumber(r[weightIdx])
                if (parsed == null || kg == null || kg <= 15f || kg > 700f) {
                    invalid++
                    return@forEach
                }
                if (pounds) kg /= 2.20462f
                if (kg <= 15f || kg > 350f) {
                    invalid++
                    return@forEach
                }
                perDay[parsed.date.toString()] = kg
            }

            var imported = 0
            var skipped = 0
            db.withTransaction {
                perDay.forEach { (iso, kg) ->
                    if (db.biometricsDao().getWeightForDate(iso) == null) {
                        db.biometricsDao().insertWeight(
                            WeightLogEntity(dateIso = iso, weightKg = kg, source = SOURCE_IMPORT, timestamp = iso.startOfDayMs())
                        )
                        imported++
                    } else {
                        skipped++
                    }
                }
            }
            ImportCounts(weightLogs = imported, skipped = skipped, invalid = invalid)
        }

    /**
     * Imports a food diary export. Columns are matched by header (date + food name are
     * mandatory, macros are optional); rows that already exist are skipped.
     */
    suspend fun importDiaryCsv(text: String, dateOrder: DateOrder, sourceLabel: String): ImportCounts =
        withContext(Dispatchers.IO) {
            val rows = CsvUtil.parse(text)
            require(rows.size >= 2) { "The file has no data rows" }
            val header = rows.first()
            val dateIdx = CsvUtil.findColumn(header, dateAliases) ?: 0
            val nameIdx = CsvUtil.findColumn(header, nameAliases)
                ?: throw IllegalArgumentException("Could not find a food/name column")
            val timeIdx = CsvUtil.findColumnExcluding(header, timeAliases, dateIdx)
            val mealIdx = CsvUtil.findColumn(header, mealAliases)
            val qtyIdx = CsvUtil.findColumnExcluding(header, qtyAliases, null)
            val unitIdx = CsvUtil.findColumn(header, unitAliases)
            val kcalIdx = CsvUtil.findColumn(header, kcalAliases)
            val proteinIdx = CsvUtil.findColumn(header, proteinAliases)
            val carbsIdx = CsvUtil.findColumn(header, carbsAliases)
            val fatIdx = CsvUtil.findColumn(header, fatAliases)
            val fiberIdx = CsvUtil.findColumn(header, fiberAliases)
            val sugarIdx = CsvUtil.findColumn(header, sugarAliases)
            val sodiumIdx = CsvUtil.findColumn(header, sodiumAliases)
            val zone = ZoneId.systemDefault()

            val existing = db.diaryDao().getAllEntries()
                .map { Triple(it.dateIso, it.foodName.trim().lowercase(Locale.ROOT), Math.round(it.kcal)) }
                .toHashSet()

            val toInsert = mutableListOf<DiaryEntryEntity>()
            var skipped = 0
            var invalid = 0
            rows.drop(1).forEachIndexed { index, r ->
                if (r.size <= dateIdx || r.size <= nameIdx) {
                    invalid++
                    return@forEachIndexed
                }
                val name = r[nameIdx].trim()
                val parsed = CsvUtil.parseDate(r[dateIdx], dateOrder)
                if (name.isEmpty() || parsed == null) {
                    invalid++
                    return@forEachIndexed
                }
                val minutes = timeIdx?.let { CsvUtil.parseDate("2000-01-01 " + r.getOrNull(it).orEmpty())?.minutesOfDay }
                    ?: parsed.minutesOfDay
                val meal = CsvUtil.parseMealType(mealIdx?.let { r.getOrNull(it) }, minutes)

                fun col(idx: Int?): Float = idx?.let { CsvUtil.parseNumber(r.getOrNull(it)) } ?: 0f
                var grams = col(qtyIdx)
                val unit = unitIdx?.let { r.getOrNull(it) }?.trim()?.lowercase(Locale.ROOT).orEmpty()
                val unitIsGrams = unit.isEmpty() || unit in setOf("g", "gm", "gram", "grams", "gr", "ml", "mls")
                if (!unitIsGrams || grams <= 0f) grams = 100f
                val kcalFromCol = col(kcalIdx)
                val protein = col(proteinIdx)
                val carbs = col(carbsIdx)
                val fat = col(fatIdx)
                if (kcalFromCol <= 0f && protein <= 0f && carbs <= 0f && fat <= 0f) {
                    invalid++
                    return@forEachIndexed
                }
                val kcal = if (kcalFromCol > 0f) kcalFromCol else protein * 4f + carbs * 4f + fat * 9f

                val key = Triple(parsed.date.toString(), name.lowercase(Locale.ROOT), Math.round(kcal))
                if (key in existing) {
                    skipped++
                    return@forEachIndexed
                }
                existing += key

                val factor = grams / 100f
                val assessment = ProteinQualityScorer.assess(
                    name = name,
                    proteinPer100g = if (factor > 0f) protein / factor else protein,
                    kcalPer100g = if (factor > 0f) kcal / factor else kcal
                )
                val category = ProteinCategory.fromName(assessment.category.name)
                val time = parsed.date.atStartOfDay(zone)
                    .plusSeconds(((minutes ?: 12 * 60) * 60L) + index.coerceAtMost(86_000).toLong())
                toInsert += DiaryEntryEntity(
                    dateIso = parsed.date.toString(),
                    mealType = meal.name,
                    foodId = "import_" + sha1(name.lowercase(Locale.ROOT)).take(16),
                    foodName = name,
                    brand = sourceLabel,
                    grams = grams,
                    kcal = kcal,
                    proteinG = protein,
                    carbsG = carbs,
                    fatG = fat,
                    fiberG = col(fiberIdx),
                    sugarG = col(sugarIdx),
                    sodiumMg = col(sodiumIdx),
                    proteinQualityScore = assessment.score,
                    proteinCategory = assessment.category.name,
                    leucineG = assessment.leucinePer100g * factor,
                    animalProteinG = if (category == ProteinCategory.DAIRY_WHEY || category == ProteinCategory.COMPLETE_ANIMAL) protein else 0f,
                    foodCategory = inferFoodCategoryShared(name, sourceLabel),
                    imageUrl = null,
                    timestamp = time.toInstant().toEpochMilli()
                )
            }
            if (toInsert.isNotEmpty()) db.diaryDao().insertAll(toInsert)
            ImportCounts(diaryEntries = toInsert.size, skipped = skipped, invalid = invalid)
        }

    /**
     * "Import from Health Connect": pulls nutrition, hydration and weight records written by
     * any app (scales, other trackers) into the log, skipping anything already stored.
     * [days] null means everything available (capped at five years back).
     */
    suspend fun importFromHealthConnect(days: Int?): ImportCounts = withContext(Dispatchers.IO) {
        val end = LocalDate.now()
        val start = if (days == null) end.minusYears(5) else end.minusDays((days - 1).coerceAtLeast(0).toLong())
        val zone = ZoneId.systemDefault()

        val nutrition = healthConnect.readNutritionRange(start, end)
        val hydration = healthConnect.readHydrationRange(start, end)
        val weights = healthConnect.readWeightRange(start, end)

        var diary = 0
        var water = 0
        var weightCount = 0
        var skipped = 0

        db.withTransaction {
            val existingDiary = db.diaryDao().getAllEntries()
            val diaryBuckets = HashMap<Long, MutableList<Pair<String, Int>>>()
            existingDiary.forEach { e ->
                diaryBuckets.getOrPut(e.timestamp / 1000L) { mutableListOf() }.add(e.foodName.trim().lowercase(Locale.ROOT) to Math.round(e.kcal))
            }
            fun diaryExists(ms: Long, name: String, kcal: Float): Boolean {
                val bucket = ms / 1000L
                val target = name.trim().lowercase(Locale.ROOT) to Math.round(kcal)
                for (b in (bucket - 1)..(bucket + 1)) {
                    if (diaryBuckets[b]?.any { it == target } == true) return true
                }
                return false
            }
            val nutritionRows = nutrition
                .filter { it.kcal > 0f }
                .sortedBy { it.startMs }
                .mapNotNull { n ->
                    if (diaryExists(n.startMs, n.name, n.kcal)) {
                        skipped++
                        return@mapNotNull null
                    }
                    val grams = 100f
                    val assessment = ProteinQualityScorer.assess(name = n.name, proteinPer100g = n.proteinG, kcalPer100g = n.kcal)
                    val category = ProteinCategory.fromName(assessment.category.name)
                    DiaryEntryEntity(
                        dateIso = Instant.ofEpochMilli(n.startMs).atZone(zone).toLocalDate().toString(),
                        mealType = hcMealType(n.mealType).name,
                        foodId = "hc_" + sha1(n.name.lowercase(Locale.ROOT)).take(16),
                        foodName = n.name,
                        brand = "Health Connect" + if (n.sourceApp.isNotBlank()) " • ${n.sourceApp}" else "",
                        grams = grams,
                        kcal = n.kcal,
                        proteinG = n.proteinG,
                        carbsG = n.carbsG,
                        fatG = n.fatG,
                        fiberG = n.fiberG,
                        sugarG = n.sugarG,
                        sodiumMg = n.sodiumMg,
                        proteinQualityScore = assessment.score,
                        proteinCategory = assessment.category.name,
                        leucineG = assessment.leucinePer100g,
                        animalProteinG = if (category == ProteinCategory.DAIRY_WHEY || category == ProteinCategory.COMPLETE_ANIMAL) n.proteinG else 0f,
                        foodCategory = inferFoodCategoryShared(n.name, ""),
                        timestamp = n.startMs,
                        syncedToHealthConnect = true
                    )
                }
            if (nutritionRows.isNotEmpty()) {
                db.diaryDao().insertAll(nutritionRows.map { it.copy(id = 0) })
                diary = nutritionRows.size
            }

            val existingWaterTs = db.hydrationDao().getAllWater().map { it.timestamp / 1000L }.toHashSet()
            val waterRows = hydration
                .filter { it.second > 0 }
                .filter { (ms, _) ->
                    val bucket = ms / 1000L
                    val exists = ((bucket - 1)..(bucket + 1)).any { it in existingWaterTs }
                    if (exists) skipped++
                    !exists
                }
                .map { (ms, ml) ->
                    WaterLogEntity(
                        dateIso = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate().toString(),
                        amountMl = ml,
                        label = "Water (Health Connect)",
                        timestamp = ms,
                        syncedToHealthConnect = true
                    )
                }
            if (waterRows.isNotEmpty()) {
                db.hydrationDao().insertWaterAll(waterRows)
                water = waterRows.size
            }

            val perDay = weights.groupBy { it.first }.mapNotNull { (_, list) -> list.maxByOrNull { it.third } }
            perDay.forEach { (day, kg, ms) ->
                val iso = day.toString()
                if (db.biometricsDao().getWeightForDate(iso) == null) {
                    db.biometricsDao().insertWeight(
                        WeightLogEntity(dateIso = iso, weightKg = kg, source = "HEALTH_CONNECT", timestamp = ms)
                    )
                    weightCount++
                } else {
                    skipped++
                }
            }
        }

        ImportCounts(diaryEntries = diary, waterLogs = water, weightLogs = weightCount, skipped = skipped)
    }

    private fun hcMealType(hc: Int): MealType = when (hc) {
        1 -> MealType.BREAKFAST
        2 -> MealType.LUNCH
        3 -> MealType.DINNER
        4 -> MealType.SNACK
        else -> MealType.LUNCH
    }

    private fun fmt(v: Float): String = if (v == v.toLong().toFloat()) v.toLong().toString() else String.format(Locale.US, "%.1f", v)

    private fun sha1(s: String): String = MessageDigest.getInstance("SHA-1")
        .digest(s.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

    private fun String.isValidIsoDate(): Boolean = runCatching { LocalDate.parse(this) }.isSuccess

    private fun String.startOfDayMs(): Long = runCatching {
        LocalDate.parse(this).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }.getOrDefault(System.currentTimeMillis())

    companion object {
        const val SOURCE_IMPORT = "IMPORT"
    }
}
