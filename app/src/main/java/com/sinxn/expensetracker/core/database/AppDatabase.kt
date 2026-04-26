package com.sinxn.expensetracker.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.sinxn.expensetracker.core.database.dao.CategoryDao
import com.sinxn.expensetracker.core.database.dao.MerchantDao
import com.sinxn.expensetracker.core.database.dao.RegexTemplateDao
import com.sinxn.expensetracker.core.database.dao.SplitDao
import com.sinxn.expensetracker.core.database.dao.TransactionDao
import com.sinxn.expensetracker.core.model.CategoryEntity
import com.sinxn.expensetracker.core.model.ContactEntity
import com.sinxn.expensetracker.core.model.MerchantAliasEntity
import com.sinxn.expensetracker.core.model.MerchantEntity
import com.sinxn.expensetracker.core.model.RegexTemplateEntity
import com.sinxn.expensetracker.core.model.TransactionEntity
import com.sinxn.expensetracker.core.model.TransactionImageEntity
import com.sinxn.expensetracker.core.model.TransactionSplitEntity

@Database(
    entities = [
        TransactionEntity::class,
        TransactionImageEntity::class,
        RegexTemplateEntity::class,
        ContactEntity::class,
        TransactionSplitEntity::class,
        MerchantEntity::class,
        MerchantAliasEntity::class,
        CategoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun regexTemplateDao(): RegexTemplateDao
    abstract fun splitDao(): SplitDao
    abstract fun merchantDao(): MerchantDao
    abstract fun categoryDao(): CategoryDao
}
