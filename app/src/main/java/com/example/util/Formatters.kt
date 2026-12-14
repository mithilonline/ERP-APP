package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Currency
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {

    fun formatCurrency(amount: Double, currencyCode: String = "INR"): String {
        val normalizedCode = currencyCode.ifBlank { "INR" }.uppercase(Locale.US)
        return runCatching {
            val locale = if (normalizedCode == "INR") Locale("en", "IN") else Locale.US
            val formatter = NumberFormat.getCurrencyInstance(locale)
            formatter.currency = Currency.getInstance(normalizedCode)
            formatter.format(amount)
        }.getOrElse {
            String.format(Locale.US, "%s %.2f", normalizedCode, amount)
        }
    }

    fun formatDateTime(timestamp: Long?): String {
        if (timestamp == null || timestamp <= 0L) return "Never"
        val sdf = SimpleDateFormat("MMM d, HH:mm:ss", Locale.US)
        return sdf.format(Date(timestamp))
    }

    fun formatShortDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.US)
        return sdf.format(Date(timestamp))
    }

    fun todayIsoDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun defaultDeliveryIsoDate(daysAhead: Int = 3): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysAhead)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    fun sanitizePhone(countryCode: String, rawPhone: String): String {
        val cleanCode = countryCode.filter { it.isDigit() || it == '+' }.ifBlank { "+91" }
        val cleanDigits = rawPhone.filter { it.isDigit() }
        return if (rawPhone.trim().startsWith("+")) {
            "+" + rawPhone.filter { it.isDigit() }
        } else {
            "$cleanCode$cleanDigits"
        }
    }

    fun isValidPhoneDigits(rawPhone: String): Boolean {
        val digits = rawPhone.filter { it.isDigit() }
        return digits.length in 7..15
    }

    /**
     * Returns the core subscriber digits (last 10 digits if >= 10, otherwise all digits)
     * so ERPNext Contact lookups match regardless of country code, spaces, or dashes.
     */
    fun extractPhoneSearchDigits(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }

    fun isLikelyPhoneQuery(rawQuery: String): Boolean {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return false
        val hasLetters = trimmed.any { it.isLetter() }
        val digitCount = trimmed.count { it.isDigit() }
        return !hasLetters && digitCount >= 4
    }

    fun digitsOnly(raw: String): String = raw.filter { it.isDigit() }

    fun parseFrappeTimestamp(creation: String?, transactionDate: String?): Long {
        if (!creation.isNullOrBlank()) {
            val cleaned = creation.trim().substringBefore('.')
            val patterns = listOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss")
            for (pattern in patterns) {
                val parsed = runCatching {
                    SimpleDateFormat(pattern, Locale.US).parse(cleaned)?.time
                }.getOrNull()
                if (parsed != null) return parsed
            }
        }
        if (!transactionDate.isNullOrBlank()) {
            val parsed = runCatching {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(transactionDate.trim())?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return System.currentTimeMillis()
    }

    fun stripHtmlToSingleLine(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), ", ")
            .replace(Regex("<[^>]*>"), " ")
            .replace(Regex("\\s*,\\s*"), ", ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trimEnd(',')
    }

    fun roundMoney(value: Double): Double {
        return kotlin.math.round(value * 100.0) / 100.0
    }

    fun isNearlyZero(value: Double): Boolean = abs(value) < 0.01
}
