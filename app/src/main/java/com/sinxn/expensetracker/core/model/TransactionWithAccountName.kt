package com.sinxn.expensetracker.core.model

import androidx.room.Embedded

data class TransactionWithAccountName(
    @Embedded val transaction: TransactionEntity,
    val accountName: String? = null
)
