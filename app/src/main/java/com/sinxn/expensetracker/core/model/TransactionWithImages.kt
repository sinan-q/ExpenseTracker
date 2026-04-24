package com.sinxn.expensetracker.core.model

import androidx.room.Embedded
import androidx.room.Relation

data class TransactionWithImages(
    @Embedded val transaction: TransactionEntity,
    val accountName: String? = null,
    @Relation(
        parentColumn = "id",
        entityColumn = "transactionId"
    )
    val images: List<TransactionImageEntity>
)
