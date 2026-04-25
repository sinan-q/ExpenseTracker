package com.sinxn.expensetracker.core.repository

import com.sinxn.expensetracker.core.database.dao.SplitDao
import com.sinxn.expensetracker.core.database.dao.TransactionDao
import com.sinxn.expensetracker.core.model.ContactEntity
import com.sinxn.expensetracker.core.model.SplitWithContact
import com.sinxn.expensetracker.core.model.TransactionEntity
import com.sinxn.expensetracker.core.model.TransactionImageEntity
import com.sinxn.expensetracker.core.model.TransactionSplitEntity
import com.sinxn.expensetracker.core.model.TransactionWithAccountName
import com.sinxn.expensetracker.core.model.TransactionWithImages
import com.sinxn.expensetracker.core.util.ImageStorageManager
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepository @Inject constructor(
    private val transactionDao: TransactionDao,
    private val splitDao: SplitDao,
    private val imageStorageManager: ImageStorageManager
) {

    suspend fun insertTransaction(transaction: TransactionEntity): Long {
        return transactionDao.insertTransaction(transaction)
    }

    suspend fun updateTransaction(transaction: TransactionEntity) {
        transactionDao.updateTransaction(transaction)
    }

    /**
     * Deletes a transaction and its associated image files from disk.
     * Room cascade will handle deleting TransactionImageEntity rows.
     */
    suspend fun deleteTransaction(transaction: TransactionEntity) {
        // First, delete physical image files
        val images = transactionDao.getImagesForTransaction(transaction.id)
        images.forEach { image ->
            imageStorageManager.deleteImage(image.imagePath)
        }
        transactionDao.deleteTransaction(transaction)
    }

    fun getTransactionById(id: Long): Flow<TransactionWithImages?> {
        return transactionDao.getTransactionById(id)
    }

    fun getAllTransactions(): Flow<List<TransactionEntity>> {
        return transactionDao.getAllTransactions()
    }

    fun getAllTransactionsWithAccountNames(): Flow<List<TransactionWithAccountName>> {
        return transactionDao.getAllTransactionsWithAccountNames()
    }

    fun getTransactionsByDateRange(start: Long, end: Long): Flow<List<TransactionEntity>> {
        return transactionDao.getTransactionsByDateRange(start, end)
    }

    suspend fun deleteTransactionsForTemplate(templateId: Long) {
        transactionDao.getTransactionsForTemplate(templateId).forEach { transaction ->
            deleteTransaction(transaction)
        }
    }

    suspend fun deleteReceiptImage(image: TransactionImageEntity) {
        imageStorageManager.deleteImage(image.imagePath)
        transactionDao.deleteTransactionImage(image)
    }

    suspend fun addImageToTransaction(transactionId: Long, imagePath: String, timestamp: Long) {
        val image = TransactionImageEntity(
            transactionId = transactionId,
            imagePath = imagePath,
            addedTimestamp = timestamp
        )
        transactionDao.insertTransactionImage(image)
    }

    // --- Split & Contact methods ---

    fun getSplitsForTransaction(transactionId: Long): Flow<List<SplitWithContact>> {
        return splitDao.getSplitsForTransaction(transactionId)
    }

    suspend fun saveSplits(transactionId: Long, splits: List<TransactionSplitEntity>) {
        splitDao.replaceSplitsForTransaction(transactionId, splits)
    }

    suspend fun updateSplit(split: TransactionSplitEntity) {
        splitDao.updateSplit(split)
    }

    fun getAllContacts(): Flow<List<ContactEntity>> {
        return splitDao.getAllContacts()
    }

    suspend fun insertContact(contact: ContactEntity): Long {
        return splitDao.insertContact(contact)
    }

    suspend fun updateContactLastUsed(contactId: Long, timestamp: Long) {
        splitDao.updateContactLastUsed(contactId, timestamp)
    }
}
