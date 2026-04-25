package com.sinxn.expensetracker.core.database

import com.sinxn.expensetracker.core.model.RegexTemplateEntity

/**
 * Provides default regex templates that are pre-populated on first launch.
 *
 * Each regex pattern uses named groups:
 *   - (?<amount>...)   -> the transaction amount
 *   - (?<merchant>...) -> the merchant / recipient name
 *   - (?<account>...)  -> the account number (last 4+ digits)
 *
 * These are EXAMPLES. Edit or replace them to match your bank's SMS format.
 */
object DefaultRegexTemplates {

    fun getDefaults(): List<RegexTemplateEntity> = listOf(
        RegexTemplateEntity(
            bankName = "SuperMoney CC",
            regexPattern = """Spent INR\s+(?<amount>\d+(?:\.\d{1,2})?)[\s\S]*?Card no\.\s+[xX]+(?<account>\d+)[\s\S]*?\d{2}-\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\s+[A-Z]+\s+(?<merchant>.*?)\s+Avl Limit""",
            isActive = true
        )
    )
}
