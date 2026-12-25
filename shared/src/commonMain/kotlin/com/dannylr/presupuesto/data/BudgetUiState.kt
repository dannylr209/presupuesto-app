package com.dannylr.presupuesto.data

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

    /**
     * Igual que `spentByMonth`, pero devolviendo `MonthSpend` en vez de `Pair`: desde
     * Swift, un `Pair<String, Double>` genérico de Kotlin es incómodo de usar, así que
     * la pantalla de Historial de iOS usa esta versión.
     */
    fun spentByMonthList(lastN: Int = 6): List<MonthSpend> =
        spentByMonth(lastN).map { (monthKey, amount) -> MonthSpend(monthKey, amount) }

    private fun String.sortableMonthKey(): Int {
        val parts = split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return y * 100 + m
    }
}

data class MonthSpend(val monthKey: String, val amount: Double)
