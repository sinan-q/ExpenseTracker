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
        account: SampleFieldSelection?,
        dynamicParts: List<SampleFieldSelection> = emptyList()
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

        val fields = buildList {
            amount?.let { add(CapturedField("amount", FieldType.AMOUNT, it)) }
            merchant?.let { add(CapturedField("merchant", FieldType.MERCHANT, it)) }
            account?.let { add(CapturedField("account", FieldType.ACCOUNT, it)) }
            dynamicParts.forEach { add(CapturedField("dynamic", FieldType.DYNAMIC, it)) }
        }.sortedBy { it.selection.start }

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
                        type = field.type,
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

    enum class FieldType { AMOUNT, MERCHANT, ACCOUNT, DYNAMIC }

    private data class CapturedField(
        val name: String,
        val type: FieldType,
        val selection: SampleFieldSelection
    )

    private fun capturePattern(type: FieldType, selectedValue: String, hasSuffix: Boolean): String {
        return when (type) {
            FieldType.AMOUNT -> """(?<amount>(?:\d{1,3}(?:,\d{2,3})+|\d+)(?:\.\d{1,2})?)"""
            FieldType.ACCOUNT -> """(?<account>${Regex.escape(selectedValue)})"""
            FieldType.MERCHANT -> if (hasSuffix) """(?<merchant>.*?)""" else """(?<merchant>.+?)"""
            FieldType.DYNAMIC -> if (hasSuffix) """.*?""" else """.+?"""
        }
    }

    private fun flexibleLiteral(value: String): String {
        if (value.isEmpty()) return ""

        val result = StringBuilder()
        var index = 0
        while (index < value.length) {
            val char = value[index]
            if (char.isWhitespace()) {
                while (index < value.length && value[index].isWhitespace()) index++
                result.append("""\s+""")
            } else {
                val start = index
                while (index < value.length && !value[index].isWhitespace()) index++
                result.append(Regex.escape(value.substring(start, index)))
            }
        }
        return result.toString()
    }
}
