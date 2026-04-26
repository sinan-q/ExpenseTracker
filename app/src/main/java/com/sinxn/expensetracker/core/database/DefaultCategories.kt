package com.sinxn.expensetracker.core.database

import com.sinxn.expensetracker.core.model.CategoryEntity

object DefaultCategories {
    fun getDefaults(): List<CategoryEntity> = listOf(
        CategoryEntity(name = "Food & Dining", colorHex = "#FF5722"),
        CategoryEntity(name = "Groceries", colorHex = "#4CAF50"),
        CategoryEntity(name = "Transportation", colorHex = "#2196F3"),
        CategoryEntity(name = "Shopping", colorHex = "#E91E63"),
        CategoryEntity(name = "Entertainment", colorHex = "#9C27B0"),
        CategoryEntity(name = "Bills & Utilities", colorHex = "#FFC107"),
        CategoryEntity(name = "Health & Fitness", colorHex = "#00BCD4"),
        CategoryEntity(name = "Travel", colorHex = "#3F51B5"),
        CategoryEntity(name = "Education", colorHex = "#FF9800"),
        CategoryEntity(name = "Personal Care", colorHex = "#8BC34A"),
        CategoryEntity(name = "Gifts & Donations", colorHex = "#F44336"),
        CategoryEntity(name = "Other", colorHex = "#9E9E9E")
    )
}
