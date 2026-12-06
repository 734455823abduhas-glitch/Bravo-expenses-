package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    private val arabicMonths = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val arabicDays = arrayOf(
        "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )

    private val amountFormatter = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
    private val plainDecimalFormatter = DecimalFormat("0.##", DecimalFormatSymbols(Locale.US))

    fun todayMillis(): Long = normalizeToLocalMidnight(System.currentTimeMillis())

    fun normalizeToLocalMidnight(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun localToUtcPickerMillis(localMidnightMillis: Long): Long {
        val local = Calendar.getInstance().apply { timeInMillis = localMidnightMillis }
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
        }
        return utc.timeInMillis
    }

    fun utcPickerMillisToLocal(utcMillis: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val local = Calendar.getInstance().apply {
            clear()
            set(
                utc.get(Calendar.YEAR),
                utc.get(Calendar.MONTH),
                utc.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return local.timeInMillis
    }

    fun addDays(localMidnightMillis: Long, deltaDays: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = localMidnightMillis
            add(Calendar.DAY_OF_MONTH, deltaDays)
        }
        return normalizeToLocalMidnight(cal.timeInMillis)
    }

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun addMonths(year: Int, monthZeroBased: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1, 0, 0, 0)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun monthRangeMillis(year: Int, monthZeroBased: Int): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = Calendar.getInstance().apply {
            timeInMillis = start.timeInMillis
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return start.timeInMillis to end.timeInMillis
    }

    fun dayEndMillis(localMidnightMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = localMidnightMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun formatDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d/%02d/%02d", y, m, d)
    }

    fun formatDateForFileName(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d%02d%02d", y, m, d)
    }

    fun formatMonthYearArabic(year: Int, monthZeroBased: Int): String {
        val monthName = arabicMonths.getOrElse(monthZeroBased) { "" }
        return "$monthName $year"
    }

    fun formatDayHeaderArabic(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val dayIndex = cal.get(Calendar.DAY_OF_WEEK) - 1
        val dayName = arabicDays.getOrElse(dayIndex) { "" }
        return "$dayName، ${formatDate(millis)}"
    }

    fun formatAmount(amount: Double): String = amountFormatter.format(amount)

    fun formatAmountInput(amount: Double): String = plainDecimalFormatter.format(amount)
}
