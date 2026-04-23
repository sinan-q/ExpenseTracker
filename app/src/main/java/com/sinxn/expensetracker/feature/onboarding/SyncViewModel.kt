package com.sinxn.expensetracker.feature.onboarding

import android.content.ContentResolver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinxn.expensetracker.feature.sms.SmsImporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SyncUiState(
    val isScanning: Boolean = false,
    val scanned: Int = 0,
    val matched: Int = 0,
    val total: Int = 0,
    val isComplete: Boolean = false
)

@HiltViewModel
class SyncViewModel @Inject constructor(
    private val smsImporter: SmsImporter
) : ViewModel() {

    private val _uiState = MutableStateFlow(SyncUiState())
    val uiState: StateFlow<SyncUiState> = _uiState.asStateFlow()

    fun startImport(contentResolver: ContentResolver, months: Int) {
        if (_uiState.value.isScanning) return

        _uiState.value = SyncUiState(isScanning = true)

        viewModelScope.launch(Dispatchers.IO) {
            val matched = smsImporter.importFromInbox(
                contentResolver = contentResolver,
                months = months,
                onProgress = { progress ->
                    _uiState.value = _uiState.value.copy(
                        scanned = progress.scanned,
                        matched = progress.matched,
                        total = progress.total
                    )
                }
            )
            _uiState.value = _uiState.value.copy(
                isScanning = false,
                isComplete = true,
                matched = matched
            )
        }
    }
}
