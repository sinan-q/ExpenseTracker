package com.sinxn.expensetracker.feature.transactiondetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinxn.expensetracker.core.model.TransactionWithImages
import com.sinxn.expensetracker.core.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val transactionId: Long = savedStateHandle.get<Long>("transactionId") ?: -1L

    private val _transactionState = MutableStateFlow<TransactionWithImages?>(null)
    val transactionState: StateFlow<TransactionWithImages?> = _transactionState.asStateFlow()

    init {
        loadTransaction()
    }

    private fun loadTransaction() {
        if (transactionId != -1L) {
            viewModelScope.launch {
                transactionRepository.getTransactionById(transactionId).collect {
                    _transactionState.value = it
                    
                    // Mark as reviewed if it's the first time
                    if (it != null && !it.transaction.isReviewed) {
                        transactionRepository.updateTransaction(it.transaction.copy(isReviewed = true))
                    }
                }
            }
        }
    }

    fun updateNotes(newNotes: String) {
        viewModelScope.launch {
            val currentTxn = _transactionState.value?.transaction
            if (currentTxn != null) {
                transactionRepository.updateTransaction(currentTxn.copy(notes = newNotes))
            }
        }
    }

    fun deleteTransaction(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val currentTxn = _transactionState.value?.transaction
            if (currentTxn != null) {
                transactionRepository.deleteTransaction(currentTxn)
                onDeleted()
            }
        }
    }
}
