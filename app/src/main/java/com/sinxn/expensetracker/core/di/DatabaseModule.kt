package com.sinxn.expensetracker.core.di

import android.content.Context
import androidx.room.Room
import com.sinxn.expensetracker.core.database.AppDatabase
import com.sinxn.expensetracker.core.database.dao.RegexTemplateDao
import com.sinxn.expensetracker.core.database.dao.SplitDao
import com.sinxn.expensetracker.core.database.dao.TransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE transactions ADD COLUMN smsId TEXT DEFAULT NULL")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_transactions_smsId ON transactions(smsId)")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE transactions ADD COLUMN regexTemplateId INTEGER DEFAULT NULL REFERENCES regex_templates(id) ON DELETE SET NULL")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_regexTemplateId ON transactions(regexTemplateId)")
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "expense_tracker_db"
        )
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
        .build()
    }

    @Provides
    @Singleton
    fun provideTransactionDao(database: AppDatabase): TransactionDao {
        return database.transactionDao()
    }

    @Provides
    @Singleton
    fun provideRegexTemplateDao(database: AppDatabase): RegexTemplateDao {
        return database.regexTemplateDao()
    }

    @Provides
    @Singleton
    fun provideSplitDao(database: AppDatabase): SplitDao {
        return database.splitDao()
    }
}
