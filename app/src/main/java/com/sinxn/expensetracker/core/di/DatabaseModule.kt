package com.sinxn.expensetracker.core.di

import android.content.Context
import androidx.room.Room
import com.sinxn.expensetracker.core.database.AppDatabase
import com.sinxn.expensetracker.core.database.dao.CategoryDao
import com.sinxn.expensetracker.core.database.dao.MerchantDao
import com.sinxn.expensetracker.core.database.dao.RegexTemplateDao
import com.sinxn.expensetracker.core.database.dao.SplitDao
import com.sinxn.expensetracker.core.database.dao.TransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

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
        .fallbackToDestructiveMigration()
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

    @Provides
    @Singleton
    fun provideMerchantDao(database: AppDatabase): MerchantDao {
        return database.merchantDao()
    }

    @Provides
    @Singleton
    fun provideCategoryDao(database: AppDatabase): CategoryDao {
        return database.categoryDao()
    }
}
