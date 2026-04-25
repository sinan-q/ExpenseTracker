package com.sinxn.expensetracker.core.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val firstName: String,
    val lastName: String? = null,
    val lastUsedTimestamp: Long = System.currentTimeMillis()
)
