package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.DateOrder
import com.example.data.backup.RestoreSelection
import com.example.ui.components.GlassActionButton
import com.example.ui.components.StainedGlassDialog
import com.example.ui.theme.TrackBratTokens

/**
 * v1.3.0 Settings card: export everything, restore from a backup, and import data that
 * other apps produced (CSV sheets or Health Connect records).
 */
@Composable
fun BackupRestoreCard(
    hcConnected: Boolean,
    onExportBackup: () -> Unit,
    onExportWeightCsv: () -> Unit,
    onExportDiaryCsv: () -> Unit,
    onRestoreBackup: () -> Unit,
    onImportWeightCsv: () -> Unit,
    onImportDiaryCsv: () -> Unit,
    onImportHealthConnect: () -> Unit
) {
    val c = TrackBratTokens.colors
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("backup_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "BACKUP, RESTORE & IMPORT",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Backups hold your profile, targets, food diary, drinks, weigh-ins, supplements, meal plans and settings in one file.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textMuted
            )

            SectionLabel("Export")
            BackupActionRow(
                icon = Icons.Rounded.SaveAlt,
                title = "Backup everything (.json)",
                subtitle = "One file with all your data — restore it on any device",
                onClick = onExportBackup,
                testTag = "export_backup_button"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackupActionChip("Weight log (.csv)", Icons.Rounded.FileDownload, onExportWeightCsv, Modifier.weight(1f))
                BackupActionChip("Food diary (.csv)", Icons.Rounded.FileDownload, onExportDiaryCsv, Modifier.weight(1f))
            }

            SectionLabel("Restore")
            BackupActionRow(
                icon = Icons.Rounded.FileUpload,
                title = "Restore from backup",
                subtitle = "Choose what to bring back; merge with existing data or replace it",
                onClick = onRestoreBackup,
                testTag = "restore_backup_button"
            )

            SectionLabel("Import from other apps")
            BackupActionRow(
                icon = Icons.Rounded.GridView,
                title = "Weight history (.csv)",
                subtitle = "MyFitnessPal, Cronometer, Libra, Withings, Renpho exports — date + weight columns",
                onClick = onImportWeightCsv,
                testTag = "import_weight_csv_button"
            )
            BackupActionRow(
                icon = Icons.Rounded.GridView,
                title = "Food diary (.csv)",
                subtitle = "Meal exports with date, food name and calories or macros",
                onClick = onImportDiaryCsv,
                testTag = "import_diary_csv_button"
            )
            BackupActionRow(
                icon = Icons.Rounded.HealthAndSafety,
                title = "Health Connect records",
                subtitle = if (hcConnected) "Nutrition, hydration and weigh-ins any app stored in Health Connect"
                else "Connect Health Connect above to pull records from other apps",
                onClick = onImportHealthConnect,
                enabled = hcConnected,
                testTag = "import_health_connect_button"
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun BackupActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    testTag: String
) {
    val c = TrackBratTokens.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, c.cardBorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) c.water else c.textMuted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (enabled) MaterialTheme.colorScheme.onBackground else c.textMuted
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BackupActionChip(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, c.cardBorderSubtle),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = c.water, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
        }
    }
}

// ---------------------------------------------------------------------------
// dialogs
// ---------------------------------------------------------------------------

@Composable
private fun CheckRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    val c = TrackBratTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onToggle(!checked) }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (checked) c.emerald else c.textMuted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ChoiceRow(
    title: String,
    options: List<Pair<String, () -> Unit>>,
    selectedIndex: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEachIndexed { i, (label, onSelect) ->
                FilterChip(
                    selected = i == selectedIndex,
                    onClick = onSelect,
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = TrackBratTokens.colors.ctaBackground,
                        selectedLabelColor = TrackBratTokens.colors.ctaContent
                    )
                )
            }
        }
    }
}

