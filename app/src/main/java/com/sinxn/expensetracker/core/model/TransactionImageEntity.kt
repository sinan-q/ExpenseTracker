package com.sinxn.expensetracker.core.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transaction_images",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE // If transaction is deleted, delete image refs
        )
    ],
    indices = [Index("transactionId")]
)
data class TransactionImageEntity(
    @PrimaryKey(autoGenerate = true) val imageId: Long = 0,
    val transactionId: Long,
    val imagePath: String, // Path to internal storage file
    val addedTimestamp: Long
)
