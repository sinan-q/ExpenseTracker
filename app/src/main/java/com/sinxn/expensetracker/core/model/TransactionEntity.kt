package com.sinxn.expensetracker.core.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [androidx.room.Index(value = ["smsId"], unique = true)]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val smsId: String? = null,

    // Extracted from SMS
    val amount: Double,
    val merchantName: String,
    val accountNumber: String? = null,
    val timestamp: Long, // Epoch millis
    val rawSmsBody: String, // Kept for debugging/re-parsing later if needed

    // Enriched by user or background services
    val notes: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationAddress: String? = null, // Geocoded address if available

    // Internal state
    val isReviewed: Boolean = false // True once user taps notification and views it
)
