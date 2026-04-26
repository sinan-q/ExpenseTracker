package com.sinxn.expensetracker.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinxn.expensetracker.core.model.TransactionEntity
import com.sinxn.expensetracker.core.model.TransactionWithAccountName
import com.sinxn.expensetracker.core.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedAccountFilter = MutableStateFlow<String?>(null)
    val selectedAccountFilter = _selectedAccountFilter.asStateFlow()

    private val allTransactions = transactionRepository.getAllTransactionsWithAccountNames()

    // Extracts all unique account names for the filter chips
    val availableAccounts: StateFlow<List<String>> = allTransactions.map { list ->
        list.mapNotNull { it.accountName }.distinct().sorted()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val unreviewedCount: StateFlow<Int> = allTransactions.map { list ->
        list.count { !it.transaction.isReviewed }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val groupedTransactions: StateFlow<Map<String, List<TransactionWithAccountName>>> = combine(
        allTransactions,
        _searchQuery,
        _selectedAccountFilter
    ) { transactions, query, accountFilter ->
        transactions.filter {
            val matchesQuery = query.isBlank() || 
                it.merchantDisplayName?.contains(query, ignoreCase = true) == true ||
                it.transaction.rawMerchantName?.contains(query, ignoreCase = true) == true ||
                it.accountName?.contains(query, ignoreCase = true) == true ||
                it.categoryName?.contains(query, ignoreCase = true) == true ||
                (it.categoryName == null && it.merchantDefaultCategoryName?.contains(query, ignoreCase = true) == true)
                
            val matchesAccount = accountFilter == null || it.accountName == accountFilter
            
            matchesQuery && matchesAccount
        }.groupBy { 
            formatDateForHeader(it.transaction.timestamp) 
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    val currentMonthTotal: StateFlow<Double> = transactionRepository.getAllTransactions()
        .map { list ->
            val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
            val currentYear = Calendar.getInstance().get(Calendar.YEAR)

            list.filter {
                val cal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear
            }.sumOf { it.amount }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0.0
        )
        
    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onAccountFilterSelect(account: String?) {
        _selectedAccountFilter.value = account
    }

    fun markAsReviewed(transaction: TransactionEntity) {
        viewModelScope.launch {
            transactionRepository.updateTransaction(transaction.copy(isReviewed = true))
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            transactionRepository.deleteTransaction(transaction)
        }
    }
    
    private fun formatDateForHeader(timestamp: Long): String {
        val calendar = Calendar.getInstance()
        val currentDay = calendar.get(Calendar.DAY_OF_YEAR)
        val currentYear = calendar.get(Calendar.YEAR)
        
        calendar.timeInMillis = timestamp
        val transDay = calendar.get(Calendar.DAY_OF_YEAR)
        val transYear = calendar.get(Calendar.YEAR)
        
        return when {
            currentYear == transYear && currentDay == transDay -> "Today"
            currentYear == transYear && currentDay - transDay == 1 -> "Yesterday"
            else -> SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(timestamp))
        }
    }
}
