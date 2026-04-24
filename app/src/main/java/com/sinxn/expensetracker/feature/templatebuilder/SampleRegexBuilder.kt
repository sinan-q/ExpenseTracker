package com.sinxn.expensetracker.feature.templatebuilder

data class SampleFieldSelection(
    val value: String,
    val start: Int,
    val end: Int
)

data class SampleRegexBuildResult(
    val regexPattern: String,
    val errorMessage: String? = null
)

object SampleRegexBuilder {

    fun build(
        sampleSms: String,
        amount: SampleFieldSelection?,
        merchant: SampleFieldSelection?,
        account: SampleFieldSelection?
    ): SampleRegexBuildResult {
        if (sampleSms.isBlank()) {
            return SampleRegexBuildResult(regexPattern = "", errorMessage = "Paste a sample SMS first.")
        }
        if (amount == null) {
            return SampleRegexBuildResult(regexPattern = "", errorMessage = "Select the amount in the sample SMS.")
        }
        if (merchant == null) {
            return SampleRegexBuildResult(regexPattern = "", errorMessage = "Select the merchant in the sample SMS.")
        }
        if (amount.value.isBlank() || merchant.value.isBlank() || account?.value?.isBlank() == true) {
            return SampleRegexBuildResult(regexPattern = "", errorMessage = "Selections cannot be empty.")
        }

        val fields = listOfNotNull(
            CapturedField("amount", amount),
            CapturedField("merchant", merchant),
            account?.let { CapturedField("account", it) }
        ).sortedBy { it.selection.start }

        val overlaps = fields.zipWithNext().any { (left, right) ->
            left.selection.end > right.selection.start
        }
        if (overlaps) {
            return SampleRegexBuildResult(regexPattern = "", errorMessage = "Selections cannot overlap.")
        }

        val pattern = buildString {
            append("(?is)")
            var cursor = 0
            fields.forEachIndexed { index, field ->
                append(flexibleLiteral(sampleSms.substring(cursor, field.selection.start)))
                append(
                    capturePattern(
                        name = field.name,
                        selectedValue = field.selection.value,
                        hasSuffix = index < fields.lastIndex || field.selection.end < sampleSms.length
                    )
                )
                cursor = field.selection.end
            }
            append(flexibleLiteral(sampleSms.substring(cursor)))
        }

        return SampleRegexBuildResult(regexPattern = pattern)
    }

    private data class CapturedField(
        val name: String,
        val selection: SampleFieldSelection
    )

    private fun capturePattern(name: String, selectedValue: String, hasSuffix: Boolean): String {
        return when (name) {
            "amount" -> """(?<amount>(?:\d{1,3}(?:,\d{2,3})+|\d+)(?:\.\d{1,2})?)"""
            "account" -> """(?<account>${Regex.escape(selectedValue)})"""
            "merchant" -> if (hasSuffix) """(?<merchant>.*?)""" else """(?<merchant>.+?)"""
            else -> error("Unsupported field: $name")
        }
    }

    private fun flexibleLiteral(value: String): String {
        if (value.isEmpty()) return ""

        val result = StringBuilder()
        var index = 0
        while (index < value.length) {
            val char = value[index]
            when {
                char.isWhitespace() -> {
                    while (index < value.length && value[index].isWhitespace()) index++
                    result.append("""\s+""")
                }
                char.isDigit() -> {
                    while (index < value.length && value[index].isDigit()) index++
                    result.append("""\d+""")
                }
                char.isLetter() -> {
                    val start = index
                    while (index < value.length && value[index].isLetter()) index++
                    result.append(Regex.escape(value.substring(start, index)))
                }
                else -> {
                    result.append(Regex.escape(char.toString()))
                    index++
                }
            }
        }
        return result.toString()
    }
}
