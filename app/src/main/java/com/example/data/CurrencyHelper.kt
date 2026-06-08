package com.example.data

import java.text.NumberFormat
import java.util.Locale

enum class RetailCurrency(
    val code: String,
    val symbol: String,
    val displayName: String,
    val isZeroDecimal: Boolean,
    val divideBy100: Boolean
) {
    INR("INR", "₹", "Indian Rupee (INR)", isZeroDecimal = false, divideBy100 = false),
    AUD("AUD", "A$", "Australian Dollar (AUD)", isZeroDecimal = false, divideBy100 = true),
    JPY("JPY", "¥", "Japanese Yen (JPY)", isZeroDecimal = true, divideBy100 = false),
    SGD("SGD", "S$", "Singapore Dollar (SGD)", isZeroDecimal = false, divideBy100 = true),
    HKD("HKD", "HK$", "Hong Kong Dollar (HKD)", isZeroDecimal = false, divideBy100 = true),
    AED("AED", "د.إ", "UAE Dirham (AED)", isZeroDecimal = false, divideBy100 = true),
    SAR("SAR", "ر.س", "Saudi Riyal (SAR)", isZeroDecimal = false, divideBy100 = true);

    companion object {
        fun fromCode(code: String): RetailCurrency {
            return values().find { it.code.equals(code, ignoreCase = true) } ?: INR
        }
    }
}

object CurrencyHelper {
    fun formatVedic(value: Double): String {
        val isNegative = value < 0
        val absValue = Math.abs(value)
        val longPart = absValue.toLong()
        val fract = absValue - longPart
        val longStr = longPart.toString()
        val length = longStr.length
        val formattedLong = if (length <= 3) {
            longStr
        } else {
            val lastThree = longStr.substring(length - 3)
            val remaining = longStr.substring(0, length - 3)
            val groupedRemaining = StringBuilder()
            var count = 0
            for (i in remaining.length - 1 downTo 0) {
                if (count > 0 && count % 2 == 0) {
                    groupedRemaining.insert(0, ',')
                }
                groupedRemaining.insert(0, remaining[i])
                count++
            }
            "$groupedRemaining,$lastThree"
        }
        val fractStr = String.format(Locale.US, "%.2f", fract)
        val dotIndex = fractStr.indexOf('.')
        val fractionPart = if (dotIndex != -1) fractStr.substring(dotIndex) else ".00"
        val result = formattedLong + fractionPart
        return if (isNegative) "-$result" else result
    }

    fun format(amount: Double, currency: RetailCurrency): String {
        val isNegative = amount < 0
        val absAmount = Math.abs(amount)
        
        // 4. Scale Inversion
        val value = if (currency.divideBy100) {
            absAmount / 100.0
        } else {
            absAmount
        }

        // 3. Decimal Precision & 2. Number Formatting
        val formattedNumber = if (currency == RetailCurrency.INR) {
            formatVedic(value)
        } else {
            // Millions Standard grouping
            val decimalPlaces = if (currency.isZeroDecimal) 0 else 2
            val nf = NumberFormat.getNumberInstance(Locale.US)
            nf.minimumFractionDigits = decimalPlaces
            nf.maximumFractionDigits = decimalPlaces
            nf.format(value)
        }

        // 1. Symbol & Code
        val baseStr = when (currency) {
            RetailCurrency.INR -> "₹$formattedNumber"
            RetailCurrency.AUD -> "A$$formattedNumber"
            RetailCurrency.JPY -> "¥$formattedNumber"
            RetailCurrency.SGD -> "S$$formattedNumber"
            RetailCurrency.HKD -> "HK$$formattedNumber"
            RetailCurrency.AED -> "$formattedNumber AED"
            RetailCurrency.SAR -> "$formattedNumber SAR"
        }
        
        return if (isNegative) "-$baseStr" else baseStr
    }

    fun format(amount: Double, currencyCode: String): String {
        val currency = try {
            RetailCurrency.valueOf(currencyCode.uppercase(Locale.US))
        } catch (e: Exception) {
            RetailCurrency.fromCode(currencyCode)
        }
        return format(amount, currency)
    }
}
