package com.sinxn.expensetracker.core.model

import androidx.room.Embedded
import androidx.room.Relation

data class SplitWithContact(
    @Embedded val split: TransactionSplitEntity,
    @Relation(
        parentColumn = "contactId",
        entityColumn = "id"
    )
    val contact: ContactEntity? = null
)
