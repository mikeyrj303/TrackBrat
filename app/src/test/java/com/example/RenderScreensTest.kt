package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.health.HealthConnectStatus
import com.example.data.local.WeightLogEntity
import com.example.data.prefs.UserGoals
import com.example.ui.DaySummary
import com.example.ui.screens.HistoryFullscreenSheet
import com.example.ui.screens.HistoryMetric
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AppTheme
import com.example.ui.theme.TrackBratTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/**
 * Renders the new v1.3.0 surfaces to PNG so the layout can be inspected without an
 * emulator. Output goes to build/rendered/ (not part of the shipped app).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RenderScreensTest {

    @get:Rule
    val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    /**
     * Draws the window(s) straight into bitmaps. PixelCopy (captureToImage) never gets its
     * redraw callback under Robolectric, but the view hierarchy itself draws fine with
     * native graphics — including a Dialog's own window.
     */
    private fun save(name: String) {
        val dir = File("build/rendered").apply { mkdirs() }
        compose.waitForIdle()
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            if (decor.width > 0 && decor.height > 0) {
                val bitmap = android.graphics.Bitmap.createBitmap(decor.width, decor.height, android.graphics.Bitmap.Config.ARGB_8888)
                decor.draw(android.graphics.Canvas(bitmap))
                File(dir, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            }
            val dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
            val dialogDecor = dialog?.window?.decorView
            if (dialogDecor != null && dialogDecor.width > 0 && dialogDecor.height > 0) {
                val bitmap = android.graphics.Bitmap.createBitmap(dialogDecor.width, dialogDecor.height, android.graphics.Bitmap.Config.ARGB_8888)
                dialogDecor.draw(android.graphics.Canvas(bitmap))
                File(dir, "${name}_dialog.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }

    private fun sampleWeights(today: LocalDate): List<WeightLogEntity> {
        val start = today.minusDays(120)
        return (0..120).filter { it % 4 == 0 }.map { i ->
            WeightLogEntity(
                id = i.toLong() + 1,
                dateIso = start.plusDays(i.toLong()).toString(),
                weightKg = 84f - i * 0.04f + (if (i % 8 == 0) 0.3f else 0f),
                source = if (i % 12 == 0) "HEALTH_CONNECT" else "LOCAL",
                timestamp = start.plusDays(i.toLong()).toEpochDay() * 86_400_000L
            )
        }
    }

    private fun sampleDays(today: LocalDate): List<DaySummary> {
        val start = today.minusDays(120)
        return (0..120).map { i ->
            val active = i % 5 != 0
            DaySummary(
                dateIso = start.plusDays(i.toLong()).toString(),
                kcal = if (active) 1900f + (i % 7) * 140f else 0f,
                proteinG = if (active) 140f + (i % 4) * 12f else 0f,
                waterMl = if (active) 2200 + (i % 3) * 500 else 0
            )
        }
    }

    @Test
    fun renderWeightHistorySheet() {
        val today = LocalDate.now()
        compose.setContent {
            TrackBratTheme(appTheme = AppTheme.MATTE) {
                HistoryFullscreenSheet(
                    metric = HistoryMetric.WEIGHT,
                    weightLogs = sampleWeights(today),
                    daySummaries = sampleDays(today),
                    goals = UserGoals(targetWeightKg = 78f),
                    onDismiss = {},
                    onEditWeight = { _, _ -> },
                    onDeleteWeight = {},
                    onLogWeight = {},
                    onOpenDay = {},
                    onDeleteDay = {}
                )
            }
        }
        compose.waitForIdle()
        save("history_weight_month")
    }

    @Test
    fun renderCalorieHistorySheetAllRange() {
        val today = LocalDate.now()
        compose.setContent {
            TrackBratTheme(appTheme = AppTheme.LIGHT) {
                HistoryFullscreenSheet(
                    metric = HistoryMetric.CALORIES,
                    weightLogs = sampleWeights(today),
                    daySummaries = sampleDays(today),
                    goals = UserGoals(dailyKcalGoal = 2200),
                    onDismiss = {},
                    onEditWeight = { _, _ -> },
                    onDeleteWeight = {},
                    onLogWeight = {},
                    onOpenDay = {},
                    onDeleteDay = {}
                )
            }
        }
        compose.waitForIdle()
        // switch to the "Max" shortcut to exercise the range animation end state
        compose.onNodeWithTag("history_range_Max").performClick()
        compose.waitForIdle()
        Thread.sleep(900)
        compose.waitForIdle()
        save("history_calories_light")
    }

    @Test
    fun renderSettingsBodyProfileReadOnly() {
        compose.setContent {
            TrackBratTheme(appTheme = AppTheme.MATTE) {
                SettingsScreen(
                    goals = UserGoals(onboardingCompleted = true, weightKg = 82.4f, heightCm = 181f, age = 27),
                    hcStatus = HealthConnectStatus(),
                    onBack = {},
                    onSaveGoals = {},
                    onOpenOnboardingCalculator = {},
                    onRequestHcPermissions = {},
                    onSyncHcNow = {},
                    onOpenHcSettings = {}
                )
            }
        }
        compose.waitForIdle()
        save("settings_readonly")
        compose.onNodeWithTag("body_profile_edit_button").performClick()
        compose.waitForIdle()
        save("settings_edit_mode")
    }

    @Test
    fun renderDiaryTop() {
        compose.setContent {
            TrackBratTheme(appTheme = AppTheme.MATTE) {
                com.example.ui.screens.DiaryScreen(
                    state = com.example.ui.DailyNutritionUiState(
                        selectedDate = LocalDate.now().minusDays(2),
                        goals = UserGoals(onboardingCompleted = true)
                    ),
                    onSelectDate = {},
                    onAddFoodToMeal = {},
                    onOpenScanner = {},
                    onUpdateEntryGrams = { _, _ -> },
                    onDeleteEntry = {},
                    onSaveMealCombo = {}
                )
            }
        }
        compose.waitForIdle()
        save("diary_top")
        compose.onNodeWithTag("diary_date_picker_button").performClick()
        compose.waitForIdle()
        save("diary_date_picker")
    }
}
