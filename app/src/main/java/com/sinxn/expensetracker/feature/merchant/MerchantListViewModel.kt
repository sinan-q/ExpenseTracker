package com.sinxn.expensetracker.feature.merchant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinxn.expensetracker.core.model.MerchantEntity
import com.sinxn.expensetracker.core.repository.MerchantRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MerchantListViewModel @Inject constructor(
    merchantRepository: MerchantRepository
) : ViewModel() {

    val merchants: StateFlow<List<MerchantEntity>> = merchantRepository.getAllMerchants()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
}
