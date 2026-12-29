package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.WeightLogEntity
import com.example.data.prefs.UserGoals
import com.example.ui.DaySummary
import com.example.ui.components.GlassActionButton
import com.example.ui.theme.TrackBratTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Which history the fullscreen sheet shows. */
enum class HistoryMetric { WEIGHT, CALORIES }

/** The six shortcuts: windows counted back from today. [days] null = everything. */
enum class HistoryRange(val days: Int?, val short: String, val label: String) {
    WEEK(7, "1W", "Last week"),
    MONTH(30, "1M", "Last month"),
    THREE_MONTHS(90, "3M", "Last 3 months"),
    SIX_MONTHS(180, "6M", "Last 6 months"),
    YEAR(365, "1Y", "Last year"),
    ALL(null, "Max", "All time");

    fun start(today: LocalDate, firstDay: LocalDate?): LocalDate {
        // finite ranges always span their full window (empty space is informative);
        // "all time" starts on the first day anything was logged
        val d = days ?: return minOf(firstDay ?: today, today)
        return today.minusDays((d - 1).toLong())
    }
}

/**
 * v1.3.0 near-fullscreen history popup shared by the BODYWEIGHT and THIS WEEK cards.
 * The close button and range shortcuts stay pinned; only the log list below the chart
 * scrolls. Every edit or delete asks for confirmation first.
 */
