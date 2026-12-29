package com.example.data.backup

import com.example.data.model.MealType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** How to read ambiguous numeric dates such as 05/03/2026. */
enum class DateOrder { AUTO, MONTH_FIRST, DAY_FIRST }

/** A parsed calendar date plus the optional time of day (minutes since midnight). */
data class ParsedDate(val date: LocalDate, val minutesOfDay: Int?)

/**
 * v1.3.0: small, dependency-free helpers for importing spreadsheets from other trackers.
 * Column names are matched by meaning (case/spacing/punctuation ignored), numbers tolerate
 * thousands separators, decimal commas and unit suffixes, and dates accept the common
 * ISO, US, EU, textual, Excel-serial and epoch notations.
 */
object CsvUtil {

    /** RFC 4180 style parser; the delimiter (comma or tab) is detected from the first line. */
    fun parse(text: String): List<List<String>> {
        val s = text.removePrefix("\uFEFF")
        val firstLine = s.substringBefore('\n')
        val delimiter = if (firstLine.count { it == '\t' } > firstLine.count { it == ',' }) '\t' else ','
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < s.length && s[i + 1] == '"') {
                            cell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        cell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == delimiter -> {
                    row += cell.toString()
                    cell.clear()
                }
                ch == '\r' -> Unit
                ch == '\n' -> {
                    row += cell.toString()
                    cell.clear()
                    rows += row.toList()
                    row.clear()
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) {
            row += cell.toString()
            rows += row.toList()
        }
        return rows.filter { r -> r.any { it.isNotBlank() } }
    }