/** Restore: pick sections and merge-vs-replace. */
@Composable
fun RestoreOptionsDialog(
    onDismiss: () -> Unit,
    onConfirm: (RestoreSelection) -> Unit
) {
    var goals by remember { mutableStateOf(true) }
    var diary by remember { mutableStateOf(true) }
    var hydration by remember { mutableStateOf(true) }
    var weights by remember { mutableStateOf(true) }
    var supplements by remember { mutableStateOf(true) }
    var meals by remember { mutableStateOf(true) }
    var workouts by remember { mutableStateOf(true) }
    var replace by remember { mutableStateOf(false) }

    StainedGlassDialog(onDismissRequest = onDismiss, title = "Restore backup") {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
            Text(
                "Choose what to restore. Existing entries are kept unless you choose \"Replace\".",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            CheckRow("Profile & settings", goals) { goals = it }
            CheckRow("Food diary", diary) { diary = it }
            CheckRow("Water & protein shakes", hydration) { hydration = it }
            CheckRow("Weigh-ins", weights) { weights = it }
            CheckRow("Supplements & their logs", supplements) { supplements = it }
            CheckRow("Meal plans & meal prep", meals) { meals = it }
            CheckRow("Workouts", workouts) { workouts = it }
            ChoiceRow(
                title = "Existing data",
                options = listOf("Merge" to { replace = false }, "Replace" to { replace = true }),
                selectedIndex = if (replace) 1 else 0
            )
            if (replace) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TrackBratTokens.colors.calories.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, TrackBratTokens.colors.calories.copy(alpha = 0.35f))
                ) {
                    Text(
                        "Replace deletes the selected sections on this device first. This cannot be undone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassActionButton("Cancel", onDismiss, Modifier.weight(1f))
                GlassActionButton("Restore", {
                    onConfirm(
                        RestoreSelection(
                            goals = goals, diary = diary, hydration = hydration, weights = weights,
                            supplements = supplements, meals = meals, workouts = workouts, replaceExisting = replace
                        )
                    )
                    onDismiss()
                }, Modifier.weight(1f), filled = true)
            }
        }
    }
}

/** Weight CSV: date order + unit handling. */
@Composable
fun WeightCsvOptionsDialog(
    onDismiss: () -> Unit,
    onConfirm: (DateOrder, Boolean?) -> Unit
) {
    var order by remember { mutableStateOf(DateOrder.AUTO) }
    var unit by remember { mutableStateOf(0) } // 0 auto, 1 kg, 2 lb
    StainedGlassDialog(onDismissRequest = onDismiss, title = "Import weight history") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Pick the CSV or spreadsheet export. The date and weight columns are detected automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ChoiceRow(
                title = "Dates like 05/03/2026",
                options = listOf(
                    "Auto" to { order = DateOrder.AUTO },
                    "Month first" to { order = DateOrder.MONTH_FIRST },
                    "Day first" to { order = DateOrder.DAY_FIRST }
                ),
                selectedIndex = order.ordinal
            )
            ChoiceRow(
                title = "Weight unit",
                options = listOf("Auto" to { unit = 0 }, "Kilograms" to { unit = 1 }, "Pounds" to { unit = 2 }),
                selectedIndex = unit
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassActionButton("Cancel", onDismiss, Modifier.weight(1f))
                GlassActionButton("Choose file", {
                    onConfirm(order, when (unit) { 1 -> false; 2 -> true; else -> null })
                    onDismiss()
                }, Modifier.weight(1f), filled = true)
            }
        }
    }
}

/** Food diary CSV: date order + a brand label for the imported rows. */
@Composable
fun DiaryCsvOptionsDialog(
    onDismiss: () -> Unit,
    onConfirm: (DateOrder, String) -> Unit
) {
    var order by remember { mutableStateOf(DateOrder.AUTO) }
    var source by remember { mutableStateOf("CSV import") }
    StainedGlassDialog(onDismissRequest = onDismiss, title = "Import food diary") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Date and food-name columns are required; calories and macros are used when present.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ChoiceRow(
                title = "Dates like 05/03/2026",
                options = listOf(
                    "Auto" to { order = DateOrder.AUTO },
                    "Month first" to { order = DateOrder.MONTH_FIRST },
                    "Day first" to { order = DateOrder.DAY_FIRST }
                ),
                selectedIndex = order.ordinal
            )
            androidx.compose.material3.OutlinedTextField(
                value = source,
                onValueChange = { source = it },
                label = { Text("Label shown on imported rows") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassActionButton("Cancel", onDismiss, Modifier.weight(1f))
                GlassActionButton("Choose file", {
                    onConfirm(order, source.ifBlank { "CSV import" })
                    onDismiss()
                }, Modifier.weight(1f), filled = true)
            }
        }
    }
}

/** Health Connect import: how far back to read. */
@Composable
fun HealthConnectImportDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int?) -> Unit
) {
    var range by remember { mutableStateOf(1) } // 0 = 30d, 1 = 90d, 2 = 1y, 3 = all
    StainedGlassDialog(onDismissRequest = onDismiss, title = "Import from Health Connect") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Reads nutrition, hydration and weigh-in records stored by any app (scales, other trackers). Anything already in your log is skipped.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ChoiceRow(
                title = "Time range",
                options = listOf(
                    "30 days" to { range = 0 },
                    "90 days" to { range = 1 },
                    "1 year" to { range = 2 },
                    "All" to { range = 3 }
                ),
                selectedIndex = range
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassActionButton("Cancel", onDismiss, Modifier.weight(1f))
                GlassActionButton("Import", {
                    onConfirm(when (range) { 0 -> 30; 1 -> 90; 2 -> 365; else -> null })
                    onDismiss()
                }, Modifier.weight(1f), filled = true)
            }
        }
    }
}
