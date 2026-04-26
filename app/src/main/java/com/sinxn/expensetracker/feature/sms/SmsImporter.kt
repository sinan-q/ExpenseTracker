package com.sinxn.expensetracker.feature.sms

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import com.sinxn.expensetracker.core.model.RegexTemplateEntity
import com.sinxn.expensetracker.core.model.TransactionEntity
import com.sinxn.expensetracker.core.repository.RegexTemplateRepository
import com.sinxn.expensetracker.core.repository.TransactionRepository
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Scans the device's SMS inbox for historical bank/UPI transaction messages
 * and imports them as [TransactionEntity] records.
 */
@Singleton
class SmsImporter @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val regexTemplateRepository: RegexTemplateRepository,
    private val merchantRepository: com.sinxn.expensetracker.core.repository.MerchantRepository
) {

    data class ImportProgress(
        val scanned: Int,
        val matched: Int,
        val total: Int
    )

    /**
     * Scans the SMS inbox going back [months] months.
     * Calls [onProgress] periodically so the UI can update a progress indicator.
     * Returns the total number of transactions imported.
     */
    suspend fun importFromInbox(
        contentResolver: ContentResolver,
        months: Int,
        onProgress: (ImportProgress) -> Unit = {}
    ): Int {
        val templates = regexTemplateRepository.getActiveTemplatesList()
        if (templates.isEmpty()) return 0

        val cutoffMillis = Calendar.getInstance().apply {
            add(Calendar.MONTH, -months)
        }.timeInMillis

        val cursor: Cursor? = contentResolver.query(
            Uri.parse("content://sms/inbox"),
            arrayOf("_id", "body", "date"),
            "date >= ?",
            arrayOf(cutoffMillis.toString()),
            "date ASC"
        )

        if (cursor == null) return 0

        val totalCount = cursor.count
        var scanned = 0
        var matched = 0

        cursor.use {
            val idIndex = it.getColumnIndexOrThrow("_id")
            val bodyIndex = it.getColumnIndexOrThrow("body")
            val dateIndex = it.getColumnIndexOrThrow("date")

            while (it.moveToNext()) {
                val smsId = it.getString(idIndex)
                val body = it.getString(bodyIndex) ?: continue
                val date = it.getLong(dateIndex)

                val parsed = SmsParser.parse(body, templates)
                if (parsed != null) {
                    val merchant = merchantRepository.resolveOrCreateMerchant(parsed.merchantName)

                    val transaction = TransactionEntity(
                        smsId = smsId,
                        amount = parsed.amount,
                        rawMerchantName = parsed.merchantName,
                        merchantId = merchant?.id,
                        categoryId = merchant?.defaultCategoryId,
                        accountNumber = parsed.accountNumber,
                        regexTemplateId = parsed.regexTemplateId,
                        timestamp = date,
                        rawSmsBody = body,
                        isReviewed = true // Historical imports are considered "reviewed"
                    )
                    transactionRepository.insertTransaction(transaction)
                    matched++
                }

                scanned++
                // Report progress every 50 messages to avoid excessive updates
                if (scanned % 50 == 0 || scanned == totalCount) {
                    onProgress(ImportProgress(scanned = scanned, matched = matched, total = totalCount))
                }
            }
        }

        // Final progress report
        onProgress(ImportProgress(scanned = scanned, matched = matched, total = totalCount))
        return matched
    }
}
