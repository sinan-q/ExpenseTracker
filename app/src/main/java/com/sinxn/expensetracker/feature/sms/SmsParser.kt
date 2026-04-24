package com.sinxn.expensetracker.feature.sms

import com.sinxn.expensetracker.core.model.RegexTemplateEntity

/**
 * Result of successfully parsing a bank/UPI transaction SMS.
 */
data class ParsedSms(
    val amount: Double,
    val merchantName: String,
    val accountNumber: String? = null,
    val regexTemplateId: Long? = null
)

/**
 * Parses incoming SMS bodies against active regex templates.
 *
 * Each template's regex pattern is expected to contain named groups:
 *   - `amount`   -> the transaction amount (digits, commas, decimals)
 *   - `merchant` -> the merchant or recipient name
 *   - `account`  -> (optional) the account number
 */
object SmsParser {

    /**
     * Attempts to parse [smsBody] using each template in [templates].
     * Returns the first successful [ParsedSms], or null if no template matches.
     */
    fun parse(smsBody: String, templates: List<RegexTemplateEntity>): ParsedSms? {
        for (template in templates) {
            try {
                val regex = Regex(template.regexPattern)
                val match = regex.find(smsBody) ?: continue

                val amountStr = match.groups["amount"]?.value ?: continue
                val merchantStr = match.groups["merchant"]?.value?.trim() ?: continue
                val accountStr = match.groups["account"]?.value

                // Parse amount: remove commas, parse as Double
                val amount = amountStr.replace(",", "").toDoubleOrNull() ?: continue

                return ParsedSms(
                    amount = amount,
                    merchantName = merchantStr,
                    accountNumber = accountStr,
                    regexTemplateId = template.id.takeIf { it != 0L }
                )
            } catch (_: Exception) {
                // Malformed regex: skip this template
                continue
            }
        }
        return null
    }
}
