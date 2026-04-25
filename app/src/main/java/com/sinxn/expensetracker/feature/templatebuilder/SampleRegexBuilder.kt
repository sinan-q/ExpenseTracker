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
        val trimmedAmount = amount?.trimmed()
        val trimmedMerchant = merchant?.trimmed()
        val trimmedAccount = account?.trimmed()
        val trimmedDynamic = dynamicParts.map { it.trimmed() }.filter { it.value.isNotEmpty() }

        if (trimmedAmount == null) {
            return SampleRegexBuildResult(regexPattern = "", errorMessage = "Select the amount in the sample SMS.")
        }
        if (trimmedAmount.value.isBlank() || trimmedMerchant?.value?.isBlank() == true || trimmedAccount?.value?.isBlank() == true) {
            return SampleRegexBuildResult(regexPattern = "", errorMessage = "Selections cannot be empty.")
        }

        val fields = buildList {
            add(CapturedField("amount", FieldType.AMOUNT, trimmedAmount))
            trimmedMerchant?.let { add(CapturedField("merchant", FieldType.MERCHANT, it)) }
            trimmedAccount?.let { add(CapturedField("account", FieldType.ACCOUNT, it)) }
            trimmedDynamic.forEachIndexed { index, it -> 
                add(CapturedField("dynamic${index + 1}", FieldType.DYNAMIC, it)) 
            }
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
                        name = field.name,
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

    private fun capturePattern(name: String, type: FieldType, selectedValue: String, hasSuffix: Boolean): String {
        return when (type) {
            FieldType.AMOUNT -> """(?<$name>(?:\d{1,3}(?:,\d{2,3})+|\d+)(?:\.\d{1,2})?)"""
            FieldType.ACCOUNT -> """(?<$name>${Regex.escape(selectedValue)})"""
            FieldType.MERCHANT -> if (hasSuffix) """(?<$name>.*?)""" else """(?<$name>.+?)"""
            FieldType.DYNAMIC -> {
                val hasLetters = selectedValue.any { it.isLetter() }
                if (!hasLetters) {
                    if (hasSuffix) """(?<$name>[^a-zA-Z]+?)""" else """(?<$name>[^a-zA-Z]+)"""
                } else {
                    if (hasSuffix) """(?<$name>.*?)""" else """(?<$name>.+?)"""
                }
            }
        }
    }

    private fun flexibleLiteral(value: String): String {
        if (value.isEmpty()) return ""

        val result = StringBuilder()
        var index = 0
        while (index < value.length) {
            val char = value[index]
            if (char == '\n' || char == '\r') {
                result.append("""\s*[\r\n]+\s*""")
                while (index < value.length && value[index].isWhitespace()) index++
            } else if (char.isWhitespace()) {
                while (index < value.length && value[index].isWhitespace() && value[index] != '\n' && value[index] != '\r') index++
                result.append("""[ \t]+""")
            } else {
                val start = index
                while (index < value.length && !value[index].isWhitespace()) index++
                result.append(Regex.escape(value.substring(start, index)))
            }
        }
        return result.toString()
    }

    private fun SampleFieldSelection.trimmed(): SampleFieldSelection {
        var newStart = start
        var newEnd = end
        var newValue = value
        
        while (newValue.isNotEmpty() && newValue.first().isWhitespace()) {
            newStart++
            newValue = newValue.drop(1)
        }
        while (newValue.isNotEmpty() && newValue.last().isWhitespace()) {
            newEnd--
            newValue = newValue.dropLast(1)
        }
        return SampleFieldSelection(newValue, newStart, newEnd)
    }
}
