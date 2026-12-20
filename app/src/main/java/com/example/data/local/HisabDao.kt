package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HisabDao {
    // Categories
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllCategoriesOnce(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomCategory(id: String)

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY dateIso DESC, createdAt DESC, id DESC")
    fun observeAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY dateIso DESC, createdAt DESC, id DESC")
    suspend fun getAllExpensesOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Long)

    @Query("DELETE FROM expenses")
    suspend fun deleteAllExpenses()

    // Budgets
    @Query("SELECT * FROM monthly_budgets")
    fun observeAllBudgets(): Flow<List<MonthlyBudgetEntity>>

    @Query("SELECT * FROM monthly_budgets")
    suspend fun getAllBudgetsOnce(): List<MonthlyBudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(budget: MonthlyBudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudgets(budgets: List<MonthlyBudgetEntity>)

    @Query("DELETE FROM monthly_budgets")
    suspend fun deleteAllBudgets()

    @Query("DELETE FROM categories WHERE isCustom = 1")
    suspend fun deleteAllCustomCategories()

    @Transaction
    suspend fun clearAllUserData() {
        deleteAllExpenses()
        deleteAllBudgets()
        deleteAllCustomCategories()
    }

    @Transaction
    suspend fun restoreFullBackup(
        categories: List<CategoryEntity>,
        expenses: List<ExpenseEntity>,
        budgets: List<MonthlyBudgetEntity>
    ) {
        deleteAllExpenses()
        deleteAllBudgets()
        deleteAllCustomCategories()
        insertCategories(DefaultCategories.items)
        if (categories.isNotEmpty()) insertCategories(categories)
        if (expenses.isNotEmpty()) insertExpenses(expenses)
        if (budgets.isNotEmpty()) upsertBudgets(budgets)
    }
}