@Composable
fun HistoryFullscreenSheet(
    metric: HistoryMetric,
    weightLogs: List<WeightLogEntity>,
    daySummaries: List<DaySummary>,
    goals: UserGoals,
    onDismiss: () -> Unit,
    onEditWeight: (WeightLogEntity, Float) -> Unit,
    onDeleteWeight: (WeightLogEntity) -> Unit,
    onLogWeight: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onDeleteDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    val today = remember { LocalDate.now() }
    var range by rememberSaveable(metric) { mutableStateOf(if (metric == HistoryMetric.WEIGHT) HistoryRange.MONTH.name else HistoryRange.WEEK.name) }
    val activeRange = HistoryRange.entries.firstOrNull { it.name == range } ?: HistoryRange.MONTH
    val firstDay = remember(weightLogs, daySummaries) {
        val weightFirst = weightLogs.minOfOrNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() ?: today }
        val dayFirst = daySummaries.firstOrNull()?.let { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
        listOfNotNull(weightFirst, dayFirst).minOrNull()
    }
    val windowStart = activeRange.start(today, firstDay)
    val windowEnd = today

    var editing by remember { mutableStateOf<WeightLogEntity?>(null) }
    var deletingWeight by remember { mutableStateOf<WeightLogEntity?>(null) }
    var deletingDay by remember { mutableStateOf<LocalDate?>(null) }

    val useMetric = goals.useMetricUnits
    val unit = if (useMetric) "kg" else "lb"
    fun fmtKg(kg: Float) = if (useMetric) kg else kg * 2.20462f

    val weightsAscending = remember(weightLogs) {
        weightLogs.filter { runCatching { LocalDate.parse(it.dateIso) }.isSuccess }
            .sortedWith(compareBy({ it.dateIso }, { it.timestamp }))
    }
    val weightPoints = remember(weightsAscending, useMetric) {
        weightsAscending.map { runCatching { LocalDate.parse(it.dateIso) }.getOrDefault(today) to fmtKg(it.weightKg) }
    }
    val dayPoints = remember(daySummaries) {
        daySummaries.map { runCatching { LocalDate.parse(it.dateIso) }.getOrDefault(today) to it.kcal }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // frosted-glass ambience: tinted wash + top specular edge
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(c.glassTint, Color.Transparent, Color.Transparent)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        (if (metric == HistoryMetric.WEIGHT) c.weightBlue else c.protein).copy(alpha = 0.10f),
                                        Color.Transparent
                                    ),
                                    center = Offset.Zero,
                                    radius = 900f
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, c.glassHighlight, Color.Transparent)
                                )
                            )
                    )

                    Column(modifier = Modifier.fillMaxSize()) {
                        // ---- pinned header: close button (top-left) + title ----
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 16.dp, top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = c.cardElevated,
                                border = BorderStroke(1.dp, c.cardBorder),
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .testTag("history_close_button")
                                    .clickable(onClick = onDismiss)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (metric == HistoryMetric.WEIGHT) "Body weight" else "Calories",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = activeRange.label + if (metric == HistoryMetric.WEIGHT) " • $unit" else " • kcal / day",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (metric == HistoryMetric.WEIGHT) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = c.ctaBackground,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .testTag("history_log_weight_button")
                                        .clickable(onClick = onLogWeight)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = c.ctaContent, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Log", style = MaterialTheme.typography.labelLarge, color = c.ctaContent)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // ---- pinned range shortcuts ----
                        // intrinsic widths (equal weights squeezed "Max" onto two lines on 360 dp screens)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            HistoryRange.entries.forEach { r ->
                                FilterChip(
                                    selected = r == activeRange,
                                    onClick = { range = r.name },
                                    label = { Text(r.short, maxLines = 1, softWrap = false) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        selectedContainerColor = c.ctaBackground,
                                        selectedLabelColor = c.ctaContent
                                    ),
                                    modifier = Modifier.testTag("history_range_${r.short}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // ---- pinned chart ----
                        val chartPoints = if (metric == HistoryMetric.WEIGHT) weightPoints else dayPoints
                        val accent = if (metric == HistoryMetric.WEIGHT) c.weightBlue else c.protein
                        val goalValue = if (metric == HistoryMetric.WEIGHT) {
                            fmtKg(goals.targetWeightKg).takeIf { goals.targetWeightKg > 0f }
                        } else {
                            goals.dailyKcalGoal.toFloat()
                        }
                        AnimatedHistoryChart(
                            points = chartPoints,
                            windowStart = windowStart,
                            windowEnd = windowEnd,
                            lineColor = accent,
                            goalLine = goalValue,
                            goalLabel = if (metric == HistoryMetric.WEIGHT) "goal $unit" else "target kcal",
                            formatValue = { if (metric == HistoryMetric.WEIGHT) "%.1f".format(Locale.US, it) else it.roundToInt().toString() },
                            emptyText = if (metric == HistoryMetric.WEIGHT) "No weigh-ins in this range" else "Nothing logged in this range",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .height(230.dp)
                        )

                        // ---- pinned summary line ----
                        val visibleWeights = weightsAscending.filter {
                            val d = runCatching { LocalDate.parse(it.dateIso) }.getOrDefault(today)
                            !d.isBefore(windowStart) && !d.isAfter(windowEnd)
                        }
                        val visibleDays = daySummaries.filter {
                            val d = runCatching { LocalDate.parse(it.dateIso) }.getOrDefault(today)
                            !d.isBefore(windowStart) && !d.isAfter(windowEnd)
                        }
                        val summaryText = if (metric == HistoryMetric.WEIGHT) {
                            val first = visibleWeights.firstOrNull()
                            val last = visibleWeights.lastOrNull()
                            if (first != null && last != null) {
                                val change = fmtKg(last.weightKg) - fmtKg(first.weightKg)
                                val sign = if (change >= 0f) "+" else "−"
                                "Latest ${"%.1f".format(Locale.US, fmtKg(last.weightKg))} $unit • $sign${"%.1f".format(Locale.US, abs(change))} $unit over ${visibleWeights.size} weigh-in(s)"
                            } else {
                                "Latest: —"
                            }
                        } else {
                            val logged = visibleDays.filter { it.kcal > 0f }
                            val avg = if (logged.isNotEmpty()) logged.map { it.kcal }.average() else 0.0
                            val onTarget = logged.count { it.kcal >= goals.dailyKcalGoal * 0.85f && it.kcal <= goals.dailyKcalGoal * 1.1f }
                            "${logged.size} logged day(s) • avg ${avg.roundToInt()} kcal • $onTarget on target"
                        }
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        HorizontalRule()

                        // ---- scrolling log list ----
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("history_log_list"),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (metric == HistoryMetric.WEIGHT) {
                                if (visibleWeights.isEmpty()) {
                                    item { EmptyRow("Weigh-ins you log or sync will appear here.") }
                                }
                                items(visibleWeights.asReversed(), key = { "w_${it.id}" }) { w ->
                                    WeightLogRow(
                                        entry = w,
                                        valueText = "%.1f".format(Locale.US, fmtKg(w.weightKg)),
                                        unit = unit,
                                        onEdit = { editing = w },
                                        onDelete = { deletingWeight = w }
                                    )
                                }
                            } else {
                                val loggedDays = visibleDays.filter { it.kcal > 0f || it.waterMl > 0 }.asReversed()
                                if (loggedDays.isEmpty()) {
                                    item { EmptyRow("Days with food or drinks will appear here.") }
                                }
                                items(loggedDays, key = { "d_${it.dateIso}" }) { day ->
                                    DayLogRow(
                                        day = day,
                                        onEdit = { onOpenDay(runCatching { LocalDate.parse(day.dateIso) }.getOrDefault(today)) },
                                        onDelete = { deletingDay = runCatching { LocalDate.parse(day.dateIso) }.getOrDefault(today) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ---- confirmation / edit dialogs (warnings before anything changes) ----
    editing?.let { entry ->
        val value = fmtKg(entry.weightKg)
        var text by remember(entry.id) { mutableStateOf("%.1f".format(Locale.US, value)) }
        var error by remember(entry.id) { mutableStateOf(false) }
        GlassConfirmDialog(
            title = "Edit weigh-in",
            onDismiss = { editing = null },
            confirmLabel = "Save changes",
            onConfirm = {
                val v = text.replace(',', '.').toFloatOrNull()
                if (v != null && v > 15f) {
                    onEditWeight(entry, if (useMetric) v else v / 2.20462f)
                    editing = null
                } else {
                    error = true
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${longDate(entry.dateIso)} • this replaces the value for that day.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                        error = false
                    },
                    label = { Text("Weight ($unit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = error,
                    supportingText = if (error) {
                        { Text("Enter a number greater than 15") }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                WarningNote("Editing a weigh-in also updates your Settings profile weight and, if enabled, your daily calorie & protein targets.")
            }
        }
    }

    deletingWeight?.let { entry ->
        GlassConfirmDialog(
            title = "Delete this weigh-in?",
            onDismiss = { deletingWeight = null },
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                onDeleteWeight(entry)
                deletingWeight = null
            }
        ) {
            Text(
                text = "${longDate(entry.dateIso)} • ${"%.1f".format(Locale.US, fmtKg(entry.weightKg))} $unit will be removed from your history and cannot be recovered.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    deletingDay?.let { day ->
        GlassConfirmDialog(
            title = "Clear this day?",
            onDismiss = { deletingDay = null },
            confirmLabel = "Clear day",
            destructive = true,
            onConfirm = {
                onDeleteDay(day)
                deletingDay = null
            }
        ) {
            Text(
                text = "Every food, drink and shake logged on ${day.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy"))} will be deleted. This cannot be undone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun HorizontalRule() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(TrackBratTokens.colors.cardBorderSubtle)
    )
}

@Composable
private fun EmptyRow(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 16.dp)
    )
}

@Composable
private fun WarningNote(text: String) {
    val c = TrackBratTokens.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = c.calories.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, c.calories.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

/** Glass-styled confirm dialog used for every edit/delete in the history sheet. */
@Composable
fun GlassConfirmDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    destructive: Boolean = false,
    content: @Composable () -> Unit
) {
    val c = TrackBratTokens.colors
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, c.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(c.glassTint, Color.Transparent)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    content()
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassActionButton("Cancel", onDismiss, Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (destructive) c.dangerMuted else c.ctaBackground,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(onClick = onConfirm)
                                .testTag("confirm_dialog_confirm")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = confirmLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (destructive) Color(0xFF1C0E10) else c.ctaContent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightLogRow(
    entry: WeightLogEntity,
    valueText: String,
    unit: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val c = TrackBratTokens.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = c.cardElevated,
        border = BorderStroke(1.dp, c.cardBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = longDate(entry.dateIso),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (entry.source == "HEALTH_CONNECT") "Synced from Health Connect" else "Manual entry",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.weightBlue
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            IconAction(Icons.Rounded.Edit, "Edit weigh-in", MaterialTheme.colorScheme.onSurfaceVariant, onEdit)
            IconAction(Icons.Rounded.DeleteOutline, "Delete weigh-in", c.dangerMuted, onDelete)
        }
    }
}

@Composable
private fun DayLogRow(
    day: DaySummary,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val c = TrackBratTokens.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = c.cardElevated,
        border = BorderStroke(1.dp, c.cardBorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEdit)
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = longDate(day.dateIso),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${day.proteinG.roundToInt()} g protein • ${day.waterMl / 1000.0} L water".replace(".0 L", " L"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${day.kcal.roundToInt()} kcal",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.protein
            )
            Spacer(modifier = Modifier.width(6.dp))
            IconAction(Icons.Rounded.Edit, "Edit this day in the diary", MaterialTheme.colorScheme.onSurfaceVariant, onEdit)
            IconAction(Icons.Rounded.DeleteOutline, "Clear this day", c.dangerMuted, onDelete)
        }
    }
}

@Composable
private fun IconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}

private fun longDate(iso: String): String = runCatching {
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH))
}.getOrDefault(iso)

private class Window(val start: Float, val end: Float, val dataLo: Float, val dataHi: Float) {
    /** padded drawing range derived from the data range */
    val lo: Float get() = dataLo - (dataHi - dataLo).coerceAtLeast(if (dataHi > 100f) 400f else 1.5f) * 0.25f
    val hi: Float get() = dataHi + (dataHi - dataLo).coerceAtLeast(if (dataHi > 100f) 400f else 1.5f) * 0.2f
}

/**
 * Line chart that glides between time windows: the visible date range and the value
 * scale are both interpolated, so switching 1W → 1Y zooms out smoothly instead of
 * redrawing a different chart.
 */
@Composable
fun AnimatedHistoryChart(
    points: List<Pair<LocalDate, Float>>,
    windowStart: LocalDate,
    windowEnd: LocalDate,
    lineColor: Color,
    goalLine: Float?,
    goalLabel: String?,
    formatValue: (Float) -> String,
    emptyText: String,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val highlightColor = MaterialTheme.colorScheme.onBackground
    val ruleColor = MaterialTheme.colorScheme.outline
    val markerCore = MaterialTheme.colorScheme.surface
    val axisStyle = TextStyle(color = labelColor, fontSize = 10.sp)

    fun windowFor(start: LocalDate, end: LocalDate): Window {
        val s = start.toEpochDay().toFloat()
        val e = maxOf(end.toEpochDay().toFloat(), s + 1f)
        val inside = points.filter { it.first.toEpochDay() in start.toEpochDay()..end.toEpochDay() }.map { it.second }
        val values = if (goalLine != null) inside + goalLine else inside
        return Window(s, e, values.minOrNull() ?: 0f, values.maxOrNull() ?: 1f)
    }

    val target = remember(points, windowStart, windowEnd, goalLine) { windowFor(windowStart, windowEnd) }
    var previous by remember { mutableStateOf(target) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(target) {
        if (progress.value < 1f) {
            // still gliding: continue from wherever the window currently is
            previous = currentWindow(previous, target, progress.value)
        } else {
            previous = target
        }
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing))
    }

    val animated = if (progress.value >= 1f) target else currentWindow(previous, target, progress.value)
    val settled = progress.value >= 1f

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padStart = 38.dp.toPx()
        val padEnd = if (goalLabel != null) 50.dp.toPx() else 10.dp.toPx()
        val padTop = 18.dp.toPx()
        val padBottom = 18.dp.toPx()
        val plotW = (w - padStart - padEnd).coerceAtLeast(40f)
        val plotH = (h - padTop - padBottom).coerceAtLeast(40f)
        val span = (animated.end - animated.start).coerceAtLeast(1f)
        val valueSpan = (animated.hi - animated.lo).coerceAtLeast(0.001f)

        fun xOf(day: LocalDate): Float = padStart + ((day.toEpochDay() - animated.start) / span) * plotW
        fun yOf(v: Float): Float = padTop + plotH - ((v - animated.lo) / valueSpan) * plotH

        // baseline + left axis rule
        drawLine(
            color = ruleColor,
            start = Offset(padStart, padTop + plotH),
            end = Offset(padStart + plotW, padTop + plotH),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = ruleColor.copy(alpha = 0.5f),
            start = Offset(padStart, padTop),
            end = Offset(padStart, padTop + plotH),
            strokeWidth = 1.dp.toPx()
        )

        val visible = points.filter { it.first.toEpochDay().toFloat() in animated.start..animated.end }

        goalLine?.let { g ->
            val gy = yOf(g)
            if (gy in padTop..(padTop + plotH)) {
                drawLine(
                    color = ruleColor,
                    start = Offset(padStart, gy),
                    end = Offset(padStart + plotW, gy),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
                if (goalLabel != null) {
                    val m = textMeasurer.measure(goalLabel, style = axisStyle)
                    drawText(m, topLeft = Offset(padStart + plotW + 4.dp.toPx(), gy - m.size.height / 2f))
                }
            }
        }

        if (visible.isNotEmpty()) {
            val coords = visible.map { Offset(xOf(it.first), yOf(it.second)) }
            clipPath(Path().apply { addRect(Rect(padStart, padTop - 2f, padStart + plotW, padTop + plotH + 1f)) }) {
                if (coords.size >= 2) {
                    val area = Path().apply {
                        moveTo(coords.first().x, padTop + plotH)
                        coords.forEach { lineTo(it.x, it.y) }
                        lineTo(coords.last().x, padTop + plotH)
                        close()
                    }
                    drawPath(
                        area,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent),
                            startY = coords.minOf { it.y },
                            endY = padTop + plotH
                        )
                    )
                    val line = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        coords.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(line, color = lineColor, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                }
                // markers only while the chart is readable
                if (coords.size <= 45 && progress.value > 0.6f) {
                    coords.forEach { p ->
                        drawCircle(color = lineColor, radius = 4.dp.toPx(), center = p)
                        drawCircle(color = markerCore, radius = 1.8.dp.toPx(), center = p)
                    }
                }
            }
            if (settled) {
                val last = coords.last()
                val label = formatValue(visible.last().second)
                val m = textMeasurer.measure(label, style = axisStyle.copy(fontWeight = FontWeight.Bold, color = highlightColor))
                val tx = (last.x - m.size.width / 2f).coerceIn(padStart, padStart + plotW - m.size.width)
                val ty = (last.y - m.size.height - 8.dp.toPx()).coerceAtLeast(0f)
                drawText(m, topLeft = Offset(tx, ty))
            }
        } else {
            val m = textMeasurer.measure(emptyText, style = axisStyle)
            drawText(m, topLeft = Offset((w - m.size.width) / 2f + padStart, (h - m.size.height) / 2f))
        }

        // y-axis labels at the data extremes of the current scale
        if (visible.isNotEmpty()) {
            val hiLabel = textMeasurer.measure(formatValue(animated.dataHi), style = axisStyle)
            val loLabel = textMeasurer.measure(formatValue(animated.dataLo), style = axisStyle)
            drawText(hiLabel, topLeft = Offset(0f, (yOf(animated.dataHi) - hiLabel.size.height / 2f).coerceIn(0f, h - hiLabel.size.height)))
            drawText(loLabel, topLeft = Offset(0f, (yOf(animated.dataLo) - loLabel.size.height / 2f).coerceIn(0f, h - loLabel.size.height)))
        }

        // x-axis labels: start / middle / end of the window
        val startDay = LocalDate.ofEpochDay(animated.start.toLong())
        val endDay = LocalDate.ofEpochDay(animated.end.toLong())
        val midDay = LocalDate.ofEpochDay(((animated.start + animated.end) / 2f).toLong())
        val pattern = if (span <= 120f) "d MMM" else "MMM yy"
        val fmt = DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)
        listOf(startDay, midDay, endDay).forEachIndexed { i, day ->
            val label = day.format(fmt)
            val m = textMeasurer.measure(label, style = axisStyle)
            val x = when (i) {
                0 -> padStart
                1 -> padStart + plotW / 2f - m.size.width / 2f
                else -> padStart + plotW - m.size.width
            }
            drawText(m, topLeft = Offset(x, padTop + plotH + 4.dp.toPx()))
        }
    }
}

private fun currentWindow(from: Window, to: Window, t: Float): Window = Window(
    start = from.start + (to.start - from.start) * t,
    end = from.end + (to.end - from.end) * t,
    dataLo = from.dataLo + (to.dataLo - from.dataLo) * t,
    dataHi = from.dataHi + (to.dataHi - from.dataHi) * t
)
