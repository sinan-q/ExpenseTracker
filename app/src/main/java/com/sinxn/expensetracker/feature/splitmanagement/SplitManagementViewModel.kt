package com.sinxn.expensetracker.feature.splitmanagement

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinxn.expensetracker.core.model.ContactEntity
import com.sinxn.expensetracker.core.model.SplitWithContact
import com.sinxn.expensetracker.core.model.TransactionSplitEntity
import com.sinxn.expensetracker.core.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.floor

/**
 * Represents a single participant in the split.
 * [contactId] = -1 for "Me", or a real contact ID.
 */
data class SplitMember(
    val contactId: Long,
    val firstName: String,
    val lastName: String? = null,
    val amount: Double = 0.0,
    val isPaid: Boolean = false
)

@HiltViewModel
class SplitManagementViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val transactionId: Long = savedStateHandle.get<Long>("transactionId") ?: -1L

    private val _members = MutableStateFlow<List<SplitMember>>(emptyList())
    val members: StateFlow<List<SplitMember>> = _members.asStateFlow()

    private val _splitEqually = MutableStateFlow(true)
    val splitEqually: StateFlow<Boolean> = _splitEqually.asStateFlow()

    private val _transactionAmount = MutableStateFlow(0.0)
    val transactionAmount: StateFlow<Double> = _transactionAmount.asStateFlow()

    val allContacts: StateFlow<List<ContactEntity>> = transactionRepository.getAllContacts()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        loadExistingData()
    }

    private fun loadExistingData() {
        viewModelScope.launch {
            // Load transaction amount
            transactionRepository.getTransactionById(transactionId).collect { txnWithImages ->
                if (txnWithImages != null) {
                    _transactionAmount.value = txnWithImages.transaction.amount
                }
            }
        }

        viewModelScope.launch {
            // Load existing splits if any
            transactionRepository.getSplitsForTransaction(transactionId).collect { existingSplits ->
                if (existingSplits.isNotEmpty() && _members.value.isEmpty()) {
                    _members.value = existingSplits.map { sc ->
                        val isMe = sc.split.contactId == TransactionSplitEntity.ME_CONTACT_ID
                        SplitMember(
                            contactId = sc.split.contactId,
                            firstName = if (isMe) "Me" else sc.contact?.firstName ?: "?",
                            lastName = if (isMe) null else sc.contact?.lastName,
                            amount = sc.split.amount,
                            isPaid = sc.split.isPaid
                        )
                    }
                    // If amounts differ among members, it was a manual split
                    val amounts = _members.value.map { it.amount }.distinct()
                    if (amounts.size > 1) {
                        _splitEqually.value = false
                    }
                } else if (existingSplits.isEmpty() && _members.value.isEmpty()) {
                    // Default: add "Me" only
                    val amount = _transactionAmount.value
                    _members.value = listOf(
                        SplitMember(
                            contactId = TransactionSplitEntity.ME_CONTACT_ID,
                            firstName = "Me",
                            amount = amount
                        )
                    )
                }
            }
        }
    }

    fun toggleSplitEqually(enabled: Boolean) {
        _splitEqually.value = enabled
        if (enabled) {
            recalculateEqualSplit()
        }
    }

    fun addMeMember() {
        if (_members.value.any { it.contactId == TransactionSplitEntity.ME_CONTACT_ID }) return

        _members.update { current ->
            current + SplitMember(
                contactId = TransactionSplitEntity.ME_CONTACT_ID,
                firstName = "Me",
                amount = 0.0
            )
        }
        if (_splitEqually.value) {
            recalculateEqualSplit()
        }
    }

    fun addMember(contact: ContactEntity) {
        // Don't add duplicates
        if (_members.value.any { it.contactId == contact.id }) return

        _members.update { current ->
            current + SplitMember(
                contactId = contact.id,
                firstName = contact.firstName,
                lastName = contact.lastName,
                amount = 0.0
            )
        }
        if (_splitEqually.value) {
            recalculateEqualSplit()
        }
    }

    fun removeMember(contactId: Long) {
        _members.update { current -> current.filter { it.contactId != contactId } }
        if (_splitEqually.value) {
            recalculateEqualSplit()
        }
    }

    fun updateMemberAmount(contactId: Long, amount: Double) {
        if (_splitEqually.value) return // Read-only in equal mode
        _members.update { current ->
            current.map { member ->
                if (member.contactId == contactId) member.copy(amount = amount) else member
            }
        }
    }

    fun toggleMemberPaid(contactId: Long) {
        _members.update { current ->
            current.map { member ->
                if (member.contactId == contactId) member.copy(isPaid = !member.isPaid) else member
            }
        }
    }

    /**
     * Splits the total equally.
     * Rounding remainder goes to the last non-Me member.
     * If Me is the only member, Me absorbs the remainder.
     */
    private fun recalculateEqualSplit() {
        val total = _transactionAmount.value
        val count = _members.value.size
        if (count == 0) return

        // Round down to 2 decimal places
        val baseShare = floor(total / count * 100) / 100
        val remainder = Math.round((total - baseShare * count) * 100) / 100.0

        _members.update { current ->
            // Find the index that should absorb the remainder:
            // last non-Me member, or Me if Me is the only one
            val nonMeIndices = current.indices.filter { current[it].contactId != TransactionSplitEntity.ME_CONTACT_ID }
            val absorberIndex = nonMeIndices.lastOrNull() ?: current.indices.last

            current.mapIndexed { index, member ->
                val share = if (index == absorberIndex) baseShare + remainder else baseShare
                member.copy(amount = share)
            }
        }
    }

    fun saveSplits(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val currentMembers = _members.value
            if (currentMembers.size < 2) {
                _events.emit("Add at least 2 people to split.")
                return@launch
            }

            val totalSplit = currentMembers.sumOf { it.amount }
            val totalTransaction = _transactionAmount.value
            val diff = Math.abs(totalSplit - totalTransaction)
            if (diff > 0.01) {
                _events.emit("Split amounts don't match the transaction total (difference: Rs. ${String.format("%.2f", diff)}).")
                return@launch
            }

            val splitEntities = currentMembers.map { member ->
                TransactionSplitEntity(
                    transactionId = transactionId,
                    contactId = member.contactId,
                    amount = member.amount,
                    isPaid = member.isPaid
                )
            }

            transactionRepository.saveSplits(transactionId, splitEntities)

            // Update lastUsedTimestamp for real contacts
            val now = System.currentTimeMillis()
            currentMembers
                .filter { it.contactId != TransactionSplitEntity.ME_CONTACT_ID }
                .forEach { member ->
                    transactionRepository.updateContactLastUsed(member.contactId, now)
                }

            _events.emit("Split saved.")
            onSuccess()
        }
    }

    fun createAndAddContact(firstName: String, lastName: String?) {
        viewModelScope.launch {
            val contact = ContactEntity(
                firstName = firstName.trim(),
                lastName = lastName?.trim()?.ifBlank { null },
                lastUsedTimestamp = System.currentTimeMillis()
            )
            val newId = transactionRepository.insertContact(contact)
            addMember(contact.copy(id = newId))
        }
    }

    enum class DistributeType {
        FIXED, PERCENTAGE
    }

    enum class DistributeMethod {
        PROPORTIONALLY, EQUALLY
    }

    fun distributeExtraAmount(
        amountOrPercentage: Double,
        distributeType: DistributeType,
        distributeMethod: DistributeMethod
    ) {
        if (_members.value.isEmpty()) return
        
        val currentTotal = totalSplitAmount
        val extraAmount = if (distributeType == DistributeType.PERCENTAGE) {
            currentTotal * (amountOrPercentage / 100.0)
        } else {
            amountOrPercentage
        }
        
        if (Math.abs(extraAmount) < 0.001) return

        val count = _members.value.size
        
        _members.update { current ->
            var distributedTotal = 0.0
            
            val newMembers = current.map { member ->
                val addition = if (distributeMethod == DistributeMethod.PROPORTIONALLY) {
                    if (currentTotal > 0) (member.amount / currentTotal) * extraAmount else extraAmount / count
                } else {
                    extraAmount / count
                }
                
                val roundedAddition = floor(addition * 100) / 100
                distributedTotal += roundedAddition
                
                member.copy(amount = Math.round((member.amount + roundedAddition) * 100) / 100.0)
            }.toMutableList()
            
            // Handle remainder
            val remainder = Math.round((extraAmount - distributedTotal) * 100) / 100.0
            if (remainder > 0.0) {
                // Add remainder to the last non-Me member
                val nonMeIndices = newMembers.indices.filter { newMembers[it].contactId != TransactionSplitEntity.ME_CONTACT_ID }
                val absorberIndex = nonMeIndices.lastOrNull() ?: newMembers.indices.last
                
                newMembers[absorberIndex] = newMembers[absorberIndex].copy(
                    amount = Math.round((newMembers[absorberIndex].amount + remainder) * 100) / 100.0
                )
            }
            
            newMembers
        }
    }

    /** Total amount currently assigned across all members */
    val totalSplitAmount: Double
        get() = _members.value.sumOf { it.amount }
}
