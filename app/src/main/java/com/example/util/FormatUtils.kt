package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object InrFormatter {

    /**
     * Formats an amount using the Indian numbering system (e.g., ₹1,25,400 or ₹1,25,400.50).
     */
    fun format(amount: Double, showDecimalsIfNeeded: Boolean = true, includeSymbol: Boolean = true): String {
        val isNegative = amount < 0
        val absVal = abs(amount)
        val roundedPaise = (absVal * 100.0).roundToLong()
        val rupees = roundedPaise / 100L
        val paise = (roundedPaise % 100L).toInt()

        val grouped = formatIndianLong(rupees)
        val decimalPart = if (showDecimalsIfNeeded && paise > 0) {
            if (paise % 10 == 0) ".${paise}0".take(3) else ".${paise.toString().padStart(2, '0')}"
        } else {
            ""
        }

        val prefix = when {
            isNegative && includeSymbol -> "-₹"
            includeSymbol -> "₹"
            isNegative -> "-"
            else -> ""
        }
        return "$prefix$grouped$decimalPart"
    }

    fun formatCompact(amount: Double): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 10000000.0 -> "${sign}₹${trimZero(absVal / 10000000.0)}Cr"
            absVal >= 100000.0 -> "${sign}₹${trimZero(absVal / 100000.0)}L"
            absVal >= 1000.0 -> "${sign}₹${trimZero(absVal / 1000.0)}k"
            else -> "${sign}₹${absVal.roundToLong()}"
        }
    }

    private fun trimZero(value: Double): String {
        val formatted = String.format(Locale.ENGLISH, "%.1f", value)
        return if (formatted.endsWith(".0")) formatted.dropLast(2) else formatted
    }

    private fun formatIndianLong(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        val remaining = s.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in remaining.length - 1 downTo 0) {
            sb.append(remaining[i])
            count++
            if (count == 2 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        return sb.reverse().toString() + "," + lastThree
    }

    fun sanitizeAmountInput(raw: String): String {
        val filtered = raw.filter { it.isDigit() || it == '.' }
        val firstDot = filtered.indexOf('.')
        if (firstDot == -1) return filtered.take(9)
        val before = filtered.substring(0, firstDot).take(9)
        val after = filtered.substring(firstDot + 1).replace(".", "").take(2)
        return "$before.$after"
    }
}

object DateUtils {
    private val isoFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
    private val monthYearDisplay get() = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)
    private val shortMonthYearDisplay get() = SimpleDateFormat("MMM yyyy", Locale.ENGLISH)
    private val dayHeaderDisplay get() = SimpleDateFormat("d MMM, EEE", Locale.ENGLISH)
    private val dayShortDisplay get() = SimpleDateFormat("d MMM", Locale.ENGLISH)
    private val timeDisplay get() = SimpleDateFormat("h:mm a", Locale.ENGLISH)
    private val yearMonthFormat get() = SimpleDateFormat("yyyy-MM", Locale.ENGLISH)
    private val fileStampFormat get() = SimpleDateFormat("yyyyMMdd_HHmm", Locale.ENGLISH)

    fun todayIso(): String = isoFormat.format(Date())

    fun yesterdayIso(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return isoFormat.format(cal.time)
    }

    fun daysAgoIso(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return isoFormat.format(cal.time)
    }

    fun currentYearMonth(): String = yearMonthFormat.format(Date())

    fun yearMonthOf(dateIso: String): String = dateIso.take(7)

    fun dateFromEpochMillis(millis: Long): String = isoFormat.format(Date(millis))

    fun epochMillisFromDate(dateIso: String): Long {
        return try {
            isoFormat.parse(dateIso)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        val cal = Calendar.getInstance()
        val parsed = try {
            yearMonthFormat.parse(yearMonth)
        } catch (_: Exception) {
            Date()
        } ?: Date()
        cal.time = parsed
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, deltaMonths)
        return yearMonthFormat.format(cal.time)
    }

    fun formatMonthYear(yearMonth: String): String {
        val parsed = try {
            yearMonthFormat.parse(yearMonth)
        } catch (_: Exception) {
            Date()
        } ?: Date()
        return monthYearDisplay.format(parsed)
    }

    fun formatShortMonthYear(yearMonth: String): String {
        val parsed = try {
            yearMonthFormat.parse(yearMonth)
        } catch (_: Exception) {
            Date()
        } ?: Date()
        return shortMonthYearDisplay.format(parsed)
    }

    fun formatDateGroupLabel(dateIso: String): String {
        return when (dateIso) {
            todayIso() -> "Today"
            yesterdayIso() -> "Yesterday"
            else -> {
                val parsed = try {
                    isoFormat.parse(dateIso)
                } catch (_: Exception) {
                    null
                }
                if (parsed != null) dayHeaderDisplay.format(parsed) else dateIso
            }
        }
    }

    fun formatShortDate(dateIso: String): String {
        return when (dateIso) {
            todayIso() -> "Today"
            yesterdayIso() -> "Yesterday"
            else -> {
                val parsed = try {
                    isoFormat.parse(dateIso)
                } catch (_: Exception) {
                    null
                }
                if (parsed != null) dayShortDisplay.format(parsed) else dateIso
            }
        }
    }

    fun formatTime(epochMillis: Long): String = timeDisplay.format(Date(epochMillis))

    fun fileTimestamp(): String = fileStampFormat.format(Date())

    fun dayOfMonth(dateIso: String): Int {
        return dateIso.takeLast(2).toIntOrNull() ?: 1
    }

    fun daysInMonth(yearMonth: String): Int {
        val cal = Calendar.getInstance()
        val parsed = try {
            yearMonthFormat.parse(yearMonth)
        } catch (_: Exception) {
            Date()
        } ?: Date()
        cal.time = parsed
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /**
     * Elapsed days for calculating daily average:
     * If viewing the current month, uses today's day number (min 1).
     * If viewing a past month, uses total days in that month.
     * If viewing a future month, uses 1.
     */
    fun elapsedDaysInMonth(yearMonth: String): Int {
        val currentYm = currentYearMonth()
        return when {
            yearMonth == currentYm -> Calendar.getInstance().get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
            yearMonth < currentYm -> daysInMonth(yearMonth)
            else -> 1
        }
    }

    fun dateIsoForMonthDay(yearMonth: String, day: Int): String {
        val clamped = day.coerceIn(1, daysInMonth(yearMonth))
        return "$yearMonth-${clamped.toString().padStart(2, '0')}"
    }
}
