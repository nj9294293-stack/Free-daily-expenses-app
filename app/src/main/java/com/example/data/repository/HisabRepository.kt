package com.example.data.repository

import com.example.data.local.CategoryEntity
import com.example.data.local.DefaultCategories
import com.example.data.local.ExpenseEntity
import com.example.data.local.HisabDao
import com.example.data.local.MonthlyBudgetEntity
import com.example.data.model.PaymentMode
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class RestoreResult(
    val expensesRestored: Int,
    val categoriesRestored: Int,
    val budgetsRestored: Int
)

class HisabRepository(private val dao: HisabDao) {
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val expenses: Flow<List<ExpenseEntity>> = dao.observeAllExpenses()
    val budgets: Flow<List<MonthlyBudgetEntity>> = dao.observeAllBudgets()

    suspend fun ensureDefaultCategories() = withContext(Dispatchers.IO) {
        val existing = dao.getAllCategoriesOnce()
        if (existing.isEmpty()) {
            dao.insertCategories(DefaultCategories.items)
        }
    }

    suspend fun addExpense(
        amount: Double,
        categoryId: String,
        paymentMode: PaymentMode,
        dateIso: String,
        note: String
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.insertExpense(
            ExpenseEntity(
                amount = amount,
                categoryId = categoryId,
                paymentMode = paymentMode.id,
                dateIso = dateIso,
                note = note.trim(),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateExpense(expense: ExpenseEntity) = withContext(Dispatchers.IO) {
        dao.updateExpense(expense.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun restoreSingleExpense(expense: ExpenseEntity) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = dao.getExpenseBySyncId(expense.syncId)
        if (existing != null) {
            dao.restoreExpenseById(existing.id, updatedAt = now)
        } else {
            dao.insertExpense(expense.copy(isDeleted = false, updatedAt = now))
        }
    }

    suspend fun deleteExpense(id: Long) = withContext(Dispatchers.IO) {
        dao.softDeleteExpenseById(id, updatedAt = System.currentTimeMillis())
    }

    suspend fun duplicateExpense(expense: ExpenseEntity): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.insertExpense(
            expense.copy(
                id = 0,
                syncId = UUID.randomUUID().toString(),
                dateIso = DateUtils.todayIso(),
                createdAt = now,
                updatedAt = now,
                isDeleted = false
            )
        )
    }

    suspend fun addCustomCategory(name: String, iconKey: String, colorHex: Long): CategoryEntity =
        withContext(Dispatchers.IO) {
            val existing = dao.getAllCategoriesOnce()
            val maxSort = existing.maxOfOrNull { it.sortOrder } ?: 8
            val slug = name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").take(18)
            val id = "custom_${slug}_${UUID.randomUUID().toString().take(4)}"
            val entity = CategoryEntity(
                id = id,
                name = name.trim(),
                iconKey = iconKey,
                colorHex = colorHex,
                isCustom = true,
                sortOrder = maxSort + 1
            )
            dao.insertCategory(entity)
            entity
        }

    suspend fun setMonthlyBudget(yearMonth: String, amount: Double) = withContext(Dispatchers.IO) {
        dao.upsertBudget(MonthlyBudgetEntity(yearMonth = yearMonth, amount = amount.coerceAtLeast(0.0)))
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        dao.clearAllUserData()
        dao.insertCategories(DefaultCategories.items)
    }

    suspend fun loadSampleData() = withContext(Dispatchers.IO) {
        ensureDefaultCategories()
        val now = System.currentTimeMillis()
        val curYm = DateUtils.currentYearMonth()
        val prevYm = DateUtils.shiftYearMonth(curYm, -1)

        val sampleExpenses = mutableListOf<ExpenseEntity>()
        val entries = listOf(
            // Today & recent days
            SampleRow(0, 180.0, "food", PaymentMode.UPI, "Morning chai, poha & bun maska", 9),
            SampleRow(0, 645.0, "groceries", PaymentMode.UPI, "Fresh vegetables, milk & paneer", 12),
            SampleRow(0, 220.0, "fuel", PaymentMode.CASH, "CNG top-up auto / scooter", 15),
            SampleRow(1, 1480.0, "food", PaymentMode.CARD, "Family dinner at Spice Courtyard", 20),
            SampleRow(1, 350.0, "travel", PaymentMode.UPI, "Metro card recharge & toll", 11),
            SampleRow(2, 2450.0, "groceries", PaymentMode.CARD, "Monthly ration — atta, dal, oil, rice", 18),
            SampleRow(2, 299.0, "bills", PaymentMode.UPI, "Jio mobile recharge", 10),
            SampleRow(3, 1850.0, "fuel", PaymentMode.CARD, "Full tank petrol highway run", 8),
            SampleRow(3, 520.0, "medical", PaymentMode.UPI, "Pharmacy — vitamins & cold meds", 17),
            SampleRow(4, 3299.0, "shopping", PaymentMode.CARD, "Running shoes sale order", 14),
            SampleRow(4, 140.0, "food", PaymentMode.CASH, "Office lunch thali", 13),
            SampleRow(5, 4200.0, "bills", PaymentMode.BANK_TRANSFER, "Electricity & broadband bill", 9),
            SampleRow(6, 950.0, "work", PaymentMode.UPI, "Printer ink & A4 paper bundle", 16),
            SampleRow(6, 260.0, "misc", PaymentMode.CASH, "Parcel courier & packing tape", 18),
            SampleRow(7, 780.0, "food", PaymentMode.UPI, "Weekend biryani & lassi", 21),
            SampleRow(8, 1120.0, "groceries", PaymentMode.UPI, "Fruits, dry fruits & curd", 10),
            SampleRow(9, 1650.0, "travel", PaymentMode.UPI, "FASTag recharge & parking", 7),
            SampleRow(10, 480.0, "medical", PaymentMode.CASH, "Routine checkup copay", 11),
            SampleRow(11, 2100.0, "work", PaymentMode.BANK_TRANSFER, "Client coffee & workspace pass", 15),
            SampleRow(12, 1340.0, "shopping", PaymentMode.UPI, "Home organizer & LED bulbs", 19),
            SampleRow(14, 890.0, "bills", PaymentMode.UPI, "LPG cylinder booking", 9),
            SampleRow(15, 560.0, "food", PaymentMode.UPI, "Filter coffee & south Indian lunch", 13),
            SampleRow(17, 1550.0, "fuel", PaymentMode.CARD, "Petrol refill", 18),
            SampleRow(18, 2850.0, "groceries", PaymentMode.UPI, "Supermarket monthly stock", 11),
            SampleRow(19, 410.0, "misc", PaymentMode.CASH, "Haircut & grooming", 17)
        )

        entries.forEachIndexed { idx, row ->
            val dateIso = DateUtils.daysAgoIso(row.daysAgo)
            val baseMillis = DateUtils.epochMillisFromDate(dateIso)
            val createdAt = (baseMillis + row.hourOfDay * 3600_000L + idx * 60_000L).coerceAtMost(now)
            sampleExpenses.add(
                ExpenseEntity(
                    amount = row.amount,
                    categoryId = row.categoryId,
                    paymentMode = row.mode.id,
                    dateIso = dateIso,
                    note = row.note,
                    createdAt = createdAt,
                    updatedAt = createdAt
                )
            )
        }

        // Also seed a few previous month items so month switching feels alive immediately
        listOf(
            ExpenseEntity(amount = 3800.0, categoryId = "bills", paymentMode = PaymentMode.BANK_TRANSFER.id, dateIso = "$prevYm-04", note = "Electricity & fiber bill", createdAt = now - 35L * 86400_000L),
            ExpenseEntity(amount = 2900.0, categoryId = "groceries", paymentMode = PaymentMode.UPI.id, dateIso = "$prevYm-08", note = "Monthly kitchen ration", createdAt = now - 32L * 86400_000L),
            ExpenseEntity(amount = 1750.0, categoryId = "fuel", paymentMode = PaymentMode.CARD.id, dateIso = "$prevYm-12", note = "Full tank petrol", createdAt = now - 29L * 86400_000L),
            ExpenseEntity(amount = 1420.0, categoryId = "food", paymentMode = PaymentMode.UPI.id, dateIso = "$prevYm-16", note = "Anniversary dinner", createdAt = now - 26L * 86400_000L),
            ExpenseEntity(amount = 2200.0, categoryId = "shopping", paymentMode = PaymentMode.CARD.id, dateIso = "$prevYm-21", note = "Winter jacket", createdAt = now - 23L * 86400_000L),
            ExpenseEntity(amount = 980.0, categoryId = "medical", paymentMode = PaymentMode.CASH.id, dateIso = "$prevYm-24", note = "Dental scaling", createdAt = now - 21L * 86400_000L)
        ).let { sampleExpenses.addAll(it) }

        dao.insertExpenses(sampleExpenses)
        dao.upsertBudget(MonthlyBudgetEntity(curYm, 40000.0))
        dao.upsertBudget(MonthlyBudgetEntity(prevYm, 35000.0))
    }

    suspend fun exportCsv(): String = withContext(Dispatchers.IO) {
        val cats = dao.getAllCategoriesOnce().associateBy { it.id }
        val allExpenses = dao.getAllExpensesOnce()
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel properly renders the ₹ symbol and Unicode text
        sb.append('\uFEFF')
        sb.appendLine("Date,Time,Category,Payment Mode,Amount (INR),Note")
        allExpenses.forEach { e ->
            val catName = cats[e.categoryId]?.name ?: "Misc"
            val modeLabel = PaymentMode.fromId(e.paymentMode).label
            val timeStr = DateUtils.formatTime(e.createdAt)
            val amountStr = String.format(java.util.Locale.ENGLISH, "%.2f", e.amount)
            sb.appendLine(
                listOf(
                    csvEscape(e.dateIso),
                    csvEscape(timeStr),
                    csvEscape(catName),
                    csvEscape(modeLabel),
                    amountStr,
                    csvEscape(e.note)
                ).joinToString(",")
            )
        }
        sb.toString()
    }

    suspend fun exportJsonBackup(): String = withContext(Dispatchers.IO) {
        val categoriesList = dao.getAllCategoriesOnce()
        val expensesList = dao.getAllExpensesOnce()
        val budgetsList = dao.getAllBudgetsOnce()

        val root = JSONObject().apply {
            put("app", "Hisab")
            put("schemaVersion", 1)
            put("exportedAt", System.currentTimeMillis())

            put("categories", JSONArray().apply {
                categoriesList.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("iconKey", c.iconKey)
                        put("colorHex", c.colorHex)
                        put("isCustom", c.isCustom)
                        put("sortOrder", c.sortOrder)
                    })
                }
            })

            put("expenses", JSONArray().apply {
                expensesList.forEach { e ->
                    put(JSONObject().apply {
                        put("syncId", e.syncId)
                        put("amount", e.amount)
                        put("categoryId", e.categoryId)
                        put("paymentMode", e.paymentMode)
                        put("dateIso", e.dateIso)
                        put("note", e.note)
                        put("createdAt", e.createdAt)
                        put("updatedAt", e.updatedAt)
                    })
                }
            })

            put("budgets", JSONArray().apply {
                budgetsList.forEach { b ->
                    put(JSONObject().apply {
                        put("yearMonth", b.yearMonth)
                        put("amount", b.amount)
                    })
                }
            })
        }
        root.toString(2)
    }

