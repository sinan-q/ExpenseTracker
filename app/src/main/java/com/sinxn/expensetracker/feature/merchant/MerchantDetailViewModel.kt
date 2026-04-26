package com.sinxn.expensetracker.feature.merchant

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinxn.expensetracker.core.model.CategoryEntity
import com.sinxn.expensetracker.core.model.MerchantAliasEntity
import com.sinxn.expensetracker.core.model.MerchantEntity
import com.sinxn.expensetracker.core.repository.MerchantRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MerchantDetailViewModel @Inject constructor(
    private val merchantRepository: MerchantRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val merchantId: Long = savedStateHandle.get<Long>("merchantId") ?: -1L

    private val _merchant = MutableStateFlow<MerchantEntity?>(null)
    val merchant: StateFlow<MerchantEntity?> = _merchant.asStateFlow()

    val aliases: StateFlow<List<MerchantAliasEntity>> = merchantRepository.getAliasesForMerchantFlow(merchantId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val categories: StateFlow<List<CategoryEntity>> = merchantRepository.getAllCategories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val otherMerchants: StateFlow<List<MerchantEntity>> = merchantRepository.getAllMerchants()
        .map { list -> list.filter { it.id != merchantId } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        loadMerchant()
    }

    private fun loadMerchant() {
        if (merchantId == -1L) return
        viewModelScope.launch {
            _merchant.value = merchantRepository.getMerchantById(merchantId)
        }
    }

    fun updateName(newName: String) {
        viewModelScope.launch {
            val current = _merchant.value ?: return@launch
            if (newName.isNotBlank()) {
                val updated = current.copy(name = newName)
                merchantRepository.updateMerchant(updated)
                _merchant.value = updated
            }
        }
    }

    fun updateDefaultCategory(categoryId: Long?) {
        viewModelScope.launch {
            val current = _merchant.value ?: return@launch
            val updated = current.copy(defaultCategoryId = categoryId)
            merchantRepository.updateMerchant(updated)
            _merchant.value = updated
        }
    }

    fun addAlias(aliasName: String) {
        viewModelScope.launch {
            if (aliasName.isNotBlank()) {
                try {
                    merchantRepository.addAlias(merchantId, aliasName)
                } catch (e: Exception) {
                    // Ignore unique constraint exceptions if they type an existing alias
                }
            }
        }
    }

    fun deleteAlias(alias: MerchantAliasEntity) {
        viewModelScope.launch {
            merchantRepository.deleteAlias(alias)
        }
    }

    fun mergeInto(targetMerchantId: Long, onComplete: () -> Unit) {
        viewModelScope.launch {
            merchantRepository.mergeMerchants(
                sourceMerchantId = merchantId,
                targetMerchantId = targetMerchantId
            )
            onComplete()
        }
    }
}
