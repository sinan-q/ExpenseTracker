package com.sinxn.expensetracker.core.model

import androidx.room.Embedded
import androidx.room.Relation

data class TransactionWithImages(
    @Embedded val transaction: TransactionEntity,
    val accountName: String? = null,
    val merchantDisplayName: String? = null,
    val categoryName: String? = null,
    val categoryColor: String? = null,
    val merchantDefaultCategoryName: String? = null,
    val merchantDefaultCategoryColor: String? = null,
    @Relation(
        parentColumn = "id",
        entityColumn = "transactionId"
    )
    val images: List<TransactionImageEntity>
)
