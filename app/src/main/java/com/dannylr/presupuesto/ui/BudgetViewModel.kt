package com.dannylr.presupuesto.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dannylr.presupuesto.data.AccountEntity
import com.dannylr.presupuesto.data.AppDatabase
import com.dannylr.presupuesto.data.CategoryEntity
import com.dannylr.presupuesto.data.DebtEntity
import com.dannylr.presupuesto.data.ExpenseEntity
import com.dannylr.presupuesto.data.ExpenseParser
import com.dannylr.presupuesto.data.ParsedExpense
import com.dannylr.presupuesto.data.RecurringExpenseEntity
import com.dannylr.presupuesto.data.SavingsGoalEntity
import com.dannylr.presupuesto.data.SettingsRepository
import com.dannylr.presupuesto.data.currentMonthKey
import com.dannylr.presupuesto.data.currencySymbolFor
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
    val allExpenses: List<ExpenseEntity> = emptyList(),
    val monthKey: String = currentMonthKey(),
    val watchedPackages: Set<String> = emptySet(),
    val debts: List<DebtEntity> = emptyList(),
    val recurringExpenses: List<RecurringExpenseEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val appLockEnabled: Boolean = false,
    val mainCurrencyCode: String = "GTQ"
) {
    val mainCurrencySymbol: String get() = currencySymbolFor(mainCurrencyCode)
    val totalPct: Int get() = categories.sumOf { it.pct }
    val totalSpent: Double get() = expenses.sumOf { it.amount }
    val totalLeft: Double get() = income - totalSpent
    val totalDebtRemaining: Double get() = debts.sumOf { it.remaining }

    fun spentFor(categoryId: String): Double =
        expenses.filter { it.categoryId == categoryId }.sumOf { it.amount }

    fun budgetFor(category: CategoryEntity): Double = income * category.pct / 100.0

    /** Total gastado por mes, de más antiguo a más reciente, para la pantalla de Historial. */
    fun spentByMonth(lastN: Int = 6): List<Pair<String, Double>> =
        allExpenses.groupBy { it.monthKey }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .toList()
            .sortedBy { (monthKey, _) -> monthKey.sortableMonthKey() }
            .takeLast(lastN)

    private fun String.sortableMonthKey(): Int {
        val parts = split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return y * 100 + m
    }
}

class BudgetViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val settings = SettingsRepository(application)

    // Los gastos del mes dependen del mes actual: cuando cambia (p.ej. "empezar mes nuevo"),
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
        db.debtDao().observeAll(),
        db.recurringExpenseDao().observeAll(),
        db.savingsGoalDao().observeAll(),
        db.accountDao().observeAll(),
        settings.appLockEnabled,
        db.expenseDao().observeAllExpenses(),
        settings.mainCurrencyCode
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        BudgetUiState(
            income = values[0] as Float,
            categories = values[1] as List<CategoryEntity>,
            monthKey = values[2] as String,
            watchedPackages = values[3] as Set<String>,
            expenses = values[4] as List<ExpenseEntity>,
            debts = values[5] as List<DebtEntity>,
            recurringExpenses = values[6] as List<RecurringExpenseEntity>,
            savingsGoals = values[7] as List<SavingsGoalEntity>,
            accounts = values[8] as List<AccountEntity>,
            appLockEnabled = values[9] as Boolean,
            allExpenses = values[10] as List<ExpenseEntity>,
            mainCurrencyCode = values[11] as String
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BudgetUiState())

    init {
        // Cada vez que cambian los gastos recurrentes activos o el mes, generamos
        // automáticamente los que falten para el mes actual (si no se habían creado ya).
        viewModelScope.launch {
            combine(settings.monthKey, db.recurringExpenseDao().observeAll()) { monthKey, items ->
                monthKey to items.filter { it.active }
            }.collect { (monthKey, items) ->
                items.forEach { item ->
                    val existing = db.expenseDao().findByRecurringAndMonth(item.id, monthKey)
                    if (existing == null) {
                        db.expenseDao().insert(
                            ExpenseEntity(
                                amount = item.amount,
                                categoryId = item.categoryId,
                                desc = item.name,
                                timestamp = System.currentTimeMillis(),
                                monthKey = monthKey,
                                recurringSourceId = item.id
                            )
                        )
                    }
                }
            }
        }
    }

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

    fun addManualExpense(amount: Double, categoryId: String, desc: String, accountId: Long? = null) {
        if (amount <= 0) return
        viewModelScope.launch {
            val monthKey = settings.monthKey.first()
            db.expenseDao().insert(
                ExpenseEntity(
                    amount = amount,
                    categoryId = categoryId,
                    desc = desc,
                    timestamp = System.currentTimeMillis(),
                    monthKey = monthKey,
                    accountId = accountId
                )
            )
        }
    }

    fun removeExpense(expense: ExpenseEntity) {
        viewModelScope.launch { db.expenseDao().delete(expense) }
    }

    /** Reemplaza monto/categoría/descripción/cuenta de un gasto ya existente. */
    fun updateExpense(expense: ExpenseEntity, amount: Double, categoryId: String, desc: String, accountId: Long? = expense.accountId) {
        if (amount <= 0) return
        viewModelScope.launch {
            db.expenseDao().update(expense.copy(amount = amount, categoryId = categoryId, desc = desc, accountId = accountId))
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

    // ---- Gastos recurrentes ----

    fun addRecurringExpense(name: String, amount: Double, categoryId: String, dayOfMonth: Int) {
        if (name.isBlank() || amount <= 0) return
        viewModelScope.launch {
            db.recurringExpenseDao().insert(
                RecurringExpenseEntity(
                    name = name,
                    amount = amount,
                    categoryId = categoryId,
                    dayOfMonth = dayOfMonth.coerceIn(1, 28)
                )
            )
        }
    }

    fun setRecurringActive(item: RecurringExpenseEntity, active: Boolean) {
        viewModelScope.launch { db.recurringExpenseDao().update(item.copy(active = active)) }
    }

    fun deleteRecurringExpense(item: RecurringExpenseEntity) {
        viewModelScope.launch { db.recurringExpenseDao().delete(item) }
    }

    // ---- Metas de ahorro ----

    fun addSavingsGoal(name: String, targetAmount: Double) {
        if (name.isBlank() || targetAmount <= 0) return
        viewModelScope.launch {
            db.savingsGoalDao().insert(SavingsGoalEntity(name = name, targetAmount = targetAmount))
        }
    }

    fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch { db.savingsGoalDao().delete(goal) }
    }

    fun registerGoalDeposit(goal: SavingsGoalEntity, amount: Double) {
        if (amount <= 0) return
        viewModelScope.launch {
            val newSaved = (goal.savedAmount + amount).coerceAtMost(goal.targetAmount)
            db.savingsGoalDao().update(goal.copy(savedAmount = newSaved))
        }
    }

    // ---- Cuentas ----

    fun addAccount(name: String, type: String, currencyCode: String = "GTQ", initialBalance: Double = 0.0) {
        if (name.isBlank()) return
        viewModelScope.launch {
            db.accountDao().insert(
                AccountEntity(name = name, type = type, currencyCode = currencyCode, balance = initialBalance)
            )
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch { db.accountDao().delete(account) }
    }

    /** Actualiza el saldo que el usuario registra a mano para una cuenta (débito/crédito). */
    fun updateAccountBalance(account: AccountEntity, newBalance: Double) {
        viewModelScope.launch { db.accountDao().update(account.copy(balance = newBalance)) }
    }

    /** Total gastado este mes por cada cuenta (los gastos sin cuenta asignada no entran). */
    fun spentByAccount(): Map<Long, Double> =
        uiState.value.expenses.filter { it.accountId != null }
            .groupBy { it.accountId!! }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

    // ---- Ajustes ----

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setAppLockEnabled(enabled) }
    }

    fun setMainCurrencyCode(code: String) {
        viewModelScope.launch { settings.setMainCurrencyCode(code) }
    }
}
