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
        ),
        ForeignKey(
            entity = MerchantEntity::class,
            parentColumns = ["id"],
            childColumns = ["merchantId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["smsId"], unique = true),
        Index(value = ["regexTemplateId"]),
        Index(value = ["merchantId"]),
        Index(value = ["categoryId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val smsId: String? = null,

    // Extracted from SMS
    val amount: Double,
    val rawMerchantName: String? = null, // Renamed from merchantName
    val accountNumber: String? = null,
    val regexTemplateId: Long? = null,
    val timestamp: Long, // Epoch millis
    val rawSmsBody: String, // Kept for debugging/re-parsing later if needed

    // Relations
    val merchantId: Long? = null,
    val categoryId: Long? = null,

    // Enriched by user or background services
    val notes: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationAddress: String? = null, // Geocoded address if available

    // Internal state
    val isReviewed: Boolean = false // True once user taps notification and views it
)
