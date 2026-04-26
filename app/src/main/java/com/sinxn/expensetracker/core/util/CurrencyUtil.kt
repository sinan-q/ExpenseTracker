package com.sinxn.expensetracker.core.util

import java.text.NumberFormat
import java.util.Locale

object CurrencyUtil {
    private val indianLocale = Locale("en", "IN")
    private val numberFormat = NumberFormat.getNumberInstance(indianLocale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }

    fun formatAmount(amount: Double): String {
        return numberFormat.format(amount)
    }
    
    fun formatWithCurrency(amount: Double, prefix: String = "Rs. "): String {
        return "$prefix${formatAmount(amount)}"
    }
}
