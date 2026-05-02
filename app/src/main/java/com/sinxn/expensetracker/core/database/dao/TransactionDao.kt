package com.sinxn.expensetracker.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.sinxn.expensetracker.core.model.TransactionEntity
import com.sinxn.expensetracker.core.model.TransactionImageEntity
import com.sinxn.expensetracker.core.model.TransactionWithAccountName
import com.sinxn.expensetracker.core.model.TransactionWithImages
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionImage(image: TransactionImageEntity)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("UPDATE transactions SET merchantId = :targetMerchantId WHERE merchantId = :sourceMerchantId")
    suspend fun reassignTransactionsToMerchant(sourceMerchantId: Long, targetMerchantId: Long)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Transaction
    @Query(
        """
        SELECT transactions.*, 
               regex_templates.bankName AS accountName,
               merchants.name AS merchantDisplayName,
               categories.name AS categoryName,
               categories.colorHex AS categoryColor,
               default_categories.name AS merchantDefaultCategoryName,
               default_categories.colorHex AS merchantDefaultCategoryColor
        FROM transactions
        LEFT JOIN regex_templates ON transactions.regexTemplateId = regex_templates.id
        LEFT JOIN merchants ON transactions.merchantId = merchants.id
        LEFT JOIN categories ON transactions.categoryId = categories.id
        LEFT JOIN categories AS default_categories ON merchants.defaultCategoryId = default_categories.id
        WHERE transactions.id = :id
        """
    )
    fun getTransactionById(id: Long): Flow<TransactionWithImages?>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT transactions.*, 
               regex_templates.bankName AS accountName,
               merchants.name AS merchantDisplayName,
               categories.name AS categoryName,
               categories.colorHex AS categoryColor,
               default_categories.name AS merchantDefaultCategoryName,
               default_categories.colorHex AS merchantDefaultCategoryColor
        FROM transactions
        LEFT JOIN regex_templates ON transactions.regexTemplateId = regex_templates.id
        LEFT JOIN merchants ON transactions.merchantId = merchants.id
        LEFT JOIN categories ON transactions.categoryId = categories.id
        LEFT JOIN categories AS default_categories ON merchants.defaultCategoryId = default_categories.id
        ORDER BY transactions.timestamp DESC
        """
    )
    fun getAllTransactionsWithAccountNames(): Flow<List<TransactionWithAccountName>>

    @Query(
        """
        SELECT transactions.*, 
               regex_templates.bankName AS accountName,
               merchants.name AS merchantDisplayName,
               categories.name AS categoryName,
               categories.colorHex AS categoryColor,
               default_categories.name AS merchantDefaultCategoryName,
               default_categories.colorHex AS merchantDefaultCategoryColor
        FROM transactions
        LEFT JOIN regex_templates ON transactions.regexTemplateId = regex_templates.id
        LEFT JOIN merchants ON transactions.merchantId = merchants.id
        LEFT JOIN categories ON transactions.categoryId = categories.id
        LEFT JOIN categories AS default_categories ON merchants.defaultCategoryId = default_categories.id
        WHERE transactions.merchantId = :merchantId
        ORDER BY transactions.timestamp DESC
        """
    )
    fun getTransactionsByMerchantIdWithAccountNames(merchantId: Long): Flow<List<TransactionWithAccountName>>

    @Query("SELECT * FROM transactions WHERE timestamp BETWEEN :start AND :end ORDER BY timestamp DESC")
    fun getTransactionsByDateRange(start: Long, end: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE regexTemplateId = :templateId")
    suspend fun getTransactionsForTemplate(templateId: Long): List<TransactionEntity>

    @Query("DELETE FROM transaction_images WHERE transactionId = :transactionId")
    suspend fun deleteTransactionImages(transactionId: Long)

    @Query("SELECT * FROM transaction_images WHERE transactionId = :transactionId")
    suspend fun getImagesForTransaction(transactionId: Long): List<TransactionImageEntity>

    @Delete
    suspend fun deleteTransactionImage(image: TransactionImageEntity)
}
