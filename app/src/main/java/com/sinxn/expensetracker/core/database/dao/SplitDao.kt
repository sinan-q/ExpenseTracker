package com.sinxn.expensetracker.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.sinxn.expensetracker.core.model.ContactEntity
import com.sinxn.expensetracker.core.model.SplitWithContact
import com.sinxn.expensetracker.core.model.TransactionSplitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SplitDao {

    // --- Splits ---

    @Transaction
    @Query("SELECT * FROM transaction_splits WHERE transactionId = :transactionId")
    fun getSplitsForTransaction(transactionId: Long): Flow<List<SplitWithContact>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSplits(splits: List<TransactionSplitEntity>)

    @Update
    suspend fun updateSplit(split: TransactionSplitEntity)

    @Query("DELETE FROM transaction_splits WHERE transactionId = :transactionId")
    suspend fun deleteSplitsByTransactionId(transactionId: Long)

    @Transaction
    suspend fun replaceSplitsForTransaction(
        transactionId: Long,
        splits: List<TransactionSplitEntity>
    ) {
        deleteSplitsByTransactionId(transactionId)
        insertSplits(splits)
    }

    // --- Contacts ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: ContactEntity): Long

    @Update
    suspend fun updateContact(contact: ContactEntity)

    @Query("SELECT * FROM contacts ORDER BY lastUsedTimestamp DESC")
    fun getAllContacts(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE id = :contactId")
    suspend fun getContactById(contactId: Long): ContactEntity?

    @Query("UPDATE contacts SET lastUsedTimestamp = :timestamp WHERE id = :contactId")
    suspend fun updateContactLastUsed(contactId: Long, timestamp: Long)
}
