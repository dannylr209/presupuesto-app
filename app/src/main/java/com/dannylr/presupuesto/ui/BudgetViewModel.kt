package com.dannylr.presupuesto.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dannylr.presupuesto.data.AppDatabase
import com.dannylr.presupuesto.data.CategoryEntity
import com.dannylr.presupuesto.data.DebtEntity
import com.dannylr.presupuesto.data.ExpenseEntity
import com.dannylr.presupuesto.data.ExpenseParser
import com.dannylr.presupuesto.data.ParsedExpense
import com.dannylr.presupuesto.data.SettingsRepository
import com.dannylr.presupuesto.data.currentMonthKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BudgetUiState(
    val income: Float = 0f,
    val categories: List<CategoryEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val monthKey: String = currentMonthKey(),
    val watchedPackages: Set<String> = emptySet(),
    val debts: List<DebtEntity> = emptyList()
) {
    val totalPct: Int get() = categories.sumOf { it.pct }
    val totalSpent: Double get() = expenses.sumOf { it.amount }
    val totalLeft: Double get() = income - totalSpent
    val totalDebtRemaining: Double get() = debts.sumOf { it.remaining }

    fun spentFor(categoryId: String): Double =
        expenses.filter { it.categoryId == categoryId }.sumOf { it.amount }

    fun budgetFor(category: CategoryEntity): Double = income * category.pct / 100.0
}

class BudgetViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val settings = SettingsRepository(application)

    // Los gastos dependen del mes actual: cuando el mes cambia (p.ej. "empezar mes nuevo"),
    // cambiamos de query con flatMapLatest para seguir viviendo en el mes correcto.
    private val expensesFlow = settings.monthKey.flatMapLatest { monthKey ->
        db.expenseDao().observeByMonth(monthKey)
    }

    val uiState: StateFlow<BudgetUiState> = combine(
        settings.income,
        db.categoryDao().observeAll(),
        settings.monthKey,
        settings.watchedPackages,
        expensesFlow,
        db.debtDao().observeAll()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        BudgetUiState(
            income = values[0] as Float,
            categories = values[1] as List<CategoryEntity>,
            monthKey = values[2] as String,
            watchedPackages = values[3] as Set<String>,
            expenses = values[4] as List<ExpenseEntity>,
            debts = values[5] as List<DebtEntity>
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BudgetUiState())

    fun setIncome(value: Float) {
        viewModelScope.launch { settings.setIncome(value) }
    }

    fun updateCategoryPct(category: CategoryEntity, newPct: Int) {
        viewModelScope.launch {
            db.categoryDao().update(category.copy(pct = newPct))
        }
    }

    fun addCategory(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val existing = db.categoryDao().observeAll().first()
            val colors = listOf("#4ADE80", "#60A5FA", "#FBBF24", "#A78BFA", "#34D399", "#F87171", "#F472B6", "#38BDF8")
            val color = colors[existing.size % colors.size]
            db.categoryDao().insertAll(
                listOf(
                    CategoryEntity(
                        id = "cat_${System.currentTimeMillis()}",
                        name = name,
                        pct = 0,
                        colorHex = color,
                        keywords = "",
                        sortOrder = existing.size
                    )
                )
            )
        }
    }

    fun removeCategory(category: CategoryEntity) {
        viewModelScope.launch { db.categoryDao().delete(category) }
    }

    fun addManualExpense(amount: Double, categoryId: String, desc: String) {
        if (amount <= 0) return
        viewModelScope.launch {
            val monthKey = settings.monthKey.first()
            db.expenseDao().insert(
                ExpenseEntity(
                    amount = amount,
                    categoryId = categoryId,
                    desc = desc,
                    timestamp = System.currentTimeMillis(),
                    monthKey = monthKey
                )
            )
        }
    }

    fun removeExpense(expense: ExpenseEntity) {
        viewModelScope.launch { db.expenseDao().delete(expense) }
    }

    /** Reemplaza monto/categoría/descripción de un gasto ya existente. */
    fun updateExpense(expense: ExpenseEntity, amount: Double, categoryId: String, desc: String) {
        if (amount <= 0) return
        viewModelScope.launch {
            db.expenseDao().update(expense.copy(amount = amount, categoryId = categoryId, desc = desc))
        }
    }

    fun parseNotificationText(text: String): ParsedExpense? {
        val categories = uiState.value.categories
        return ExpenseParser.parse(text, categories)
    }

    fun confirmParsedExpense(parsed: ParsedExpense, categoryId: String) {
        addManualExpense(parsed.amount, categoryId, parsed.merchant ?: "")
    }

    fun startNewMonth() {
        viewModelScope.launch {
            settings.setMonthKey(currentMonthKey())
        }
    }

    fun resetAll() {
        viewModelScope.launch {
            db.expenseDao().deleteAll()
            settings.setIncome(0f)
            settings.setMonthKey(currentMonthKey())
        }
    }

    fun setWatchedPackages(packages: Set<String>) {
        viewModelScope.launch { settings.setWatchedPackages(packages) }
    }

    // ---- Deudas ----

    fun addDebt(name: String, totalAmount: Double, monthlyPayment: Double, dueDay: Int, notes: String) {
        if (name.isBlank() || totalAmount <= 0) return
        viewModelScope.launch {
            db.debtDao().insert(
                DebtEntity(
                    name = name,
                    totalAmount = totalAmount,
                    paidAmount = 0.0,
                    monthlyPayment = monthlyPayment,
                    dueDay = dueDay,
                    notes = notes
                )
            )
        }
    }

    fun deleteDebt(debt: DebtEntity) {
        viewModelScope.launch { db.debtDao().delete(debt) }
    }

    /**
     * Registra un abono a una deuda: suma al monto pagado y, opcionalmente,
     * también lo agrega como gasto del mes en la categoría "Deudas".
     */
    fun registerDebtPayment(debt: DebtEntity, amount: Double, alsoLogAsExpense: Boolean) {
        if (amount <= 0) return
        viewModelScope.launch {
            val newPaid = (debt.paidAmount + amount).coerceAtMost(debt.totalAmount)
            db.debtDao().update(debt.copy(paidAmount = newPaid))

            if (alsoLogAsExpense) {
                val monthKey = settings.monthKey.first()
                db.expenseDao().insert(
                    ExpenseEntity(
                        amount = amount,
                        categoryId = "deudas",
                        desc = "Abono: ${debt.name}",
                        timestamp = System.currentTimeMillis(),
                        monthKey = monthKey
                    )
                )
            }
        }
    }
}