    fun normalizeHeader(header: String): String =
        header.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "")

    /** Index of the first header matching any alias, or null. */
    fun findColumn(headers: List<String>, aliases: Set<String>): Int? =
        headers.indexOfFirst { normalizeHeader(it) in aliases }.takeIf { it >= 0 }

    /** Second-best match that is not the already-picked column (e.g. two "Weight" columns). */
    fun findColumnExcluding(headers: List<String>, aliases: Set<String>, exclude: Int?): Int? =
        headers.indices.firstOrNull { it != exclude && normalizeHeader(headers[it]) in aliases }

    private val unitStrip = Regex("[^0-9.,\\-]")

    /**
     * Parses "75.5", "75,5", "1,234.5", "75.5 kg", "1.234,5" → Float.
     * A lone comma followed by exactly three digits is read as a thousands separator
     * (the dominant convention in exported sheets); any other lone comma is a decimal comma.
     */
    fun parseNumber(raw: String?): Float? {
        if (raw.isNullOrBlank()) return null
        var s = raw.trim().replace('\u00A0', ' ')
        // a leading currency or unit sign such as "~" is noise
        s = s.replace(unitStrip, "")
        if (s.isEmpty() || s == "-" || s == ".") return null
        val hasDot = s.contains('.')
        val hasComma = s.contains(',')
        s = when {
            hasDot && hasComma -> {
                if (s.lastIndexOf('.') > s.lastIndexOf(',')) s.replace(",", "") // 1,234.5
                else s.replace(".", "").replace(',', '.')                       // 1.234,5
            }
            hasComma -> {
                val parts = s.split(',')
                val single = parts.size == 2 && parts[0].isNotBlank() && parts[1].length == 3 && parts[0].all { it.isDigit() }
                if (single) s.replace(",", "") else s.replace(',', '.')
            }
            else -> s
        }
        return s.toFloatOrNull()?.takeIf { it.isFinite() }
    }

    private val isoLike = Regex(
        "^(\\d{4})[-/.](\\d{1,2})[-/.](\\d{1,2})(?:[ T](\\d{1,2}):(\\d{2})(?::(\\d{2}))?(?:\\s*(AM|PM))?)?",
        RegexOption.IGNORE_CASE
    )
    private val dmyLike = Regex(
        "^(\\d{1,2})[-/.](\\d{1,2})[-/.](\\d{2,4})(?:[ T](\\d{1,2}):(\\d{2})(?::(\\d{2}))?(?:\\s*(AM|PM))?)?",
        RegexOption.IGNORE_CASE
    )
    private val textualPatterns = listOf(
        "MMM d, yyyy", "MMM d yyyy", "MMM. d, yyyy", "MMMM d, yyyy", "MMMM d yyyy",
        "d MMM yyyy", "d MMMM yyyy", "d. MMM yyyy", "EEEE, MMM d, yyyy", "EEEE, MMMM d, yyyy",
        "MMM d, yy", "d MMM yy"
    )

    private fun toMinutes(hourText: String, minuteText: String, ampmText: String?): Int? {
        var hour = hourText.toIntOrNull() ?: return null
        val minute = minuteText.toIntOrNull() ?: 0
        when (ampmText?.uppercase(Locale.ROOT)) {
            "AM" -> if (hour == 12) hour = 0
            "PM" -> if (hour != 12) hour += 12
        }
        if (hour !in 0..23) return null
        return hour * 60 + minute.coerceIn(0, 59)
    }

    private fun valid(y: Int, m: Int, d: Int): LocalDate? = runCatching { LocalDate.of(y, m, d) }.getOrNull()

    /** Parses the date notations used by the popular trackers; null when nothing matches. */
    fun parseDate(raw: String?, order: DateOrder = DateOrder.AUTO): ParsedDate? {
        if (raw.isNullOrBlank()) return null
        val s = raw.trim().replace('\u00A0', ' ')

        isoLike.matchEntire(s)?.let { m ->
            val date = valid(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
                ?: return null
            val minutes = m.groups[4]?.let { toMinutes(m.groupValues[4], m.groupValues[5], m.groups[7]?.value) }
            return ParsedDate(date, minutes)
        }

        dmyLike.matchEntire(s)?.let { m ->
            val a = m.groupValues[1].toInt()
            val b = m.groupValues[2].toInt()
            var y = m.groupValues[3].toInt()
            if (y < 100) y += 2000
            val monthFirst = when {
                a > 12 -> false
                b > 12 -> true
                else -> order != DateOrder.DAY_FIRST
            }
            val (mm, dd) = if (monthFirst) a to b else b to a
            val date = valid(y, mm, dd) ?: return null
            val minutes = m.groups[4]?.let { toMinutes(m.groupValues[4], m.groupValues[5], m.groups[7]?.value) }
            return ParsedDate(date, minutes)
        }

        // Excel serial day (days since 1899-12-30) with an optional fractional time part
        if (s.matches(Regex("\\d{4,5}(\\.\\d+)?"))) {
            val serial = s.toDoubleOrNull() ?: return null
            if (serial in 20000.0..80000.0) {
                val days = serial.toLong()
                val date = LocalDate.of(1899, 12, 30).plusDays(days)
                val fraction = serial - days
                val minutes = ((fraction * 24 * 60).toInt()).coerceIn(0, 1439)
                return ParsedDate(date, minutes)
            }
        }

        // Unix epoch seconds / millis
        if (s.matches(Regex("\\d{9,13}"))) {
            val n = s.toLong()
            val ms = if (n < 100_000_000_000L) n * 1000 else n
            val ldt = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(ms), ZoneId.systemDefault())
            return ParsedDate(ldt.toLocalDate(), ldt.hour * 60 + ldt.minute)
        }

        for (pattern in textualPatterns) {
            val fmt = runCatching { DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH) }.getOrNull() ?: continue
            runCatching { LocalDate.parse(s, fmt) }.getOrNull()?.let { return ParsedDate(it, null) }
            runCatching { LocalDateTime.parse(s, fmt) }.getOrNull()?.let {
                return ParsedDate(it.toLocalDate(), it.hour * 60 + it.minute)
            }
        }
        return null
    }

    /** Maps a free-text meal label (or the time of day) onto the app's four meal slots. */
    fun parseMealType(raw: String?, minutesOfDay: Int?): MealType {
        val t = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return when {
            "breakfast" in t || "brunch" in t || "morning" in t -> MealType.BREAKFAST
            "lunch" in t -> MealType.LUNCH
            "dinner" in t || "supper" in t || "evening" in t || "night" in t -> MealType.DINNER
            "snack" in t || "treat" in t || "dessert" in t || "drink" in t || "shake" in t -> MealType.SNACK
            t.isNotBlank() && t.all { it.isDigit() } -> when (t.toIntOrNull()) {
                1, 0 -> MealType.BREAKFAST
                2 -> MealType.LUNCH
                3 -> MealType.DINNER
                4 -> MealType.SNACK
                else -> MealType.LUNCH
            }
            minutesOfDay != null -> when (minutesOfDay) {
                in 0..10 * 60 + 59 -> MealType.BREAKFAST
                in 11 * 60..15 * 60 + 59 -> MealType.LUNCH
                in 16 * 60..21 * 60 + 59 -> MealType.DINNER
                else -> MealType.SNACK
            }
            else -> MealType.LUNCH
        }
    }

    /** True when the unit text (or a header) indicates pounds rather than kilograms. */
    fun looksLikePounds(vararg texts: String?): Boolean = texts.any { text ->
        val t = text?.lowercase(Locale.ROOT) ?: return@any false
        Regex("(^|[^a-z])(lb|lbs|pound|pounds)([^a-z]|$)").containsMatchIn(t)
    }

    /** Escapes one CSV cell (RFC 4180). */
    fun csvCell(value: Any?): String {
        val s = value?.toString() ?: ""
        return if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
    }

    fun csvRow(vararg cells: Any?): String = cells.joinToString(",") { csvCell(it) }
}
