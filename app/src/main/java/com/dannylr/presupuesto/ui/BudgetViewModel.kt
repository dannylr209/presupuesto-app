package com.dannylr.presupuesto.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dannylr.presupuesto.data.AccountEntity
import com.dannylr.presupuesto.data.BudgetUiState
import com.dannylr.presupuesto.data.CategoryEntity
import com.dannylr.presupuesto.data.DebtEntity
import com.dannylr.presupuesto.data.ExpenseEntity
import com.dannylr.presupuesto.data.ParsedExpense
import com.dannylr.presupuesto.data.PresupuestoRepository
import com.dannylr.presupuesto.data.RecurringExpenseEntity
import com.dannylr.presupuesto.data.SavingsGoalEntity
import kotlinx.coroutines.flow.StateFlow

/**
 * Envoltorio delgado sobre `PresupuestoRepository` (módulo `:shared`, compartido con
 * iOS): acá solo se adapta al ciclo de vida de Android (`AndroidViewModel`). Toda la
 * lógica de negocio real vive en el módulo compartido.
 */
class BudgetViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = PresupuestoRepository(viewModelScope)

    val uiState: StateFlow<BudgetUiState> get() = repo.uiState

    fun setIncome(value: Float) = repo.setIncome(value)
    fun updateCategoryPct(category: CategoryEntity, newPct: Int) = repo.updateCategoryPct(category, newPct)
    fun addCategory(name: String) = repo.addCategory(name)
    fun removeCategory(category: CategoryEntity) = repo.removeCategory(category)

    fun addManualExpense(amount: Double, categoryId: String, desc: String, accountId: Long? = null) =
        repo.addManualExpense(amount, categoryId, desc, accountId)

    fun removeExpense(expense: ExpenseEntity) = repo.removeExpense(expense)

    fun updateExpense(expense: ExpenseEntity, amount: Double, categoryId: String, desc: String, accountId: Long? = expense.accountId) =
        repo.updateExpense(expense, amount, categoryId, desc, accountId)

    fun parseNotificationText(text: String): ParsedExpense? = repo.parseNotificationText(text)
    fun confirmParsedExpense(parsed: ParsedExpense, categoryId: String) = repo.confirmParsedExpense(parsed, categoryId)
    fun startNewMonth() = repo.startNewMonth()
    fun resetAll() = repo.resetAll()
    fun setWatchedPackages(packages: Set<String>) = repo.setWatchedPackages(packages)

    // ---- Deudas ----
    fun addDebt(name: String, totalAmount: Double, monthlyPayment: Double, dueDay: Int, notes: String) =
        repo.addDebt(name, totalAmount, monthlyPayment, dueDay, notes)
    fun deleteDebt(debt: DebtEntity) = repo.deleteDebt(debt)
    fun registerDebtPayment(debt: DebtEntity, amount: Double, alsoLogAsExpense: Boolean) =
        repo.registerDebtPayment(debt, amount, alsoLogAsExpense)

    // ---- Gastos recurrentes ----
    fun addRecurringExpense(name: String, amount: Double, categoryId: String, dayOfMonth: Int) =
        repo.addRecurringExpense(name, amount, categoryId, dayOfMonth)
    fun setRecurringActive(item: RecurringExpenseEntity, active: Boolean) = repo.setRecurringActive(item, active)
    fun deleteRecurringExpense(item: RecurringExpenseEntity) = repo.deleteRecurringExpense(item)

    // ---- Metas de ahorro ----
    fun addSavingsGoal(name: String, targetAmount: Double) = repo.addSavingsGoal(name, targetAmount)
    fun deleteSavingsGoal(goal: SavingsGoalEntity) = repo.deleteSavingsGoal(goal)
    fun registerGoalDeposit(goal: SavingsGoalEntity, amount: Double) = repo.registerGoalDeposit(goal, amount)

    // ---- Cuentas ----
    fun addAccount(name: String, type: String, currencyCode: String = "GTQ", initialBalance: Double = 0.0) =
        repo.addAccount(name, type, currencyCode, initialBalance)
    fun deleteAccount(account: AccountEntity) = repo.deleteAccount(account)
    fun updateAccountBalance(account: AccountEntity, newBalance: Double) = repo.updateAccountBalance(account, newBalance)
    fun spentByAccount(): Map<Long, Double> = repo.spentByAccount()

    // ---- Ajustes ----
    fun setAppLockEnabled(enabled: Boolean) = repo.setAppLockEnabled(enabled)
    fun setMainCurrencyCode(code: String) = repo.setMainCurrencyCode(code)
}
