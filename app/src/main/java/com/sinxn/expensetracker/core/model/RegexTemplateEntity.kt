package com.sinxn.expensetracker.core.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "regex_templates")
data class RegexTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bankName: String, // e.g., "HDFC", "Google Pay"
    val regexPattern: String,
    val isActive: Boolean = true
)
