package com.example.util

import com.example.domain.model.CustomMeasurementField
import com.example.domain.model.MeasurementUnit
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object Formatters {

    fun formatCurrency(amount: Double, symbol: String = "₦"): String {
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }
        val hasFraction = abs(amount - amount.toLong()) > 0.005
        val pattern = if (hasFraction) "#,##0.00" else "#,##0"
        val formatter = DecimalFormat(pattern, symbols)
        val sign = if (amount < 0) "-" else ""
        return "$sign$symbol${formatter.format(abs(amount))}"
    }

    fun formatNumber(value: Double?): String {
        if (value == null) return "—"
        val rounded = (value * 100.0).roundToInt() / 100.0
        return if (abs(rounded - rounded.toLong()) < 0.005) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatDateShort(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun startOfDay(timestamp: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfDay(timestamp: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun daysFromToday(targetTimestamp: Long): Int {
        val todayStart = startOfDay()
        val targetStart = startOfDay(targetTimestamp)
        val diffMillis = targetStart - todayStart
        return (diffMillis / (24L * 60L * 60L * 1000L)).toInt()
    }

    fun relativeDueLabel(targetTimestamp: Long): String {
        val days = daysFromToday(targetTimestamp)
        return when {
            days < -1 -> "Overdue by ${abs(days)} days"
            days == -1 -> "Overdue by 1 day"
            days == 0 -> "Due today"
            days == 1 -> "Due tomorrow"
            else -> "Due in $days days"
        }
    }

    fun convertMeasurement(
        value: Double?,
        from: MeasurementUnit,
        to: MeasurementUnit
    ): Double? {
        if (value == null || from == to) return value
        val converted = if (from == MeasurementUnit.INCHES && to == MeasurementUnit.CENTIMETERS) {
            value * 2.54
        } else {
            value / 2.54
        }
        return (converted * 100.0).roundToInt() / 100.0
    }

    fun parseStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        val trimmed = json.trim()
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) return emptyList()
        val inner = trimmed.substring(1, trimmed.length - 1).trim()
        if (inner.isEmpty()) return emptyList()
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var escaped = false
        for (ch in inner) {
            when {
                escaped -> {
                    sb.append(
                        when (ch) {
                            'n' -> '\n'
                            'r' -> '\r'
                            't' -> '\t'
                            else -> ch
                        }
                    )
                    escaped = false
                }
                ch == '\\' && inQuotes -> escaped = true
                ch == '"' -> {
                    inQuotes = !inQuotes
                    if (!inQuotes) {
                        val item = sb.toString()
                        if (item.isNotBlank()) result.add(item)
                        sb.clear()
                    }
                }
                inQuotes -> sb.append(ch)
            }
        }
        return result
    }

    fun toJsonStringList(list: List<String>): String {
        return list.filter { it.isNotBlank() }
            .joinToString(prefix = "[", postfix = "]", separator = ",") { "\"${escapeJson(it)}\"" }
    }

    fun parseCustomFields(json: String?): List<CustomMeasurementField> {
        if (json.isNullOrBlank()) return emptyList()
        val trimmed = json.trim()
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) return emptyList()
        val objects = mutableListOf<String>()
        var depth = 0
        var inQuotes = false
        var escaped = false
        var start = -1
        for (i in trimmed.indices) {
            val ch = trimmed[i]
            when {
                escaped -> escaped = false
                ch == '\\' && inQuotes -> escaped = true
                ch == '"' -> inQuotes = !inQuotes
                !inQuotes && ch == '{' -> {
                    if (depth == 0) start = i
                    depth++
                }
                !inQuotes && ch == '}' -> {
                    depth--
                    if (depth == 0 && start >= 0) {
                        objects.add(trimmed.substring(start, i + 1))
                        start = -1
                    }
                }
            }
        }
        return objects.mapNotNull { obj ->
            val name = extractJsonStringValue(obj, "name")
            val value = extractJsonStringValue(obj, "value")
            if (name.isNotBlank()) CustomMeasurementField(name, value) else null
        }
    }

    fun toCustomFieldsJson(fields: List<CustomMeasurementField>): String {
        return fields.filter { it.name.isNotBlank() }
            .joinToString(prefix = "[", postfix = "]", separator = ",") { field ->
                "{\"name\":\"${escapeJson(field.name.trim())}\",\"value\":\"${escapeJson(field.value.trim())}\"}"
            }
    }

    private fun escapeJson(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private fun extractJsonStringValue(jsonObj: String, key: String): String {
        val pattern = "\"$key\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"".toRegex()
        val match = pattern.find(jsonObj) ?: return ""
        return match.groupValues[1]
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
            .replace("\\n", "\n")
            .replace("\\r", "\r")
            .replace("\\t", "\t")
    }
}
