package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.health.HealthConnectAvailability
import com.example.data.health.HealthConnectStatus
import com.example.data.model.ActivityLevel
import com.example.data.model.BiologicalSex
import com.example.data.model.BodyMetricsCalculator
import com.example.data.model.FitnessGoal
import com.example.data.prefs.UserGoals
import com.example.data.update.AppUpdateChecker
import com.example.ui.theme.AppTheme
import com.example.ui.theme.TrackBratTokens
import com.example.ui.theme.TrackBratTheme
import com.example.ui.theme.CustomThemeColors
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    goals: UserGoals,
    hcStatus: HealthConnectStatus,
    onBack: () -> Unit,
    onSaveGoals: (UserGoals) -> Unit,
    onSetAppTheme: (themeId: String, accent: Int?, accent2: Int?, accent3: Int?) -> Unit = { _, _, _, _ -> },
    onOpenOnboardingCalculator: () -> Unit,
    // v1.3.0: body profile has its own Edit → Save flow; only changed values are passed on
    onSaveBodyProfile: (UserGoals, weightChanged: Boolean, changeCount: Int) -> Unit = { _, _, _ -> },
    onRequestHcPermissions: () -> Unit,
    onSyncHcNow: () -> Unit,
    onOpenHcSettings: () -> Unit,
    // v1.3.0: backup / restore / import
    onExportBackup: () -> Unit = {},
    onExportWeightCsv: () -> Unit = {},
    onExportDiaryCsv: () -> Unit = {},
    onRestoreBackup: () -> Unit = {},
    onImportWeightCsv: () -> Unit = {},
    onImportDiaryCsv: () -> Unit = {},
    onImportHealthConnect: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val c = TrackBratTokens.colors

    // Editable body profile fields
    // v1.2.1 fix: locale-proof round-trip. "%.1f".format(x) used the system locale —
    // on comma-decimal locales the fields prefilled as "84,0", the input filter only
    // allows digits + '.', and toFloatOrNull() then failed → Save silently wrote back
    // the OLD value (the "measurements don't save" bug). All measurement fields now
    // format with Locale.US and parse through a comma-tolerant helper.
    fun parseNumberOrNull(s: String): Float? =
        s.trim().replace(',', '.').toFloatOrNull()

    fun fmt1(v: Float): String = "%.1f".format(java.util.Locale.US, v)

    var sex by remember(goals.sex) { mutableStateOf(BiologicalSex.fromName(goals.sex)) }
    var age by remember(goals.age) { mutableStateOf(goals.age.toString()) }
    var heightCm by remember(goals.heightCm) { mutableStateOf(fmt1(goals.heightCm)) }
    var weightKg by remember(goals.weightKg) { mutableStateOf(fmt1(goals.weightKg)) }
    var neckCm by remember(goals.neckCm) { mutableStateOf(fmt1(goals.neckCm)) }
    var waistCm by remember(goals.waistCm) { mutableStateOf(fmt1(goals.waistCm)) }
    var hipCm by remember(goals.hipCm) { mutableStateOf(fmt1(goals.hipCm)) }
    var useManualBf by remember(goals.useManualBodyFat) { mutableStateOf(goals.useManualBodyFat) }
    var bodyFatPct by remember(goals.bodyFatPct) { mutableStateOf(fmt1(goals.bodyFatPct)) }
    var activity by remember(goals.activityLevel) { mutableStateOf(ActivityLevel.fromName(goals.activityLevel)) }
    var fitnessGoal by remember(goals.fitnessGoal) { mutableStateOf(FitnessGoal.fromName(goals.fitnessGoal)) }
    var autoAdjustWeight by remember(goals.autoAdjustDailyFromWeight) { mutableStateOf(goals.autoAdjustDailyFromWeight) }


    // Editable daily target fields
    var kcal by remember(goals.dailyKcalGoal) { mutableStateOf(goals.dailyKcalGoal.toString()) }
    var protein by remember(goals.proteinGoalG) { mutableStateOf(goals.proteinGoalG.toString()) }
    var carbs by remember(goals.carbsGoalG) { mutableStateOf(goals.carbsGoalG.toString()) }
    var fat by remember(goals.fatGoalG) { mutableStateOf(goals.fatGoalG.toString()) }
    var water by remember(goals.waterGoalMl) { mutableStateOf(goals.waterGoalMl.toString()) }
    var sugar by remember(goals.sugarGoalG) { mutableStateOf(goals.sugarGoalG.toString()) }
    var sodium by remember(goals.sodiumGoalMg) { mutableStateOf(goals.sodiumGoalMg.toString()) }
    var scoopProtein by remember(goals.defaultScoopProteinG) { mutableStateOf(goals.defaultScoopProteinG.toInt().toString()) }
    var targetWeight by remember(goals.targetWeightKg) { mutableStateOf(fmt1(goals.targetWeightKg)) }

    // v1.3.0: the body profile is read-only until "Edit" is pressed; the draft fields
    // below are only wired to inputs while editing, and only the changed values are saved.
    var editMode by rememberSaveable { mutableStateOf(false) }

    var includeBurn by remember(goals.includeWorkoutBurnInBudget) { mutableStateOf(goals.includeWorkoutBurnInBudget) }
    var autoSyncHc by remember(goals.autoSyncHealthConnect) { mutableStateOf(goals.autoSyncHealthConnect) }
    var darkTheme by remember(goals.darkThemeEnabled) { mutableStateOf(goals.darkThemeEnabled) }
    // v1.2: selected theme preset + custom accent hex fields
    var selectedTheme by remember(goals.appTheme) { mutableStateOf(AppTheme.entries.firstOrNull { it.name == goals.appTheme } ?: AppTheme.MATTE) }
    var customA1 by remember(goals.customAccent) { mutableStateOf(Integer.toHexString(goals.customAccent and 0xFFFFFF).uppercase().padStart(6, '0')) }
    var customA2 by remember(goals.customAccent2) { mutableStateOf(Integer.toHexString(goals.customAccent2 and 0xFFFFFF).uppercase().padStart(6, '0')) }
    var customA3 by remember(goals.customAccent3) { mutableStateOf(Integer.toHexString(goals.customAccent3 and 0xFFFFFF).uppercase().padStart(6, '0')) }
    var useMetric by remember(goals.useMetricUnits) { mutableStateOf(goals.useMetricUnits) }
    // v1.2.1: validation feedback for the Save button (bad input used to be silent)
    var weightSaveError by remember { mutableStateOf<String?>(null) }
    // v1.3.0: Cancel restores every draft field from the saved profile
    fun resetBodyDraft() {
        sex = BiologicalSex.fromName(goals.sex)
        age = goals.age.toString()
        heightCm = fmt1(goals.heightCm)
        weightKg = fmt1(goals.weightKg)
        neckCm = fmt1(goals.neckCm)
        waistCm = fmt1(goals.waistCm)
        hipCm = fmt1(goals.hipCm)
        useManualBf = goals.useManualBodyFat
        bodyFatPct = fmt1(goals.bodyFatPct)
        activity = ActivityLevel.fromName(goals.activityLevel)
        fitnessGoal = FitnessGoal.fromName(goals.fitnessGoal)
        autoAdjustWeight = goals.autoAdjustDailyFromWeight
        weightSaveError = null
    }
    var showSuppStock by remember(goals.showSupplementStockCounter) { mutableStateOf(goals.showSupplementStockCounter) }
    var showTopSummary by remember(goals.showTopNutritionSummary) { mutableStateOf(goals.showTopNutritionSummary) }
    var showWeekStrip by remember(goals.showWeekDayStrip) { mutableStateOf(goals.showWeekDayStrip) }
    var showQuickSearch by remember(goals.showQuickSearchBar) { mutableStateOf(goals.showQuickSearchBar) }
    var showCollections by remember(goals.showQuickCollections) { mutableStateOf(goals.showQuickCollections) }
    var showWaterCard by remember(goals.showWaterCard) { mutableStateOf(goals.showWaterCard) }
    var showProteinCard by remember(goals.showProteinCard) { mutableStateOf(goals.showProteinCard) }
    var showSuppsCard by remember(goals.showSupplementsCard) { mutableStateOf(goals.showSupplementsCard) }
    var showMealPrepCard by remember(goals.showMealPrepCard) { mutableStateOf(goals.showMealPrepCard) }
    var showMealPlansCard by remember(goals.showMealPlansCard) { mutableStateOf(goals.showMealPlansCard) }
    var showInDetailCard by remember(goals.showInDetailCards) { mutableStateOf(goals.showInDetailCards) }
    var showProteinQualityCard by remember(goals.showProteinQualityCard) { mutableStateOf(goals.showProteinQualityCard) }
    var showVitaminsCard by remember(goals.showVitaminsCard) { mutableStateOf(goals.showVitaminsCard) }
    var showTrendCharts by remember(goals.showTrendCharts) { mutableStateOf(goals.showTrendCharts) }

    fun applyCalculatedTargets() {
        val h = parseNumberOrNull(heightCm) ?: goals.heightCm
        val w = parseNumberOrNull(weightKg) ?: goals.weightKg
        val a = age.toIntOrNull() ?: goals.age
        val bf = if (useManualBf) {
            parseNumberOrNull(bodyFatPct)
        } else {
            BodyMetricsCalculator.calculateNavyBodyFatPct(
                sex, h, parseNumberOrNull(neckCm) ?: goals.neckCm, parseNumberOrNull(waistCm) ?: goals.waistCm,
                parseNumberOrNull(hipCm) ?: goals.hipCm
            )
        }
        val t = BodyMetricsCalculator.calculateTargets(sex, a, h, w, bf, activity, fitnessGoal)
        bodyFatPct = fmt1(t.bodyFatPct)
        kcal = t.targetKcal.toString()
        protein = t.proteinG.toString()
        carbs = t.carbsG.toString()
        fat = t.fatG.toString()
        water = t.waterMl.toString()
        sugar = t.sugarLimitG.toString()
        sodium = t.sodiumLimitMg.toString()
    }

    // v1.2: LIVE recalculation — while editing, as soon as any body value changes (sex, age,
    // height, weight, measurements, activity, goal, manual BF) the daily requirement fields
    // update instantly so the user sees the catered result before saving. Hand-edited
    // targets stay untouched until the next body change; bodyFatPct is an OUTPUT here
    // (auto Navy formula), not a trigger.
    LaunchedEffect(sex, age, heightCm, weightKg, neckCm, waistCm, hipCm, useManualBf, activity, fitnessGoal) {
        if (!editMode) return@LaunchedEffect
        val h = parseNumberOrNull(heightCm) ?: goals.heightCm
        val w = parseNumberOrNull(weightKg) ?: goals.weightKg
        val a = age.toIntOrNull() ?: goals.age
        val bfInput = if (useManualBf) parseNumberOrNull(bodyFatPct) else null
        val navyBf = BodyMetricsCalculator.calculateNavyBodyFatPct(
            sex, h, parseNumberOrNull(neckCm) ?: goals.neckCm, parseNumberOrNull(waistCm) ?: goals.waistCm,
            parseNumberOrNull(hipCm) ?: goals.hipCm
        )
        val bf = bfInput ?: navyBf
        if (h > 0f && w > 0f && a > 0 && bf != null && bf > 0f) {
            val t = BodyMetricsCalculator.calculateTargets(sex, a, h, w, bf, activity, fitnessGoal)
            if (!useManualBf && navyBf != null) bodyFatPct = fmt1(navyBf)
            kcal = t.targetKcal.toString()
            protein = t.proteinG.toString()
            carbs = t.carbsG.toString()
            fat = t.fatG.toString()
            water = t.waterMl.toString()
            sugar = t.sugarLimitG.toString()
            sodium = t.sodiumLimitMg.toString()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Body Profile & Auto-Calculation Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // v1.3.0: one explicit Edit toggle. Nothing in this card is clickable
                        // until it is pressed; Cancel drops the draft, Save applies only the
                        // values that actually changed (listed under "Changes").
                        val changes = bodyProfileChanges(goals, sex, age, heightCm, weightKg, neckCm, waistCm, hipCm, useManualBf, bodyFatPct, activity, fitnessGoal, autoAdjustWeight)
                        val weightInvalid = (parseNumberOrNull(weightKg) ?: 0f) <= 0f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "BODY PROFILE",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            if (!editMode) {
                                GlassPillButton(
                                    text = "Edit",
                                    icon = Icons.Rounded.Edit,
                                    filled = true,
                                    onClick = { editMode = true },
                                    modifier = Modifier.testTag("body_profile_edit_button")
                                )
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassPillButton(
                                        text = "Cancel",
                                        icon = Icons.Rounded.Close,
                                        onClick = {
                                            resetBodyDraft()
                                            editMode = false
                                        },
                                        modifier = Modifier.testTag("body_profile_cancel_button")
                                    )
                                    GlassPillButton(
                                        text = if (changes.isEmpty()) "Save" else "Save ${changes.size} change${if (changes.size == 1) "" else "s"}",
                                        icon = Icons.Rounded.Check,
                                        filled = true,
                                        enabled = !weightInvalid,
                                        onClick = {
                                            weightSaveError = null
                                            onSaveBodyProfile(
                                                goals.copy(
                                                    sex = sex.name,
                                                    age = age.toIntOrNull() ?: goals.age,
                                                    heightCm = parseNumberOrNull(heightCm) ?: goals.heightCm,
                                                    weightKg = parseNumberOrNull(weightKg) ?: goals.weightKg,
                                                    neckCm = parseNumberOrNull(neckCm) ?: goals.neckCm,
                                                    waistCm = parseNumberOrNull(waistCm) ?: goals.waistCm,
                                                    hipCm = parseNumberOrNull(hipCm) ?: goals.hipCm,
                                                    bodyFatPct = parseNumberOrNull(bodyFatPct) ?: goals.bodyFatPct,
                                                    useManualBodyFat = useManualBf,
                                                    activityLevel = activity.name,
                                                    fitnessGoal = fitnessGoal.name,
                                                    autoAdjustDailyFromWeight = autoAdjustWeight
                                                ),
                                                changes.any { it.label == "Weight" },
                                                changes.size
                                            )
                                            editMode = false
                                        },
                                        modifier = Modifier.testTag("body_profile_save_button")
                                    )
                                }
                            }
                        }

                        if (editMode && changes.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = c.emerald.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, c.emerald.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "CHANGES",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                        color = c.emerald
                                    )
                                    changes.forEach { ch ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = ch.label,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onBackground,
                                                modifier = Modifier.width(110.dp)
                                            )
                                            Text(
                                                text = "${ch.from} → ${ch.to}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (editMode) {
                            Text(
                                text = "No changes yet — edit any value below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textMuted,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }

                        // sex: selectable chips while editing, static pills otherwise
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BiologicalSex.entries.forEach { s ->
                                FilterChip(
                                    selected = sex == s,
                                    onClick = { sex = s },
                                    enabled = editMode,
                                    label = { Text(s.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = c.ctaBackground,
                                        selectedLabelColor = c.ctaContent,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (editMode) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(age, { age = it.filter(Char::isDigit) }, label = { Text("Age") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(heightCm, { heightCm = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } }, label = { Text("Height cm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(
                                    weightKg,
                                    { weightKg = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                                    label = { Text("Weight kg") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    isError = weightInvalid,
                                    supportingText = if (weightInvalid) {
                                        { Text("Enter a number greater than 0") }
                                    } else null,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReadOnlyField("Age", "${goals.age}", Modifier.weight(1f))
                                ReadOnlyField("Height", "${fmt1(goals.heightCm)} cm", Modifier.weight(1f))
                                ReadOnlyField("Weight", "${fmt1(goals.weightKg)} kg", Modifier.weight(1f))
                            }
                            Text(
                                text = "Weight follows your latest weigh-in — log or sync one and this value updates automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textMuted,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }

                        if (editMode) {
                            ToggleRow(
                                title = "Enter Body Fat % manually",
                                subtitle = "Off = US Navy circumference formula",
                                checked = useManualBf,
                                onCheckedChange = { useManualBf = it }
                            )
                            if (useManualBf) {
                                OutlinedTextField(
                                    value = bodyFatPct,
                                    onValueChange = { bodyFatPct = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                                    label = { Text("Body Fat (%)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(neckCm, { neckCm = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } }, label = { Text("Neck cm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(waistCm, { waistCm = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } }, label = { Text("Waist cm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                    if (sex == BiologicalSex.FEMALE) {
                                        OutlinedTextField(hipCm, { hipCm = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } }, label = { Text("Hip cm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            ReadOnlyRow(
                                "Body fat",
                                if (goals.useManualBodyFat) "Manual • ${fmt1(goals.bodyFatPct)}%" else "Navy formula • ${fmt1(goals.bodyFatPct)}%"
                            )
                            if (!goals.useManualBodyFat) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ReadOnlyField("Neck", "${fmt1(goals.neckCm)} cm", Modifier.weight(1f))
                                    ReadOnlyField("Waist", "${fmt1(goals.waistCm)} cm", Modifier.weight(1f))
                                    if (sex == BiologicalSex.FEMALE) {
                                        ReadOnlyField("Hip", "${fmt1(goals.hipCm)} cm", Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // activity + goal
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ActivityLevel.entries.forEach { lvl ->
                                FilterChip(
                                    selected = activity == lvl,
                                    onClick = { activity = lvl },
                                    enabled = editMode,
                                    label = { Text(lvl.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = c.ctaBackground,
                                        selectedLabelColor = c.ctaContent,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FitnessGoal.entries.forEach { g ->
                                FilterChip(
                                    selected = fitnessGoal == g,
                                    onClick = { fitnessGoal = g },
                                    enabled = editMode,
                                    label = { Text(g.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = c.ctaBackground,
                                        selectedLabelColor = c.ctaContent,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }

                        if (editMode) {
                            OutlinedButton(
                                onClick = { applyCalculatedTargets() },
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recalculate_targets_button")
                            ) {
                                Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Recalculate Calories & Protein")
                            }
                            ToggleRow(
                                title = "Auto-update daily targets from weigh-ins",
                                subtitle = "Adjusts targets whenever a new weight is logged or synced from Health Connect",
                                checked = autoAdjustWeight,
                                onCheckedChange = { autoAdjustWeight = it }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = onOpenOnboardingCalculator) {
                                    Icon(Icons.Rounded.Calculate, contentDescription = null, tint = c.protein, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open full setup wizard", color = c.protein, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        } else {
                            ReadOnlyRow("Auto-update targets from weigh-ins", if (goals.autoAdjustDailyFromWeight) "On" else "Off")
                        }
                    }
                }
            }
            // v1.2: THEME picker card — frosted-glass preview tiles, tap to apply
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "THEME & AMBIANCE",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Tap a theme to apply it instantly. Colour-blind-safe sets keep accents distinguishable; text contrast is re-checked for every preset.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textMuted
                        )
                        AppTheme.entries.forEach { theme ->
                            val active = selectedTheme == theme
                            // per-theme preview swatches (custom row uses the hex fields)
                            val p1 = if (theme == AppTheme.CUSTOM) parseHex(customA1) ?: goals.customAccent else themePreviewAccent(theme).first
                            val p2 = if (theme == AppTheme.CUSTOM) parseHex(customA2) ?: goals.customAccent2 else themePreviewAccent(theme).second
                            val p3 = if (theme == AppTheme.CUSTOM) parseHex(customA3) ?: goals.customAccent3 else themePreviewAccent(theme).third
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (active) c.glassTint else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, if (active) c.water else c.cardBorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        selectedTheme = theme
                                        if (theme == AppTheme.CUSTOM) {
                                            onSetAppTheme(
                                                "CUSTOM",
                                                parseHex(customA1) ?: goals.customAccent,
                                                parseHex(customA2) ?: goals.customAccent2,
                                                parseHex(customA3) ?: goals.customAccent3
                                            )
                                        } else {
                                            onSetAppTheme(theme.name, null, null, null)
                                        }
                                    }
                                    .testTag("theme_option_${theme.name}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // mini frosted-glass preview swatch: the three accents
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        listOf(p1, p2, p3).forEach { colorHex ->
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .background(
                                                        Brush.linearGradient(
                                                            colors = listOf(Color(colorHex).copy(alpha = 0.9f), Color(colorHex).copy(alpha = 0.35f))
                                                        ),
                                                        RoundedCornerShape(5.dp)
                                                    )
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            theme.label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        if (theme.cbSafe) {
                                            Text(
                                                "Okabe-Ito derived accents",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.textMuted
                                            )
                                        }
                                    }
                                    if (active) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Active theme",
                                            tint = c.water,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedTheme == AppTheme.CUSTOM) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = customA1,
                                    onValueChange = { customA1 = it.take(6).filter { ch -> ch.isDigit() || ch in 'a'..'f' || ch in 'A'..'F' }.uppercase() },
                                    label = { Text("Water hex") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = customA2,
                                    onValueChange = { customA2 = it.take(6).filter { ch -> ch.isDigit() || ch in 'a'..'f' || ch in 'A'..'F' }.uppercase() },
                                    label = { Text("Protein hex") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = customA3,
                                    onValueChange = { customA3 = it.take(6).filter { ch -> ch.isDigit() || ch in 'a'..'f' || ch in 'A'..'F' }.uppercase() },
                                    label = { Text("Emerald hex") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Button(
                                onClick = {
                                    onSetAppTheme(
                                        "CUSTOM",
                                        parseHex(customA1) ?: goals.customAccent,
                                        parseHex(customA2) ?: goals.customAccent2,
                                        parseHex(customA3) ?: goals.customAccent3
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = c.ctaBackground, contentColor = c.ctaContent),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Apply custom accents") }
                        }
                    }
                }
            }

            // Google Health Connect Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, if (hcStatus.isConnected) c.emeraldDeep else c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (hcStatus.isConnected) Icons.Rounded.Verified else Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = if (hcStatus.isConnected) c.emerald else c.calories,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Google Health Connect", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                                val statusText = when {
                                    hcStatus.availability == HealthConnectAvailability.UNAVAILABLE -> "Not available on this device"
                                    hcStatus.availability == HealthConnectAvailability.UPDATE_REQUIRED -> "Update required"
                                    hcStatus.allRequiredGranted -> "Connected — read & write active"
                                    hcStatus.isConnected -> "Connected (${hcStatus.grantedPermissions.size} permissions)"
                                    else -> "Ready to connect"
                                }
                                Text(statusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (hcStatus.lastSyncMessage != null) {
                            Text(hcStatus.lastSyncMessage, style = MaterialTheme.typography.labelSmall, color = c.emerald)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onRequestHcPermissions,
                                colors = ButtonDefaults.buttonColors(containerColor = c.ctaBackground, contentColor = c.ctaContent),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.weight(1f).testTag("settings_connect_hc_button")
                            ) { Text(if (hcStatus.allRequiredGranted) "Permissions" else "Connect HC") }
                            OutlinedButton(
                                onClick = onSyncHcNow,
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.weight(1f).testTag("settings_sync_hc_button")
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Now")
                            }
                        }
                        if (hcStatus.availability != HealthConnectAvailability.AVAILABLE) {
                            OutlinedButton(onClick = onOpenHcSettings, modifier = Modifier.fillMaxWidth()) {
                                Text("Open Health Connect Settings")
                            }
                        }
                        // v1.3.0: these two switches apply immediately (no Save needed)
                        ToggleRow("Add workout burn to budget", "Increases daily target by HC active burn", includeBurn) {
                            includeBurn = it
                            onSaveGoals(goals.copy(includeWorkoutBurnInBudget = it))
                        }
                        ToggleRow("Auto-sync logs with Health Connect", "Writes food, water & weight automatically", autoSyncHc) {
                            autoSyncHc = it
                            onSaveGoals(goals.copy(autoSyncHealthConnect = it))
                        }
                    }
                }
            }

            // Daily Nutrition Targets & Display Preferences
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "DAILY TARGETS & PREFERENCES",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(kcal, { kcal = it.filter(Char::isDigit) }, label = { Text("Calories") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(protein, { protein = it.filter(Char::isDigit) }, label = { Text("Protein g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(carbs, { carbs = it.filter(Char::isDigit) }, label = { Text("Carbs g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(fat, { fat = it.filter(Char::isDigit) }, label = { Text("Fat g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(water, { water = it.filter(Char::isDigit) }, label = { Text("Water ml") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(scoopProtein, { scoopProtein = it.filter(Char::isDigit) }, label = { Text("1 scoop P (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(sugar, { sugar = it.filter(Char::isDigit) }, label = { Text("Sugar cap g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(sodium, { sodium = it.filter(Char::isDigit) }, label = { Text("Sodium mg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(targetWeight, { targetWeight = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } }, label = { Text("Goal weight (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())

                        ToggleRow(
                            title = "Show supplement \"left\" counter",
                            subtitle = "Optional inventory tracking across all supplements",
                            checked = showSuppStock,
                            onCheckedChange = { showSuppStock = it }
                        )
                        ToggleRow("Dark matte theme", "GymMane neutral graphite aesthetic", darkTheme) { darkTheme = it }
                        ToggleRow("Metric units (kg / ml)", "Turn off for pounds (lb)", useMetric) { useMetric = it }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "HOME SCREEN MODULES",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        ToggleRow("Top nutrition summary", "Remaining kcal ring, Eaten/Burned & macro bars", showTopSummary) { showTopSummary = it }
                        ToggleRow("7-day progress strip", "Daily completion rings above summary", showWeekStrip) { showWeekStrip = it }
                        ToggleRow("Quick search bar", "\"What did you eat?\" search + custom food button", showQuickSearch) { showQuickSearch = it }
                        ToggleRow("Favourites & Saved meals", "Top two shortcut collection cards", showCollections) { showCollections = it }
                        ToggleRow("Water bottle tracker", "3D animated water hydration card", showWaterCard) { showWaterCard = it }
                        ToggleRow("Protein shaker card", "3D animated protein shaker card", showProteinCard) { showProteinCard = it }
                        ToggleRow("Supplements tracker", "Daily checklist with optional stock count", showSuppsCard) { showSuppsCard = it }
                        ToggleRow("Meal prep batches", "Track cooked batches and log servings", showMealPrepCard) { showMealPrepCard = it }
                        ToggleRow("Meal plans", "One-tap saved meal templates", showMealPlansCard) { showMealPlansCard = it }
                        ToggleRow("Sugar & Sodium detail", "Mini recessed ring dials", showInDetailCard) { showInDetailCard = it }
                        ToggleRow("Protein quality card", "9-axis essential amino acid radar graph", showProteinQualityCard) { showProteinQualityCard = it }
                        ToggleRow("Daily vitamins & minerals", "Personalized RDA from foods & supplements", showVitaminsCard) { showVitaminsCard = it }
                        ToggleRow("Week & bodyweight charts", "Copper and slate-blue area trend charts", showTrendCharts) { showTrendCharts = it }

                        weightSaveError?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.dangerMuted,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        // v1.3.0: body values live in their own Edit → Save flow above, so this
                        // button only persists targets, preferences and the theme — it can no
                        // longer write a stale body weight back or log a weigh-in.
                        Button(
                            onClick = {
                                onSaveGoals(
                                    goals.copy(
                                        dailyKcalGoal = kcal.toIntOrNull() ?: goals.dailyKcalGoal,
                                        proteinGoalG = protein.toIntOrNull() ?: goals.proteinGoalG,
                                        carbsGoalG = carbs.toIntOrNull() ?: goals.carbsGoalG,
                                        fatGoalG = fat.toIntOrNull() ?: goals.fatGoalG,
                                        waterGoalMl = water.toIntOrNull() ?: goals.waterGoalMl,
                                        sugarGoalG = sugar.toIntOrNull() ?: goals.sugarGoalG,
                                        sodiumGoalMg = sodium.toIntOrNull() ?: goals.sodiumGoalMg,
                                        defaultScoopProteinG = parseNumberOrNull(scoopProtein) ?: goals.defaultScoopProteinG,
                                        targetWeightKg = parseNumberOrNull(targetWeight) ?: goals.targetWeightKg,
                                        includeWorkoutBurnInBudget = includeBurn,
                                        autoSyncHealthConnect = autoSyncHc,
                                        darkThemeEnabled = darkTheme,
                                        // v1.2: theme + custom accents now persist through Save too
                                        appTheme = selectedTheme.name,
                                        customAccent = parseHex(customA1) ?: goals.customAccent,
                                        customAccent2 = parseHex(customA2) ?: goals.customAccent2,
                                        customAccent3 = parseHex(customA3) ?: goals.customAccent3,
                                        useMetricUnits = useMetric,
                                        showSupplementStockCounter = showSuppStock,
                                        showTopNutritionSummary = showTopSummary,
                                        showWeekDayStrip = showWeekStrip,
                                        showQuickSearchBar = showQuickSearch,
                                        showQuickCollections = showCollections,
                                        showWaterCard = showWaterCard,
                                        showProteinCard = showProteinCard,
                                        showSupplementsCard = showSuppsCard,
                                        showMealPrepCard = showMealPrepCard,
                                        showMealPlansCard = showMealPlansCard,
                                        showInDetailCards = showInDetailCard,
                                        showProteinQualityCard = showProteinQualityCard,
                                        showVitaminsCard = showVitaminsCard,
                                        showTrendCharts = showTrendCharts
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = c.ctaBackground, contentColor = c.ctaContent),
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("save_goals_button")
                        ) {
                            Text("Save Targets & Preferences", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                }
                    }
            }

            // v1.3.0: backup / restore / import
            item {
                BackupRestoreCard(
                    hcConnected = hcStatus.isConnected,
                    onExportBackup = onExportBackup,
                    onExportWeightCsv = onExportWeightCsv,
                    onExportDiaryCsv = onExportDiaryCsv,
                    onRestoreBackup = onRestoreBackup,
                    onImportWeightCsv = onImportWeightCsv,
                    onImportDiaryCsv = onImportDiaryCsv,
                    onImportHealthConnect = onImportHealthConnect
                )
            }

            // v1.1: App Updates card — checks GitHub for a newer release, downloads the
            // APK in-app and prompts to install, or opens the release page directly.
            item {
                AppUpdateCard()
            }

            // Open Source Credits
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Based on GymMane by InlitX (GPL-3.0) • Nutrition search & barcode workflows inspired by OpenNutriTracker by simonoppowa (GPL-3.0). Online food database and product photos by Open Food Facts (ODbL). Data stays on-device unless synced to Health Connect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AppUpdateCard() {
    val c = TrackBratTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val checker = remember { AppUpdateChecker(context) }
    val currentVersion = remember { BuildConfig.VERSION_NAME }

    var checking by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<AppUpdateChecker.UpdateInfo?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var downloadedFile by remember { mutableStateOf<java.io.File?>(null) }

    // auto-check once when the card first appears
    LaunchedEffect(Unit) {
        if (info == null && !checking && error == null) {
            checking = true
            checker.checkForUpdate(currentVersion).fold(
                onSuccess = { data ->
                    info = data
                    checking = false
                },
                onFailure = { err ->
                    error = err.message ?: "Could not reach GitHub"
                    checking = false
                }
            )
        }
    }

    fun doCheck() {
        checking = true
        error = null
        scope.launch {
            checker.checkForUpdate(currentVersion).fold(
                onSuccess = { data ->
                    info = data
                    checking = false
                },
                onFailure = { err ->
                    error = err.message ?: "Could not reach GitHub"
                    checking = false
                }
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_update_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "APP UPDATES",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "v$currentVersion",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = c.emerald
                )
            }

            when {
                info == null && error == null -> {
                    Text(
                        text = "Check for new versions from the public GitHub releases page.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                error != null -> {
                    Text(
                        text = "Check failed: $error",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.calories
                    )
                }
                info != null -> {
                    val i = info!!
                    if (i.updateAvailable) {
                        Text(
                            text = "New version v${i.latestVersion} available!",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = c.emerald
                        )
                        if (i.releaseNotes.isNotBlank()) {
                            Text(
                                text = i.releaseNotes.take(300),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (i.apkSizeBytes > 0) {
                            Text(
                                text = "APK size: ${"%.1f".format(java.util.Locale.US, i.apkSizeBytes / 1024f / 1024f)} MB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (downloading) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth(),
                                color = c.emerald
                            )
                            Text(
                                text = "Downloading… ${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = "You're up to date (v${i.latestVersion} is the latest).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (!checking) doCheck()
                    },
                    enabled = !checking && !downloading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.ctaBackground,
                        contentColor = c.ctaContent
                    ),
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (checking) "Checking…" else "Check for updates",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }

                val i = info
                if (i != null && i.updateAvailable) {
                    if (downloadedFile != null) {
                        Button(
                            onClick = { checker.installApk(downloadedFile!!) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.emerald,
                                contentColor = Color(0xFF141811) // v1.2.1: near-black on mid-green emerald reads better in every theme
                            ),
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("Install now", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    } else if (!downloading && i.apkUrl != null) {
                        Button(
                            onClick = {
                                downloading = true
                                progress = 0f
                                scope.launch {
                                    checker.downloadApk(i.apkUrl!!) { p -> progress = p }.fold(
                                        onSuccess = { file ->
                                            downloadedFile = file
                                            downloading = false
                                            checker.installApk(file)
                                        },
                                        onFailure = { err ->
                                            downloading = false
                                            error = "Download failed: ${err.message}"
                                        }
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.emerald,
                                contentColor = Color(0xFF141811) // v1.2.1: near-black on mid-green emerald reads better in every theme
                            ),
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("Download & install", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
                if (i != null) {
                    TextButton(
                        onClick = { checker.openReleasePage() },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.testTag("open_release_page_button")
                    ) {
                        Text("Open GitHub", style = MaterialTheme.typography.labelMedium, color = c.water)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

// v1.2 helpers: hex parsing + per-theme preview accent triplets for the picker
private fun parseHex(hex: String): Int? {
    val cleaned = hex.trim().removePrefix("#")
    if (cleaned.length == 6 && cleaned.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }) {
        return ("FF$cleaned").toLong(16).toInt()
    }
    return null
}

private data class AccentTriple(val first: Int, val second: Int, val third: Int)

private fun themePreviewAccent(theme: AppTheme): AccentTriple = when (theme) {
    AppTheme.MATTE -> AccentTriple(0xFF6DA8D2.toInt(), 0xFFD1926A.toInt(), 0xFF93AE76.toInt())
    AppTheme.LIGHT -> AccentTriple(0xFF2E78AD.toInt(), 0xFFB56B3E.toInt(), 0xFF5E7C44.toInt())
    AppTheme.NEON -> AccentTriple(0xFF37D5FF.toInt(), 0xFFFF9F45.toInt(), 0xFF3DFD9B.toInt())
    AppTheme.BLOSSOM -> AccentTriple(0xFF7C9FD8.toInt(), 0xFFE58BB0.toInt(), 0xFF9FD0B0.toInt())
    AppTheme.OCEAN -> AccentTriple(0xFF5AB8E8.toInt(), 0xFFE0A36C.toInt(), 0xFF6FD3C1.toInt())
    AppTheme.FOREST -> AccentTriple(0xFF6FAEC5.toInt(), 0xFFC08D57.toInt(), 0xFF7FA96B.toInt())
    AppTheme.CB_PROTAN -> AccentTriple(0xFF56B4E9.toInt(), 0xFFF5A461.toInt(), 0xFFB7A7D8.toInt())
    AppTheme.CB_DEUTAN -> AccentTriple(0xFF00A0D8.toInt(), 0xFFF0A46B.toInt(), 0xFF9DA7D8.toInt())
    AppTheme.CB_TRITAN -> AccentTriple(0xFF00728F.toInt(), 0xFFB98C69.toInt(), 0xFFC9C9B2.toInt())
    AppTheme.CUSTOM -> AccentTriple(0xFF6DA8D2.toInt(), 0xFFD1926A.toInt(), 0xFF93AE76.toInt())
}


// ---------------------------------------------------------------------------
// v1.3.0: body-profile edit mode helpers
// ---------------------------------------------------------------------------

data class FieldChange(val label: String, val from: String, val to: String)

/** Only the values that differ from the saved profile are reported (and later saved). */
fun bodyProfileChanges(
    goals: UserGoals,
    sex: BiologicalSex,
    age: String,
    heightCm: String,
    weightKg: String,
    neckCm: String,
    waistCm: String,
    hipCm: String,
    useManualBf: Boolean,
    bodyFatPct: String,
    activity: ActivityLevel,
    fitnessGoal: FitnessGoal,
    autoAdjust: Boolean
): List<FieldChange> {
    fun num(s: String) = s.trim().replace(',', '.').toFloatOrNull()
    fun differs(text: String, saved: Float): Boolean {
        val v = num(text) ?: return false
        return kotlin.math.abs(v - saved) >= 0.05f
    }
    fun f1(v: Float) = "%.1f".format(java.util.Locale.US, v)
    fun onOff(b: Boolean) = if (b) "On" else "Off"
    val out = mutableListOf<FieldChange>()
    if (sex.name != goals.sex) out += FieldChange("Sex", BiologicalSex.fromName(goals.sex).label, sex.label)
    val ageValue = age.toIntOrNull()
    if (ageValue != null && ageValue != goals.age) out += FieldChange("Age", "${goals.age}", "$ageValue")
    if (differs(heightCm, goals.heightCm)) out += FieldChange("Height", "${f1(goals.heightCm)} cm", "${f1(num(heightCm) ?: goals.heightCm)} cm")
    if (differs(weightKg, goals.weightKg)) out += FieldChange("Weight", "${f1(goals.weightKg)} kg", "${f1(num(weightKg) ?: goals.weightKg)} kg")
    if (differs(neckCm, goals.neckCm)) out += FieldChange("Neck", "${f1(goals.neckCm)} cm", "${f1(num(neckCm) ?: goals.neckCm)} cm")
    if (differs(waistCm, goals.waistCm)) out += FieldChange("Waist", "${f1(goals.waistCm)} cm", "${f1(num(waistCm) ?: goals.waistCm)} cm")
    if (sex == BiologicalSex.FEMALE && differs(hipCm, goals.hipCm)) out += FieldChange("Hip", "${f1(goals.hipCm)} cm", "${f1(num(hipCm) ?: goals.hipCm)} cm")
    val manualChanged = useManualBf != goals.useManualBodyFat
    val bfChanged = useManualBf && differs(bodyFatPct, goals.bodyFatPct)
    if (manualChanged || bfChanged) {
        out += FieldChange(
            "Body fat",
            if (goals.useManualBodyFat) "Manual ${f1(goals.bodyFatPct)}%" else "Navy formula",
            if (!useManualBf) "Navy formula" else "Manual ${f1(num(bodyFatPct) ?: goals.bodyFatPct)}%"
        )
    }
    if (activity.name != goals.activityLevel) out += FieldChange("Activity", ActivityLevel.fromName(goals.activityLevel).label, activity.label)
    if (fitnessGoal.name != goals.fitnessGoal) out += FieldChange("Goal", FitnessGoal.fromName(goals.fitnessGoal).label, fitnessGoal.label)
    if (autoAdjust != goals.autoAdjustDailyFromWeight) out += FieldChange("Auto-update targets", onOff(goals.autoAdjustDailyFromWeight), onOff(autoAdjust))
    return out
}

/** Compact glass pill button (Edit / Cancel / Save) used by the body profile card. */
@Composable
fun GlassPillButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true
) {
    val c = TrackBratTokens.colors
    val container = if (filled) c.ctaBackground else c.glassTint
    val content = if (filled) c.ctaContent else MaterialTheme.colorScheme.onSurface
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = container.copy(alpha = if (enabled) 1f else 0.45f),
        border = BorderStroke(1.dp, if (filled) Color.Transparent else c.cardBorder),
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = content, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = content
            )
        }
    }
}

/** Read-only value tile shown while the body profile is not being edited. */
@Composable
private fun ReadOnlyField(label: String, value: String, modifier: Modifier = Modifier) {
    val c = TrackBratTokens.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, c.cardBorderSubtle),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ReadOnlyRow(title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
