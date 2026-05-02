package com.sinxn.expensetracker.feature.merchant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinxn.expensetracker.core.model.CategoryEntity
import com.sinxn.expensetracker.core.model.MerchantWithCategory
import com.sinxn.expensetracker.core.repository.MerchantRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed class CategoryFilter {
    object All : CategoryFilter()
    object Uncategorized : CategoryFilter()
    data class Specific(val categoryId: Long) : CategoryFilter()
}

@HiltViewModel
class MerchantListViewModel @Inject constructor(
    merchantRepository: MerchantRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow<CategoryFilter>(CategoryFilter.All)
    val selectedFilter = _selectedFilter.asStateFlow()

    val categories: StateFlow<List<CategoryEntity>> = merchantRepository.getAllCategories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val merchants: StateFlow<List<MerchantWithCategory>> = combine(
        merchantRepository.getMerchantsWithCategories(),
        _searchQuery,
        _selectedFilter
    ) { merchants, query, filter ->
        var filteredList = merchants

        // Apply filter
        filteredList = when (filter) {
            is CategoryFilter.All -> filteredList
            is CategoryFilter.Uncategorized -> filteredList.filter { it.merchant.defaultCategoryId == null }
            is CategoryFilter.Specific -> filteredList.filter { it.merchant.defaultCategoryId == filter.categoryId }
        }

        // Apply search
        if (query.isNotBlank()) {
            filteredList = filteredList.filter {
                it.merchant.name.contains(query, ignoreCase = true)
            }
        }

        filteredList
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onCategoryFilterSelect(filter: CategoryFilter) {
        _selectedFilter.value = filter
    }
}
