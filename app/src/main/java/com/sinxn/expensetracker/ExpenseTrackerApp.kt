package com.sinxn.expensetracker

import android.app.Application
import com.sinxn.expensetracker.core.repository.RegexTemplateRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class ExpenseTrackerApp : Application() {

    @Inject lateinit var regexTemplateRepository: RegexTemplateRepository
    @Inject lateinit var merchantRepository: com.sinxn.expensetracker.core.repository.MerchantRepository

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        // Pre-populate default regex templates and categories on first launch
        applicationScope.launch {
            regexTemplateRepository.prepopulateDefaults()
            merchantRepository.prepopulateDefaults()
        }
    }
}
