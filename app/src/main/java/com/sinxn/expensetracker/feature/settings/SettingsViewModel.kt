package com.sinxn.expensetracker.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinxn.expensetracker.core.model.RegexTemplateEntity
import com.sinxn.expensetracker.core.repository.RegexTemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val regexTemplateRepository: RegexTemplateRepository
) : ViewModel() {

    val templates: StateFlow<List<RegexTemplateEntity>> = regexTemplateRepository.getAllTemplates()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun toggleTemplateActiveState(template: RegexTemplateEntity, isActive: Boolean) {
        viewModelScope.launch {
            regexTemplateRepository.updateTemplate(template.copy(isActive = isActive))
        }
    }

    fun addTemplate(bankName: String, regexPattern: String) {
        viewModelScope.launch {
            regexTemplateRepository.insertTemplate(
                RegexTemplateEntity(
                    bankName = bankName,
                    regexPattern = regexPattern,
                    isActive = true
                )
            )
        }
    }

    fun updateTemplate(template: RegexTemplateEntity, bankName: String, regexPattern: String) {
        viewModelScope.launch {
            regexTemplateRepository.updateTemplate(
                template.copy(
                    bankName = bankName,
                    regexPattern = regexPattern
                )
            )
        }
    }

    fun deleteTemplate(template: RegexTemplateEntity) {
        viewModelScope.launch {
            regexTemplateRepository.deleteTemplate(template)
        }
    }
}
