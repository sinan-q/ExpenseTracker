package com.sinxn.expensetracker.feature.templatebuilder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinxn.expensetracker.core.model.RegexTemplateEntity
import com.sinxn.expensetracker.core.repository.RegexTemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TemplateBuilderViewModel @Inject constructor(
    private val regexTemplateRepository: RegexTemplateRepository
) : ViewModel() {

    fun saveTemplate(
        accountName: String,
        regexPattern: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            regexTemplateRepository.insertTemplate(
                RegexTemplateEntity(
                    bankName = accountName,
                    regexPattern = regexPattern,
                    isActive = true
                )
            )
            onSaved()
        }
    }
}
