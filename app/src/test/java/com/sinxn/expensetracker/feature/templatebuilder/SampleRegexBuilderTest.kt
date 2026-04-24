package com.sinxn.expensetracker.feature.templatebuilder

import com.sinxn.expensetracker.core.model.RegexTemplateEntity
import com.sinxn.expensetracker.feature.sms.SmsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SampleRegexBuilderTest {

    @Test
    fun generatedRegexMatchesAmountsWithAndWithoutCommas() {
        val sample = """
            Spent INR 999
            Axis Bank Card no. XX5309
            09-10-25 15:46:24 IST
            GOOGLE INDI
            Avl Limit: INR 109476.85
        """.trimIndent()

        val regex = buildRegex(
            sample = sample,
            amount = "999",
            merchant = "GOOGLE INDI",
            account = "5309"
        )

        val commaAmountSms = sample.replace("Spent INR 999", "Spent INR 1,000.50")
        val plainAmountSms = sample.replace("Spent INR 999", "Spent INR 1000.50")

        assertEquals(1000.50, parse(commaAmountSms, regex)?.amount)
        assertEquals(1000.50, parse(plainAmountSms, regex)?.amount)
    }

    @Test
    fun generatedRegexOnlyMatchesTheSelectedAccount() {
        val sample = """
            Spent INR 199
            Axis Bank Card no. XX5309
            GOOGLE INDI
            Avl Limit: INR 109476.85
        """.trimIndent()

        val regex = buildRegex(
            sample = sample,
            amount = "199",
            merchant = "GOOGLE INDI",
            account = "5309"
        )

        assertNotNull(parse(sample, regex))
        assertNull(parse(sample.replace("XX5309", "XX9999"), regex))
    }

    @Test
    fun generatedRegexAllowsMerchantSpacingToVaryBetweenAnchors() {
        val sample = """
            Spent INR 199
            Axis Bank Card no. XX5309
            09-10-25 15:46:24 IST GOOGLEINDI Avl Limit: INR 109476.85
        """.trimIndent()

        val regex = buildRegex(
            sample = sample,
            amount = "199",
            merchant = "GOOGLEINDI",
            account = "5309"
        )

        val smsWithSpacedMerchant = sample.replace("GOOGLEINDI", "GOOGLE INDI")

        assertEquals("GOOGLE INDI", parse(smsWithSpacedMerchant, regex)?.merchantName)
    }

    private fun buildRegex(
        sample: String,
        amount: String,
        merchant: String,
        account: String
    ): String {
        val result = SampleRegexBuilder.build(
            sampleSms = sample,
            amount = sample.selectionOf(amount),
            merchant = sample.selectionOf(merchant),
            account = sample.selectionOf(account)
        )
        assertNull(result.errorMessage)
        return result.regexPattern
    }

    private fun parse(sms: String, regexPattern: String) = SmsParser.parse(
        sms,
        listOf(
            RegexTemplateEntity(
                id = 1,
                bankName = "Axis",
                regexPattern = regexPattern
            )
        )
    )

    private fun String.selectionOf(value: String): SampleFieldSelection {
        val start = indexOf(value)
        require(start >= 0) { "Value not found: $value" }
        return SampleFieldSelection(
            value = value,
            start = start,
            end = start + value.length
        )
    }
}
