package com.sinxn.expensetracker.feature.templatebuilder

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinxn.expensetracker.core.model.RegexTemplateEntity
import com.sinxn.expensetracker.core.repository.RegexTemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TemplateBuilderViewModel @Inject constructor(
    private val regexTemplateRepository: RegexTemplateRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val templateId: Long? = savedStateHandle.get<Long>("templateId")?.takeIf { it > 0 }

    private val _existingTemplate = MutableStateFlow<RegexTemplateEntity?>(null)
    val existingTemplate: StateFlow<RegexTemplateEntity?> = _existingTemplate.asStateFlow()

    val isEditMode: Boolean get() = templateId != null

    init {
        templateId?.let { id ->
            viewModelScope.launch {
                _existingTemplate.value = regexTemplateRepository.getTemplateById(id)
            }
        }
    }

    fun saveTemplate(
        accountName: String,
        regexPattern: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val existing = _existingTemplate.value
            if (existing != null) {
                // Update existing template
                regexTemplateRepository.updateTemplate(
                    existing.copy(
                        bankName = accountName,
                        regexPattern = regexPattern
                    )
                )
            } else {
                // Insert new template
                regexTemplateRepository.insertTemplate(
                    RegexTemplateEntity(
                        bankName = accountName,
                        regexPattern = regexPattern,
                        isActive = true
                    )
                )
            }
            onSaved()
        }
    }
}
