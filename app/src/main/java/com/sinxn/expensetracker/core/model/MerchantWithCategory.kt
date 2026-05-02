package com.sinxn.expensetracker.core.model

import androidx.room.Embedded
import androidx.room.Relation

data class MerchantWithCategory(
    @Embedded val merchant: MerchantEntity,
    @Relation(
        parentColumn = "defaultCategoryId",
        entityColumn = "id"
    )
    val category: CategoryEntity? = null
)
