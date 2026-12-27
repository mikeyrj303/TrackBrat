package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActivityLevel
import com.example.data.model.BiologicalSex
import com.example.data.model.BodyMetricsCalculator
import com.example.data.model.FitnessGoal
import com.example.data.prefs.UserGoals
import com.example.ui.theme.TrackBratTokens

/**
 * First-start setup menu that computes Body Fat % (US Navy formula or manual),
 * daily kcal (Katch-McArdle / Mifflin-St Jeor), protein, carbs, fat, and water.
 * All values remain editable in Settings and auto-update daily from logged weights.
 */
@Composable
fun OnboardingScreen(
    existingGoals: UserGoals,
    onComplete: (profileGoals: UserGoals, initialWeightKg: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors

    // v1.2.1 fix: locale-proof round-trip — format with Locale.US (a comma-locale
    // prefill "84,0" previously failed toFloatOrNull and silently fell back to the
    // DEFAULT 84f, so onboarding edits looked like they never saved) + keep the
    // height fraction instead of truncating to Int.
    fun parseNum(s: String): Float? = s.trim().replace(',', '.').toFloatOrNull()
    fun f1(v: Float): String = "%.1f".format(java.util.Locale.US, v)

    var sex by remember { mutableStateOf(BiologicalSex.fromName(existingGoals.sex)) }
    var ageText by remember { mutableStateOf(existingGoals.age.toString()) }
    var heightText by remember { mutableStateOf(f1(existingGoals.heightCm)) }
    var weightText by remember { mutableStateOf(f1(existingGoals.weightKg)) }
    var neckText by remember { mutableStateOf(f1(existingGoals.neckCm)) }
    var waistText by remember { mutableStateOf(f1(existingGoals.waistCm)) }
    var hipText by remember { mutableStateOf(f1(existingGoals.hipCm)) }
    var useManualBf by remember { mutableStateOf(existingGoals.useManualBodyFat) }
    var manualBfText by remember { mutableStateOf(f1(existingGoals.bodyFatPct)) }
    var activity by remember { mutableStateOf(ActivityLevel.fromName(existingGoals.activityLevel)) }
    var goal by remember { mutableStateOf(FitnessGoal.fromName(existingGoals.fitnessGoal)) }
    var autoAdjust by remember { mutableStateOf(existingGoals.autoAdjustDailyFromWeight) }

    // v1.2.1: fall back to the USER'S stored value, not a hard-coded default
    val age = ageText.toIntOrNull() ?: existingGoals.age
    val heightCm = parseNum(heightText) ?: existingGoals.heightCm
    val weightKg = parseNum(weightText) ?: existingGoals.weightKg
    val neckCm = parseNum(neckText) ?: existingGoals.neckCm
    val waistCm = parseNum(waistText) ?: existingGoals.waistCm
    val hipCm = parseNum(hipText) ?: existingGoals.hipCm

    val navyBf = BodyMetricsCalculator.calculateNavyBodyFatPct(sex, heightCm, neckCm, waistCm, hipCm)
    val effectiveBf = if (useManualBf) parseNum(manualBfText) else navyBf

    val calculated = BodyMetricsCalculator.calculateTargets(
        sex = sex,
        age = age,
        heightCm = heightCm,
        weightKg = weightKg,
        bodyFatPct = effectiveBf,
        activityLevel = activity,
        goal = goal
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "TRACKBRAT SETUP",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Calculate your targets",
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "We calculate your body fat %, daily calories, and protein from your measurements. Everything stays editable in Settings and updates automatically as your weight changes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Calculated Target Summary Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${calculated.targetKcal}",
                                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "kcal / day  •  TDEE ${calculated.tdeeKcal}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = c.cardElevated,
                                border = BorderStroke(1.dp, c.cardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = "${"%.1f".format(calculated.bodyFatPct)}% BF",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.protein
                                    )
                                    Text(
                                        text = "LBM ${"%.1f".format(calculated.leanBodyMassKg)} kg",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PreviewMacroChip("Protein", "${calculated.proteinG}g", c.protein, Modifier.weight(1f))
                            PreviewMacroChip("Carbs", "${calculated.carbsG}g", c.carbs, Modifier.weight(1f))
                            PreviewMacroChip("Fat", "${calculated.fatG}g", c.fat, Modifier.weight(1f))
                            PreviewMacroChip("Water", "${"%.1f".format(calculated.waterMl / 1000f)}L", c.water, Modifier.weight(1f))
                        }

                        Text(
                            text = "Formula: ${calculated.formulaUsed}  •  BMR ${calculated.bmrKcal} kcal",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textMuted
                        )
                    }
                }
            }

            // Basic Metrics Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "BODY METRICS",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BiologicalSex.entries.forEach { s ->
                                FilterChip(
                                    selected = sex == s,
                                    onClick = { sex = s },
                                    label = { Text(s.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = c.ctaBackground,
                                        selectedLabelColor = c.ctaContent
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CalcTextField(ageText, { ageText = it.filter(Char::isDigit) }, "Age", KeyboardType.Number, Modifier.weight(1f))
                            CalcTextField(heightText, { heightText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } }, "Height (cm)", KeyboardType.Decimal, Modifier.weight(1f))
                            CalcTextField(weightText, { weightText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } }, "Weight (kg)", KeyboardType.Decimal, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Body Fat % Calculator Card (US Navy or Manual)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "BODY FAT %",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (useManualBf) "Direct entry" else "US Navy circumference estimate",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textMuted
                                )
                            }
                            FilterChip(
                                selected = useManualBf,
                                onClick = { useManualBf = !useManualBf },
                                label = { Text(if (useManualBf) "Manual" else "Use Manual") }
                            )
                        }

                        if (useManualBf) {
                            CalcTextField(
                                value = manualBfText,
                                onValueChange = { manualBfText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                                label = "Body Fat (%)",
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CalcTextField(neckText, { neckText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } }, "Neck (cm)", KeyboardType.Decimal, Modifier.weight(1f))
                                CalcTextField(waistText, { waistText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } }, "Waist (cm)", KeyboardType.Decimal, Modifier.weight(1f))
                                if (sex == BiologicalSex.FEMALE) {
                                    CalcTextField(hipText, { hipText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } }, "Hip (cm)", KeyboardType.Decimal, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Activity & Goal Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "ACTIVITY & GOAL",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ActivityLevel.entries.forEach { lvl ->
                                FilterChip(
                                    selected = activity == lvl,
                                    onClick = { activity = lvl },
                                    label = { Text(lvl.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = c.ctaBackground,
                                        selectedLabelColor = c.ctaContent
                                    )
                                )
                            }
                        }
                        Text(
                            text = activity.shortDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textMuted
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FitnessGoal.entries.forEach { g ->
                                FilterChip(
                                    selected = goal == g,
                                    onClick = { goal = g },
                                    label = { Text(g.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = c.proteinContainer,
                                        selectedLabelColor = c.protein
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    "Auto-update daily from weight",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    "Recalculates calories & protein every time a new weight is logged or synced",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textMuted
                                )
                            }
                            Switch(checked = autoAdjust, onCheckedChange = { autoAdjust = it })
                        }
                    }
                }
            }
        }

        // Fixed bottom white pill CTA (GymMane signature!)
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = {
                    val updated = existingGoals.copy(
                        sex = sex.name,
                        age = age.coerceIn(13, 100),
                        heightCm = heightCm.coerceIn(110f, 240f),
                        weightKg = weightKg.coerceIn(30f, 300f),
                        neckCm = neckCm,
                        waistCm = waistCm,
                        hipCm = hipCm,
                        bodyFatPct = calculated.bodyFatPct,
                        useManualBodyFat = useManualBf,
                        activityLevel = activity.name,
                        fitnessGoal = goal.name,
                        proteinPerKgLbm = goal.defaultProteinPerKgLbm,
                        autoAdjustDailyFromWeight = autoAdjust
                    )
                    onComplete(updated, weightKg.coerceIn(30f, 300f))
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.ctaBackground,
                    contentColor = c.ctaContent
                ),
                shape = RoundedCornerShape(99.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .height(54.dp)
                    .testTag("onboarding_start_button")
            ) {
                Text(
                    text = "Start Tracking",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun PreviewMacroChip(
    label: String,
    value: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tint)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CalcTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = TrackBratTokens.colors.ctaBackground,
            unfocusedBorderColor = TrackBratTokens.colors.cardBorder
        ),
        modifier = modifier
    )
}
