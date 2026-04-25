package com.sinxn.expensetracker.core.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = RegexTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["regexTemplateId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["smsId"], unique = true),
        Index(value = ["regexTemplateId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val smsId: String? = null,

    // Extracted from SMS
    val amount: Double,
    val merchantName: String? = null,
    val accountNumber: String? = null,
    val regexTemplateId: Long? = null,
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
