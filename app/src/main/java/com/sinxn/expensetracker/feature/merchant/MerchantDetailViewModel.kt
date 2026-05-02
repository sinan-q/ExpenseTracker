package com.sinxn.expensetracker.feature.merchant

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinxn.expensetracker.core.model.CategoryEntity
import com.sinxn.expensetracker.core.model.MerchantAliasEntity
import com.sinxn.expensetracker.core.model.MerchantEntity
import com.sinxn.expensetracker.core.model.TransactionWithAccountName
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

    // Edited state
    private val _editedName = MutableStateFlow("")
    val editedName: StateFlow<String> = _editedName.asStateFlow()

    private val _editedDefaultCategoryId = MutableStateFlow<Long?>(null)
    val editedDefaultCategoryId: StateFlow<Long?> = _editedDefaultCategoryId.asStateFlow()

    // Original aliases from DB
    private val _originalAliases = MutableStateFlow<List<MerchantAliasEntity>>(emptyList())
    
    // Tracks aliases added or deleted during this edit session
    private val _aliasesToAdd = MutableStateFlow<Set<String>>(emptySet())
    private val _aliasesToDelete = MutableStateFlow<Set<MerchantAliasEntity>>(emptySet())

    // Combined aliases to display
    val displayAliases: StateFlow<List<String>> = combine(
        _originalAliases,
        _aliasesToAdd,
        _aliasesToDelete
    ) { original, added, deleted ->
        val originalStrings = original.filter { it !in deleted }.map { it.aliasName }
        (originalStrings + added).distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _mergeTargetId = MutableStateFlow<Long?>(null)
    val mergeTargetId: StateFlow<Long?> = _mergeTargetId.asStateFlow()

    // Transactions for this merchant
    val transactions: StateFlow<List<TransactionWithAccountName>> = merchantRepository.getTransactionsForMerchant(merchantId)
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

    // Tracks if any unsaved changes exist
    val hasUnsavedChanges: StateFlow<Boolean> = combine(
        _merchant, _editedName, _editedDefaultCategoryId, _aliasesToAdd, _aliasesToDelete, _mergeTargetId
    ) { args ->
        val merchant = args[0] as MerchantEntity?
        val name = args[1] as String
        val categoryId = args[2] as Long?
        val added = args[3] as Set<*>
        val deleted = args[4] as Set<*>
        val mergeTarget = args[5] as Long?

        if (merchant == null) return@combine false
        name != merchant.name ||
        categoryId != merchant.defaultCategoryId ||
        added.isNotEmpty() ||
        deleted.isNotEmpty() ||
        mergeTarget != null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        loadMerchant()
        loadAliases()
    }

    private fun loadMerchant() {
        if (merchantId == -1L) return
        viewModelScope.launch {
            val m = merchantRepository.getMerchantById(merchantId)
            if (m != null) {
                _merchant.value = m
                _editedName.value = m.name
                _editedDefaultCategoryId.value = m.defaultCategoryId
            }
        }
    }

    private fun loadAliases() {
        if (merchantId == -1L) return
        viewModelScope.launch {
            merchantRepository.getAliasesForMerchantFlow(merchantId).collect {
                _originalAliases.value = it
            }
        }
    }

    fun updateName(newName: String) {
        _editedName.value = newName
    }

    fun updateDefaultCategory(categoryId: Long?) {
        _editedDefaultCategoryId.value = categoryId
    }

    fun addAlias(aliasName: String) {
        if (aliasName.isBlank()) return
        val lowerCaseAlias = aliasName.lowercase()
        // If it was marked for deletion, just unmark it
        val deletedMatch = _aliasesToDelete.value.find { it.aliasName == lowerCaseAlias }
        if (deletedMatch != null) {
            _aliasesToDelete.value = _aliasesToDelete.value - deletedMatch
        } else {
            // Only add if it's not already in the original list
            if (_originalAliases.value.none { it.aliasName == lowerCaseAlias }) {
                _aliasesToAdd.value = _aliasesToAdd.value + lowerCaseAlias
            }
        }
    }

    fun deleteAlias(aliasName: String) {
        val lowerCaseAlias = aliasName.lowercase()
        // If it was newly added, just remove it from the added set
        if (lowerCaseAlias in _aliasesToAdd.value) {
            _aliasesToAdd.value = _aliasesToAdd.value - lowerCaseAlias
        } else {
            // Otherwise, mark the original alias for deletion
            val originalMatch = _originalAliases.value.find { it.aliasName == lowerCaseAlias }
            if (originalMatch != null) {
                _aliasesToDelete.value = _aliasesToDelete.value + originalMatch
            }
        }
    }

    fun setMergeTarget(targetMerchantId: Long?) {
        _mergeTargetId.value = targetMerchantId
    }

    fun saveChanges(onComplete: () -> Unit) {
        viewModelScope.launch {
            val current = _merchant.value ?: return@launch
            
            // 1. Process Merge if applicable
            val targetMergeId = _mergeTargetId.value
            if (targetMergeId != null) {
                // If merging, we just merge and don't need to save name/categories/aliases
                // as the current merchant will be deleted.
                merchantRepository.mergeMerchants(
                    sourceMerchantId = merchantId,
                    targetMerchantId = targetMergeId
                )
                onComplete()
                return@launch
            }

            // 2. Save Name and Category
            if (current.name != _editedName.value || current.defaultCategoryId != _editedDefaultCategoryId.value) {
                val updated = current.copy(
                    name = _editedName.value,
                    defaultCategoryId = _editedDefaultCategoryId.value
                )
                merchantRepository.updateMerchant(updated)
            }

            // 3. Process Alias additions
            _aliasesToAdd.value.forEach { newAlias ->
                try {
                    merchantRepository.addAlias(merchantId, newAlias)
                } catch (e: Exception) {
                    // Ignore unique constraint exceptions
                }
            }

            // 4. Process Alias deletions
            _aliasesToDelete.value.forEach { aliasToDelete ->
                merchantRepository.deleteAlias(aliasToDelete)
            }

            // Clear pending alias changes after successful save
            _aliasesToAdd.value = emptySet()
            _aliasesToDelete.value = emptySet()

            // Update original merchant value to reflect save (so hasUnsavedChanges becomes false)
            _merchant.value = merchantRepository.getMerchantById(merchantId)

            onComplete()
        }
    }
}
