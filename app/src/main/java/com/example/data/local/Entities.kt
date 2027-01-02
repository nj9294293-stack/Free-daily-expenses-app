package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val isCustom: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["syncId"], unique = true)]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val categoryId: String,
    val paymentMode: String,
    val dateIso: String,
    val note: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncId: String = UUID.randomUUID().toString(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "monthly_budgets")
data class MonthlyBudgetEntity(
    @PrimaryKey val yearMonth: String,
    val amount: Double
)

object DefaultCategories {
    val items: List<CategoryEntity> = listOf(
        CategoryEntity("food", "Food & Dining", "restaurant", 0xFFEF4444L, false, 0),
        CategoryEntity("groceries", "Groceries", "groceries", 0xFF10B981L, false, 1),
        CategoryEntity("fuel", "Fuel & CNG", "fuel", 0xFFF59E0BL, false, 2),
        CategoryEntity("bills", "Bills & Recharge", "bills", 0xFF0EA5E9L, false, 3),
        CategoryEntity("travel", "Travel & Tolls", "travel", 0xFF8B5CF6L, false, 4),
        CategoryEntity("shopping", "Shopping", "shopping", 0xFFEC4899L, false, 5),
        CategoryEntity("medical", "Medical", "medical", 0xFF06B6D4L, false, 6),
        CategoryEntity("work", "Work/Shop", "work", 0xFF6366F1L, false, 7),
        CategoryEntity("misc", "Misc", "misc", 0xFF64748BL, false, 8)
    )
}
