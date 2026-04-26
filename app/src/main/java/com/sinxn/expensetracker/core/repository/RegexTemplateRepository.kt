package com.sinxn.expensetracker.core.repository

import com.sinxn.expensetracker.core.database.DefaultRegexTemplates
import com.sinxn.expensetracker.core.database.dao.RegexTemplateDao
import com.sinxn.expensetracker.core.model.RegexTemplateEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RegexTemplateRepository @Inject constructor(
    private val regexTemplateDao: RegexTemplateDao
) {

    fun getActiveTemplates(): Flow<List<RegexTemplateEntity>> {
        return regexTemplateDao.getActiveTemplates()
    }

    fun getAllTemplates(): Flow<List<RegexTemplateEntity>> {
        return regexTemplateDao.getAllTemplates()
    }

    /** Non-Flow one-shot query for use in BroadcastReceiver */
    suspend fun getActiveTemplatesList(): List<RegexTemplateEntity> {
        return regexTemplateDao.getActiveTemplatesList()
    }

    suspend fun insertTemplate(template: RegexTemplateEntity) {
        regexTemplateDao.insertTemplate(template)
    }

    suspend fun updateTemplate(template: RegexTemplateEntity) {
        regexTemplateDao.updateTemplate(template)
    }

    suspend fun deleteTemplate(template: RegexTemplateEntity) {
        regexTemplateDao.deleteTemplate(template)
    }

    suspend fun getTemplateById(id: Long): RegexTemplateEntity? {
        return regexTemplateDao.getTemplateById(id)
    }

    /**
     * Pre-populates the database with default regex templates and categories on first launch.
     * Only inserts if the table is empty.
     */
    suspend fun prepopulateDefaults() {
        if (regexTemplateDao.getTemplateCount() == 0) {
            regexTemplateDao.insertAll(DefaultRegexTemplates.getDefaults())
        }
    }
}
