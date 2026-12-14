package com.example.core

import com.example.data.model.DateFilter
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

fun formatTaka(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "BD"))
    formatter.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
    formatter.minimumFractionDigits = 0
    return "৳${formatter.format(amount)}"
}

fun formatCompactTaka(amount: Double): String {
    return when {
        amount >= 10_000_000 -> "৳${String.format(Locale.US, "%.1f", amount / 10_000_000)}Cr"
        amount >= 100_000 -> "৳${String.format(Locale.US, "%.1f", amount / 100_000)}L"
        amount >= 1_000 -> "৳${String.format(Locale.US, "%.1f", amount / 1_000)}K"
        else -> "৳${amount.roundToLong()}"
    }
}

fun formatDateTime(millis: Long, lang: String = "bn"): String {
    val locale = if (lang == "bn") Locale("bn", "BD") else Locale.ENGLISH
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", locale)
    return sdf.format(Date(millis))
}

fun formatDateOnly(millis: Long, lang: String = "bn"): String {
    val locale = if (lang == "bn") Locale("bn", "BD") else Locale.ENGLISH
    val sdf = SimpleDateFormat("dd MMM yyyy", locale)
    return sdf.format(Date(millis))
}

fun isToday(millis: Long): Boolean {
    val cal1 = Calendar.getInstance().apply { timeInMillis = millis }
    val cal2 = Calendar.getInstance()
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
        cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

fun isThisWeek(millis: Long): Boolean {
    val cal = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return millis >= cal.timeInMillis
}

fun isThisMonth(millis: Long): Boolean {
    val cal1 = Calendar.getInstance().apply { timeInMillis = millis }
    val cal2 = Calendar.getInstance()
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
        cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH)
}

fun matchesDateFilter(
    millis: Long,
    filter: DateFilter,
    customStartMillis: Long? = null,
    customEndMillis: Long? = null
): Boolean {
    return when (filter) {
        DateFilter.ALL -> true
        DateFilter.TODAY -> isToday(millis)
        DateFilter.WEEK -> isThisWeek(millis)
        DateFilter.MONTH -> isThisMonth(millis)
        DateFilter.CUSTOM -> {
            val start = customStartMillis ?: 0L
            val end = customEndMillis ?: Long.MAX_VALUE
            millis in start..end
        }
    }
}

fun tr(lang: String, bn: String, en: String): String = if (lang == "en") en else bn

fun statusLabel(status: String, lang: String): String = when (status) {
    "PAID" -> tr(lang, "পরিশোধিত", "Paid")
    "PARTIAL" -> tr(lang, "আংশিক", "Partial")
    "DUE" -> tr(lang, "বাকি", "Due")
    else -> status
}
