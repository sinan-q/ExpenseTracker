package com.sinxn.expensetracker.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sinxn.expensetracker.core.model.RegexTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RegexTemplateDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: RegexTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(templates: List<RegexTemplateEntity>)

    @Update
    suspend fun updateTemplate(template: RegexTemplateEntity)

    @Delete
    suspend fun deleteTemplate(template: RegexTemplateEntity)

    @Query("SELECT * FROM regex_templates WHERE isActive = 1")
    fun getActiveTemplates(): Flow<List<RegexTemplateEntity>>

    @Query("SELECT * FROM regex_templates")
    fun getAllTemplates(): Flow<List<RegexTemplateEntity>>

    /** Non-Flow one-shot query used by SmsReceiver for background parsing */
    @Query("SELECT * FROM regex_templates WHERE isActive = 1")
    suspend fun getActiveTemplatesList(): List<RegexTemplateEntity>

    @Query("SELECT COUNT(*) FROM regex_templates")
    suspend fun getTemplateCount(): Int

    @Query("SELECT * FROM regex_templates WHERE id = :id")
    suspend fun getTemplateById(id: Long): RegexTemplateEntity?
}