    suspend fun restoreJsonBackup(jsonText: String): Result<RestoreResult> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonText)
            val categoriesArray = root.optJSONArray("categories") ?: JSONArray()
            val expensesArray = root.optJSONArray("expenses")
                ?: error("Invalid backup file: missing expenses list.")
            val budgetsArray = root.optJSONArray("budgets") ?: JSONArray()

            val parsedCategories = buildList {
                for (i in 0 until categoriesArray.length()) {
                    val obj = categoriesArray.getJSONObject(i)
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                    add(
                        CategoryEntity(
                            id = id,
                            name = name,
                            iconKey = obj.optString("iconKey", "misc"),
                            colorHex = obj.optLong("colorHex", 0xFF64748BL),
                            isCustom = obj.optBoolean("isCustom", false),
                            sortOrder = obj.optInt("sortOrder", i)
                        )
                    )
                }
            }

            val parsedExpenses = buildList {
                for (i in 0 until expensesArray.length()) {
                    val obj = expensesArray.getJSONObject(i)
                    val amount = obj.optDouble("amount", Double.NaN)
                    if (amount.isNaN() || amount <= 0.0) continue
                    val dateIso = obj.optString("dateIso").takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
                        ?: DateUtils.todayIso()
                    val now = System.currentTimeMillis()
                    val syncId = obj.optString("syncId").takeIf { it.isNotBlank() }
                        ?: UUID.randomUUID().toString()
                    add(
                        ExpenseEntity(
                            id = 0,
                            syncId = syncId,
                            amount = amount,
                            categoryId = obj.optString("categoryId", "misc"),
                            paymentMode = obj.optString("paymentMode", PaymentMode.UPI.id),
                            dateIso = dateIso,
                            note = obj.optString("note", ""),
                            createdAt = obj.optLong("createdAt", now),
                            updatedAt = obj.optLong("updatedAt", now),
                            isDeleted = false
                        )
                    )
                }
            }

            val parsedBudgets = buildList {
                for (i in 0 until budgetsArray.length()) {
                    val obj = budgetsArray.getJSONObject(i)
                    val ym = obj.optString("yearMonth").takeIf { it.matches(Regex("\\d{4}-\\d{2}")) }
                        ?: continue
                    val amt = obj.optDouble("amount", Double.NaN)
                    if (amt.isNaN() || amt < 0.0) continue
                    add(MonthlyBudgetEntity(yearMonth = ym, amount = amt))
                }
            }

            dao.restoreFullBackup(
                categories = parsedCategories,
                expenses = parsedExpenses,
                budgets = parsedBudgets
            )

            RestoreResult(
                expensesRestored = parsedExpenses.size,
                categoriesRestored = parsedCategories.count { it.isCustom },
                budgetsRestored = parsedBudgets.size
            )
        }
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    private data class SampleRow(
        val daysAgo: Int,
        val amount: Double,
        val categoryId: String,
        val mode: PaymentMode,
        val note: String,
        val hourOfDay: Int
    )
}
