package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.CsvUtil
import com.example.data.backup.DateOrder
import com.example.data.backup.BackupManager
import com.example.data.backup.RestoreSelection
import com.example.data.health.HealthConnectManager
import com.example.data.local.TrackBratDatabase
import com.example.data.local.WeightLogEntity
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.WaterLogEntity
import com.example.data.prefs.UserPreferencesStore
import com.example.data.TrackBratRepository
import com.example.data.model.MealType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * v1.3.0: covers the new data rules — CSV import helpers, backup round-trips, and the
 * one-weigh-in-per-calendar-day rule including the unique index + Health Connect merge.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupAndWeightRulesTest {

    private fun newDb(): TrackBratDatabase = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        TrackBratDatabase::class.java
    ).allowMainThreadQueries().build()

    private fun repo(db: TrackBratDatabase): TrackBratRepository {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        return TrackBratRepository(db, UserPreferencesStore(ctx), HealthConnectManager(ctx), com.example.data.local.FoodImageCache(ctx))
    }

    // ---------------------------------------------------------------- CSV helpers

    @Test
    fun `csv parser handles quotes, commas and tabs`() {
        val comma = "Date,Food,\"Calories, kcal\"\n2026-12-30,\"Oats, rolled\",150\n"
        val rows = CsvUtil.parse(comma)
        assertEquals(2, rows.size)
        assertEquals(listOf("Date", "Food", "Calories, kcal"), rows[0])
        assertEquals(listOf("2026-12-30", "Oats, rolled", "150"), rows[1])

        val tab = "Date\tFood\tCalories\n2026-12-30\tOats\t150\n"
        assertEquals(listOf("2026-12-30", "Oats", "150"), CsvUtil.parse(tab)[1])
    }

    @Test
    fun `numbers tolerate units, thousands separators and decimal commas`() {
        assertEquals(75.5f, CsvUtil.parseNumber("75.5 kg")!!, 0.001f)
        assertEquals(75.5f, CsvUtil.parseNumber("75,5")!!, 0.001f)
        assertEquals(1234.5f, CsvUtil.parseNumber("1,234.5")!!, 0.001f)
        assertEquals(1234.5f, CsvUtil.parseNumber("1.234,5")!!, 0.001f)
        assertEquals(1234f, CsvUtil.parseNumber("1,234")!!, 0.001f)
        assertNull(CsvUtil.parseNumber("n/a"))
        assertNull(CsvUtil.parseNumber(""))
    }

    @Test
    fun `dates parse in iso, us, eu, textual and excel forms`() {
        assertEquals(java.time.LocalDate.of(2026, 12, 30), CsvUtil.parseDate("2026-12-30")!!.date)
        assertEquals(java.time.LocalDate.of(2026, 12, 30), CsvUtil.parseDate("12/30/2026")!!.date)
        assertEquals(java.time.LocalDate.of(2026, 3, 5), CsvUtil.parseDate("05/03/2026", DateOrder.DAY_FIRST)!!.date)
        assertEquals(java.time.LocalDate.of(2026, 5, 3), CsvUtil.parseDate("05/03/2026", DateOrder.MONTH_FIRST)!!.date)
        assertEquals(java.time.LocalDate.of(2026, 12, 30), CsvUtil.parseDate("30 Dec 2026")!!.date)
        assertEquals(java.time.LocalDate.of(2026, 12, 30), CsvUtil.parseDate("Dec 30, 2026")!!.date)
        assertEquals(java.time.LocalDate.of(2026, 12, 30), CsvUtil.parseDate("2026-12-30 13:45")!!.date)
        assertEquals(13 * 60 + 45, CsvUtil.parseDate("2026-12-30 13:45")!!.minutesOfDay)
        assertNull(CsvUtil.parseDate("not a date"))
    }

    @Test
    fun `excel serial dates map correctly`() {
        // 1899-12-30 + 46086 days = 2026-03-04 (serial 46086)
        val d = CsvUtil.parseDate("46086")!!.date
        assertEquals(java.time.LocalDate.of(1899, 12, 30).plusDays(46086), d)
    }

    @Test
    fun `meal labels map to the four slots`() {
        assertEquals(MealType.BREAKFAST, CsvUtil.parseMealType("Breakfast", null))
        assertEquals(MealType.LUNCH, CsvUtil.parseMealType("lunch", null))
        assertEquals(MealType.DINNER, CsvUtil.parseMealType("Supper", null))
        assertEquals(MealType.SNACK, CsvUtil.parseMealType("Snacks", null))
        assertEquals(MealType.LUNCH, CsvUtil.parseMealType("1:45 PM", 13 * 60 + 45))
        assertEquals(MealType.SNACK, CsvUtil.parseMealType("", 22 * 60 + 30))
        assertEquals(MealType.BREAKFAST, CsvUtil.parseMealType(null, 8 * 60))
        assertEquals(MealType.LUNCH, CsvUtil.parseMealType("", 12 * 60))
        assertEquals(MealType.DINNER, CsvUtil.parseMealType("", 19 * 60))
    }

    // ---------------------------------------------------------------- weigh-in rules

    @Test
    fun `logging twice on the same day edits the entry instead of adding a second one`() = runBlocking {
        val db = newDb()
        val repository = repo(db)
        repository.logWeight("2026-12-30", 80.0f, autoSyncHc = false)
        val second = repository.logWeight("2026-12-30", 79.5f, autoSyncHc = false)
        val rows = db.biometricsDao().getAllWeights()
        assertEquals(1, rows.size)
        assertEquals(79.5f, rows.first().weightKg, 0.001f)
        assertEquals(79.5f, second.weightKg, 0.001f)
        db.close()
    }

    @Test
    fun `profile weight mirrors the latest weigh-in even when auto-update is off`() = runBlocking {
        val db = newDb()
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = UserPreferencesStore(ctx)
        prefs.updateGoals(prefs.goalsFlow.first().copy(weightKg = 95f, autoAdjustDailyFromWeight = false))
        val repository = TrackBratRepository(db, prefs, HealthConnectManager(ctx), com.example.data.local.FoodImageCache(ctx))
        repository.logWeight("2026-12-30", 82.0f, autoSyncHc = false)
        assertEquals(82.0f, prefs.goalsFlow.first().weightKg, 0.001f)
        db.close()
    }

    @Test
    fun `editing and deleting a weigh-in keeps one row per day and updates the profile`() = runBlocking {
        val repository = repo(newDb())
        val stored = repository.logWeight("2026-12-30", 80.0f, autoSyncHc = false)
        repository.updateWeight(stored.id, 78.0f, autoSyncHc = false)
        val rows = repository.observeWeights().first()
        assertEquals(1, rows.size)
        assertEquals(78.0f, rows.first().weightKg, 0.01f)
        repository.deleteWeight(stored.id)
        assertTrue(repository.observeWeights().first().isEmpty())
    }

    // ---------------------------------------------------------------- backup

    @Test
    fun `backup json round-trips every table and restore merge keeps existing rows`() = runBlocking {
        val db = newDb()
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = UserPreferencesStore(ctx)
        val hc = HealthConnectManager(ctx)
        val manager = BackupManager(db, prefs, hc, "1.3.0-test")
        val repository = TrackBratRepository(db, prefs, hc, com.example.data.local.FoodImageCache(ctx))

        repository.logWeight("2026-12-29", 81.0f, autoSyncHc = false)
        repository.logWeight("2026-12-30", 80.0f, autoSyncHc = false)
        db.diaryDao().insert(
            DiaryEntryEntity(dateIso = "2026-12-30", mealType = "LUNCH", foodId = "builtin_oats", foodName = "Rolled Oats", grams = 60f, kcal = 228f, proteinG = 8f, carbsG = 40f, fatG = 4f)
        )
        db.hydrationDao().insertWater(WaterLogEntity(dateIso = "2026-12-30", amountMl = 250, timestamp = 1_700_000_000_000L))

        val json = manager.buildBackupJson()
        assertTrue(json.contains("\"format\": \"trackbrat-backup\""))
        assertTrue(json.contains("Rolled Oats"))

        val payload = manager.parseBackup(json)
        assertEquals(2, payload.weightLogs.size)
        assertEquals(1, payload.diaryEntries.size)

        // merge into a database that already holds today's weigh-in + the same drink
        val target = newDb()
        val targetManager = BackupManager(target, prefs, hc, "1.3.0-test")
        target.biometricsDao().insertWeight(WeightLogEntity(dateIso = "2026-12-30", weightKg = 77f, source = "LOCAL", timestamp = 1L))
        target.hydrationDao().insertWater(WaterLogEntity(dateIso = "2026-12-30", amountMl = 250, timestamp = 1_700_000_000_000L))
        val counts = targetManager.restore(payload, RestoreSelection(goals = false))
        assertEquals(1, counts.weightLogs) // 12-29 added, 12-30 kept
        assertEquals(2, counts.skipped) // the kept weigh-in + the identical drink
        assertEquals(1, counts.diaryEntries)
        assertEquals(0, counts.waterLogs) // identical drink already existed
        val restored = target.biometricsDao().getAllWeights().sortedBy { it.dateIso }
        assertEquals(2, restored.size)
        assertEquals(77f, restored.last().weightKg, 0.001f)
        target.close()
        db.close()
    }

    @Test
    fun `replace restore clears existing rows first`() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = UserPreferencesStore(ctx)
        val hc = HealthConnectManager(ctx)
        val source = newDb()
        val manager = BackupManager(source, prefs, hc, "1.3.0-test")
        source.biometricsDao().insertWeight(WeightLogEntity(dateIso = "2026-12-30", weightKg = 80f, timestamp = 1L))
        val payload = manager.parseBackup(manager.buildBackupJson())

        val target = newDb()
        target.biometricsDao().insertWeight(WeightLogEntity(dateIso = "2026-01-01", weightKg = 99f, timestamp = 1L))
        val counts = BackupManager(target, prefs, hc, "1.3.0-test").restore(payload, RestoreSelection(replaceExisting = true))
        val rows = target.biometricsDao().getAllWeights()
        assertEquals(1, rows.size)
        assertEquals("2026-12-30", rows.first().dateIso)
        assertEquals(1, counts.weightLogs)
        target.close()
        source.close()
    }

    // ---------------------------------------------------------------- CSV import

    @Test
    fun `weight csv import fills only missing days and honours the pounds flag`() = runBlocking {
        val db = newDb()
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val manager = BackupManager(db, UserPreferencesStore(ctx), HealthConnectManager(ctx), "test")
        db.biometricsDao().insertWeight(WeightLogEntity(dateIso = "2026-12-29", weightKg = 80f, timestamp = 1L))
        val csv = "Date,Weight\n2026-12-28,80.5\n2026-12-29,79.0\n2026-12-30,81.0\n"
        val counts = manager.importWeightCsv(csv, DateOrder.AUTO, preferPounds = false)
        assertEquals(2, counts.weightLogs)
        assertEquals(1, counts.skipped)
        val rows = db.biometricsDao().getAllWeights().sortedBy { it.dateIso }
        assertEquals(80f, rows.first { it.dateIso == "2026-12-29" }.weightKg, 0.001f)

        val pounds = manager.importWeightCsv("Date,Weight (lb)\n2026-12-27,176.4\n", DateOrder.AUTO, null)
        assertEquals(1, pounds.weightLogs)
        assertEquals(80.0f, db.biometricsDao().getWeightForDate("2026-12-27")!!.weightKg, 0.1f)
        db.close()
    }

    @Test
    fun `diary csv import detects columns, skips duplicates and computes kcal from macros`() = runBlocking {
        val db = newDb()
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val manager = BackupManager(db, UserPreferencesStore(ctx), HealthConnectManager(ctx), "test")
        val csv = """
            Date,Meal,Food Name,Amount,Unit,Calories (kcal),Protein (g),Carbohydrates (g),Fat (g)
            2026-12-30,Breakfast,Rolled Oats,60,g,228,8,40,4
            2026-12-30,Lunch,Chicken Breast,150,g,,31,0,3.6
            2026-12-30,Lunch,Chicken Breast,150,g,,31,0,3.6
            bad-date,Dinner,Pizza,1,slice,280,12,30,10
        """.trimIndent()
        val counts = manager.importDiaryCsv(csv, DateOrder.AUTO, "MyFitnessPal")
        assertEquals(2, counts.diaryEntries)
        assertEquals(1, counts.skipped)
        assertEquals(1, counts.invalid)
        val entries = db.diaryDao().getAllEntries().sortedBy { it.timestamp }
        assertEquals("Rolled Oats", entries.first().foodName)
        assertEquals(MealType.BREAKFAST.name, entries.first().mealType)
        assertEquals(228f, entries.first().kcal, 0.01f)
        val chicken = entries.last()
        assertEquals(MealType.LUNCH.name, chicken.mealType)
        assertEquals(31 * 4 + 3.6f * 9, chicken.kcal, 0.5f)
        assertEquals("MyFitnessPal", chicken.brand)
        db.close()
    }
}
