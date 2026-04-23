package com.sinxn.expensetracker.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.sinxn.expensetracker.core.database.dao.RegexTemplateDao
import com.sinxn.expensetracker.core.database.dao.TransactionDao
import com.sinxn.expensetracker.core.model.RegexTemplateEntity
import com.sinxn.expensetracker.core.model.TransactionEntity
import com.sinxn.expensetracker.core.model.TransactionImageEntity

@Database(
    entities = [
        TransactionEntity::class,
        TransactionImageEntity::class,
        RegexTemplateEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun regexTemplateDao(): RegexTemplateDao
}
