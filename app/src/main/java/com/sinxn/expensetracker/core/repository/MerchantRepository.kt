package com.sinxn.expensetracker.core.repository

import androidx.room.withTransaction
import com.sinxn.expensetracker.core.database.AppDatabase
import com.sinxn.expensetracker.core.database.dao.CategoryDao
import com.sinxn.expensetracker.core.database.dao.MerchantDao
import com.sinxn.expensetracker.core.model.CategoryEntity
import com.sinxn.expensetracker.core.model.MerchantAliasEntity
import com.sinxn.expensetracker.core.model.MerchantEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MerchantRepository @Inject constructor(
    private val database: AppDatabase,
    private val merchantDao: MerchantDao,
    private val categoryDao: CategoryDao
) {
    // Mutex to prevent duplicate merchant creations during bulk import
    private val resolveMutex = Mutex()

    /**
     * Given a raw merchant name from SMS (e.g., "Amazon UPI 123", "POS*AMAZON"),
     * this method finds the canonical MerchantEntity (via aliases) or creates a new one.
     */
    suspend fun resolveOrCreateMerchant(rawName: String?): MerchantEntity? {
        if (rawName.isNullOrBlank()) return null

        val cleanName = rawName.trim()
        val lowercaseName = cleanName.lowercase()

        return resolveMutex.withLock {
            // 1. Try to find by alias
            val existingAlias = merchantDao.getAliasByName(lowercaseName)
            if (existingAlias != null) {
                val merchant = merchantDao.getMerchantById(existingAlias.merchantId)
                if (merchant != null) return@withLock merchant
            }

            // 2. If no alias found, create new merchant and its default alias
            val newMerchant = MerchantEntity(name = cleanName)
            val merchantId = merchantDao.insertMerchant(newMerchant)
            
            // Create default alias linking the raw name exactly to this merchant
            merchantDao.insertAlias(
                MerchantAliasEntity(
                    merchantId = merchantId,
                    aliasName = lowercaseName
                )
            )

            merchantDao.getMerchantById(merchantId)
        }
    }

    fun getAllMerchants(): Flow<List<MerchantEntity>> = merchantDao.getAllMerchants()

    fun getMerchantsWithCategories(): Flow<List<com.sinxn.expensetracker.core.model.MerchantWithCategory>> = 
        merchantDao.getMerchantsWithCategories()

    fun getTransactionsForMerchant(merchantId: Long): Flow<List<com.sinxn.expensetracker.core.model.TransactionWithAccountName>> = 
        database.transactionDao().getTransactionsByMerchantIdWithAccountNames(merchantId)

    suspend fun updateMerchant(merchant: MerchantEntity) = merchantDao.updateMerchant(merchant)

    suspend fun getMerchantById(id: Long): MerchantEntity? = merchantDao.getMerchantById(id)

    // --- Aliases ---
    fun getAliasesForMerchantFlow(merchantId: Long): Flow<List<MerchantAliasEntity>> = 
        merchantDao.getAliasesForMerchantFlow(merchantId)
        
    suspend fun addAlias(merchantId: Long, aliasName: String) {
        merchantDao.insertAlias(MerchantAliasEntity(merchantId = merchantId, aliasName = aliasName.lowercase()))
    }
    
    suspend fun deleteAlias(alias: MerchantAliasEntity) = merchantDao.deleteAlias(alias)

    // --- Categories ---
    
    fun getAllCategories(): Flow<List<CategoryEntity>> = categoryDao.getAllCategories()
    
    suspend fun insertCategory(category: CategoryEntity) = categoryDao.insertCategory(category)
    
    suspend fun updateCategory(category: CategoryEntity) = categoryDao.updateCategory(category)
    
    suspend fun deleteCategory(category: CategoryEntity) = categoryDao.deleteCategory(category)

    suspend fun prepopulateDefaults() {
        if (categoryDao.getCategoryCount() == 0) {
            categoryDao.insertAll(com.sinxn.expensetracker.core.database.DefaultCategories.getDefaults())
        }
    }

    /**
     * Merges a source merchant into a target merchant.
     * Reassigns all transactions and aliases from source to target, then deletes source.
     */
    suspend fun mergeMerchants(sourceMerchantId: Long, targetMerchantId: Long) {
        if (sourceMerchantId == targetMerchantId) return
        
        database.withTransaction {
            // Move transactions to target merchant
            database.transactionDao().reassignTransactionsToMerchant(sourceMerchantId, targetMerchantId)
            
            // Move aliases to target merchant (using UPDATE OR IGNORE to handle duplicates)
            merchantDao.reassignAliasesToMerchant(sourceMerchantId, targetMerchantId)
            
            // Any remaining aliases for source merchant that couldn't be moved due to unique constraint
            // can just be deleted, as the target merchant already has an alias with that name.
            val remainingAliases = merchantDao.getAliasesForMerchantFlow(sourceMerchantId).firstOrNull() ?: emptyList()
            remainingAliases.forEach { merchantDao.deleteAlias(it) }
            
            // Finally, delete the source merchant
            val sourceMerchant = merchantDao.getMerchantById(sourceMerchantId)
            if (sourceMerchant != null) {
                merchantDao.deleteMerchant(sourceMerchant)
            }
        }
    }
}
