package com.sinxn.expensetracker.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sinxn.expensetracker.core.model.MerchantAliasEntity
import com.sinxn.expensetracker.core.model.MerchantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MerchantDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMerchant(merchant: MerchantEntity): Long

    @Update
    suspend fun updateMerchant(merchant: MerchantEntity)

    @Query("SELECT * FROM merchants WHERE id = :id")
    suspend fun getMerchantById(id: Long): MerchantEntity?

    @Query("SELECT * FROM merchants ORDER BY name ASC")
    fun getAllMerchants(): Flow<List<MerchantEntity>>

    @androidx.room.Transaction
    @Query("SELECT * FROM merchants ORDER BY name ASC")
    fun getMerchantsWithCategories(): Flow<List<com.sinxn.expensetracker.core.model.MerchantWithCategory>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlias(alias: MerchantAliasEntity)

    @Query("SELECT * FROM merchant_aliases WHERE aliasName = :aliasName COLLATE NOCASE LIMIT 1")
    suspend fun getAliasByName(aliasName: String): MerchantAliasEntity?

    @Query("SELECT * FROM merchant_aliases WHERE merchantId = :merchantId")
    fun getAliasesForMerchantFlow(merchantId: Long): Flow<List<MerchantAliasEntity>>

    @androidx.room.Delete
    suspend fun deleteAlias(alias: MerchantAliasEntity)

    @Query("UPDATE OR IGNORE merchant_aliases SET merchantId = :targetMerchantId WHERE merchantId = :sourceMerchantId")
    suspend fun reassignAliasesToMerchant(sourceMerchantId: Long, targetMerchantId: Long)

    @androidx.room.Delete
    suspend fun deleteMerchant(merchant: MerchantEntity)
}
