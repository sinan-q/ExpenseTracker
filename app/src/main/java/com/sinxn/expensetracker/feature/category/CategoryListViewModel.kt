package com.sinxn.expensetracker.feature.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinxn.expensetracker.core.model.CategoryEntity
import com.sinxn.expensetracker.core.repository.MerchantRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CategoryListViewModel @Inject constructor(
    private val merchantRepository: MerchantRepository
) : ViewModel() {

    val categories: StateFlow<List<CategoryEntity>> = merchantRepository.getAllCategories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addCategory(name: String, colorHex: String) {
        viewModelScope.launch {
            if (name.isNotBlank()) {
                merchantRepository.insertCategory(CategoryEntity(name = name.trim(), colorHex = colorHex))
            }
        }
    }

    fun updateCategory(category: CategoryEntity, newName: String, newColorHex: String) {
        viewModelScope.launch {
            if (newName.isNotBlank()) {
                merchantRepository.updateCategory(category.copy(name = newName.trim(), colorHex = newColorHex))
            }
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            merchantRepository.deleteCategory(category)
        }
    }
}
