package com.dannylr.presupuesto.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Toda la lógica de negocio de Presupuesto (categorías, gastos, deudas, metas,
 * recurrentes, cuentas, ajustes), sin nada específico de Android ni de iOS.
 *
 * - En Android, `BudgetViewModel` es un envoltorio delgado sobre esta clase.
 * - En iOS, Swift crea una instancia directamente (ver `iosApp`) y usa `watch(...)`
 *   (en `FlowBridge.kt`) para observar `uiState`.
 *
 * `scope` es quien controla cuánto viven las corrutinas internas: en Android es
 * `viewModelScope`, en iOS un `CoroutineScope` que vive mientras el `ObservableObject`
 * de SwiftUI esté en pantalla.
 */
class PresupuestoRepository(private val scope: CoroutineScope) {

    private val db = getAppDatabase()
    private val settings = SettingsRepository()

    // Los gastos del mes dependen del mes actual: cuando cambia (p.ej. "empezar mes
    // nuevo"), cambiamos de query con flatMapLatest para seguir viviendo en el mes correcto.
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
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), BudgetUiState())

    init {
        // Cada vez que cambian los gastos recurrentes activos o el mes, generamos
        // automáticamente los que falten para el mes actual (si no se habían creado ya).
        scope.launch {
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
                                timestamp = nowEpochMillis(),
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
        scope.launch { settings.setIncome(value) }
    }

    fun updateCategoryPct(category: CategoryEntity, newPct: Int) {
        scope.launch { db.categoryDao().update(category.copy(pct = newPct)) }
    }

    fun addCategory(name: String) {
        if (name.isBlank()) return
        scope.launch {
            val existing = db.categoryDao().observeAll().first()
            val colors = listOf("#4ADE80", "#60A5FA", "#FBBF24", "#A78BFA", "#34D399", "#F87171", "#F472B6", "#38BDF8")
            val color = colors[existing.size % colors.size]
            db.categoryDao().insertAll(
                listOf(
                    CategoryEntity(
                        id = "cat_${nowEpochMillis()}",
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
        scope.launch { db.categoryDao().delete(category) }
    }

    fun addManualExpense(amount: Double, categoryId: String, desc: String, accountId: Long? = null) {
        if (amount <= 0) return
        scope.launch {
            val monthKey = settings.monthKey.first()
            db.expenseDao().insert(
                ExpenseEntity(
                    amount = amount,
                    categoryId = categoryId,
                    desc = desc,
                    timestamp = nowEpochMillis(),
                    monthKey = monthKey,
                    accountId = accountId
                )
            )
        }
    }

    fun removeExpense(expense: ExpenseEntity) {
        scope.launch { db.expenseDao().delete(expense) }
    }

    /** Reemplaza monto/categoría/descripción/cuenta de un gasto ya existente. */
    fun updateExpense(expense: ExpenseEntity, amount: Double, categoryId: String, desc: String, accountId: Long? = expense.accountId) {
        if (amount <= 0) return
        scope.launch {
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
        scope.launch { settings.setMonthKey(currentMonthKey()) }
    }

    fun resetAll() {
        scope.launch {
            db.expenseDao().deleteAll()
            settings.setIncome(0f)
            settings.setMonthKey(currentMonthKey())
        }
    }

    fun setWatchedPackages(packages: Set<String>) {
        scope.launch { settings.setWatchedPackages(packages) }
    }

    // ---- Deudas ----

    fun addDebt(name: String, totalAmount: Double, monthlyPayment: Double, dueDay: Int, notes: String) {
        if (name.isBlank() || totalAmount <= 0) return
        scope.launch {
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
        scope.launch { db.debtDao().delete(debt) }
    }

    /**
     * Registra un abono a una deuda: suma al monto pagado y, opcionalmente,
     * también lo agrega como gasto del mes en la categoría "Deudas".
     */
    fun registerDebtPayment(debt: DebtEntity, amount: Double, alsoLogAsExpense: Boolean) {
        if (amount <= 0) return
        scope.launch {
            val newPaid = (debt.paidAmount + amount).coerceAtMost(debt.totalAmount)
            db.debtDao().update(debt.copy(paidAmount = newPaid))

            if (alsoLogAsExpense) {
                val monthKey = settings.monthKey.first()
                db.expenseDao().insert(
                    ExpenseEntity(
                        amount = amount,
                        categoryId = "deudas",
                        desc = "Abono: ${debt.name}",
                        timestamp = nowEpochMillis(),
                        monthKey = monthKey
                    )
                )
            }
        }
    }

    // ---- Gastos recurrentes ----

    fun addRecurringExpense(name: String, amount: Double, categoryId: String, dayOfMonth: Int) {
        if (name.isBlank() || amount <= 0) return
        scope.launch {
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
        scope.launch { db.recurringExpenseDao().update(item.copy(active = active)) }
    }

    fun deleteRecurringExpense(item: RecurringExpenseEntity) {
        scope.launch { db.recurringExpenseDao().delete(item) }
    }

    // ---- Metas de ahorro ----

    fun addSavingsGoal(name: String, targetAmount: Double) {
        if (name.isBlank() || targetAmount <= 0) return
        scope.launch { db.savingsGoalDao().insert(SavingsGoalEntity(name = name, targetAmount = targetAmount)) }
    }

    fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        scope.launch { db.savingsGoalDao().delete(goal) }
    }

    fun registerGoalDeposit(goal: SavingsGoalEntity, amount: Double) {
        if (amount <= 0) return
        scope.launch {
            val newSaved = (goal.savedAmount + amount).coerceAtMost(goal.targetAmount)
            db.savingsGoalDao().update(goal.copy(savedAmount = newSaved))
        }
    }

    // ---- Cuentas ----

    fun addAccount(name: String, type: String, currencyCode: String = "GTQ", initialBalance: Double = 0.0) {
        if (name.isBlank()) return
        scope.launch {
            db.accountDao().insert(AccountEntity(name = name, type = type, currencyCode = currencyCode, balance = initialBalance))
        }
    }

    fun deleteAccount(account: AccountEntity) {
        scope.launch { db.accountDao().delete(account) }
    }

    /** Actualiza el saldo que el usuario registra a mano para una cuenta (débito/crédito). */
    fun updateAccountBalance(account: AccountEntity, newBalance: Double) {
        scope.launch { db.accountDao().update(account.copy(balance = newBalance)) }
    }

    /** Total gastado este mes por cada cuenta (los gastos sin cuenta asignada no entran). */
    fun spentByAccount(): Map<Long, Double> =
        uiState.value.expenses.filter { it.accountId != null }
            .groupBy { it.accountId!! }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

    // ---- Ajustes ----

    fun setAppLockEnabled(enabled: Boolean) {
        scope.launch { settings.setAppLockEnabled(enabled) }
    }

    fun setMainCurrencyCode(code: String) {
        scope.launch { settings.setMainCurrencyCode(code) }
    }

    /** CSV de todo el historial (texto plano); cada plataforma decide cómo compartirlo. */
    fun exportCsv(): String {
        val state = uiState.value
        return CsvBuilder.build(state.allExpenses, state.categories, state.accounts)
    }
}
