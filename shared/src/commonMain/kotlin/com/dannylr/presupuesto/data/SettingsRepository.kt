package com.dannylr.presupuesto.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
// kotlinx.datetime.Clock es un typealias deprecado hacia kotlin.time.Clock, pero no
// expone bien el companion `System` a través del alias — importamos el de verdad.
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

object SettingsKeys {
    const val INCOME = "income"
    const val MONTH_KEY = "month_key"
    const val WATCHED_PACKAGES = "watched_packages"
    const val APP_LOCK_ENABLED = "app_lock_enabled"
    const val MAIN_CURRENCY_CODE = "main_currency_code"
}

/** "yyyy-M" -- a qué mes pertenece un gasto, para poder filtrar y empezar "mes nuevo". */
fun currentMonthKey(): String {
    val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    return "${now.year}-${now.monthNumber}"
}

/**
 * Ajustes simples de la app (ingreso, mes actual, apps vigiladas, bloqueo, moneda
 * principal), expuestos como StateFlow para que la UI reaccione a los cambios igual
 * en Android e iOS. Por dentro usa `SettingsStorage` (SharedPreferences / UserDefaults).
 */
class SettingsRepository {

    private val storage = SettingsStorage()

    private val _income = MutableStateFlow(storage.getFloat(SettingsKeys.INCOME, 0f))
    val income: StateFlow<Float> = _income.asStateFlow()

    private val _monthKey = MutableStateFlow(
        storage.getString(SettingsKeys.MONTH_KEY, null) ?: currentMonthKey()
    )
    val monthKey: StateFlow<String> = _monthKey.asStateFlow()

    private val _watchedPackages = MutableStateFlow(
        storage.getStringSet(SettingsKeys.WATCHED_PACKAGES, emptySet())
    )
    val watchedPackages: StateFlow<Set<String>> = _watchedPackages.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(
        storage.getBoolean(SettingsKeys.APP_LOCK_ENABLED, false)
    )
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _mainCurrencyCode = MutableStateFlow(
        storage.getString(SettingsKeys.MAIN_CURRENCY_CODE, null) ?: "GTQ"
    )
    val mainCurrencyCode: StateFlow<String> = _mainCurrencyCode.asStateFlow()

    suspend fun setIncome(value: Float) {
        storage.setFloat(SettingsKeys.INCOME, value)
        _income.value = value
    }

    suspend fun setMonthKey(value: String) {
        storage.setString(SettingsKeys.MONTH_KEY, value)
        _monthKey.value = value
    }

    suspend fun setWatchedPackages(packages: Set<String>) {
        storage.setStringSet(SettingsKeys.WATCHED_PACKAGES, packages)
        _watchedPackages.value = packages
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        storage.setBoolean(SettingsKeys.APP_LOCK_ENABLED, enabled)
        _appLockEnabled.value = enabled
    }

    suspend fun setMainCurrencyCode(code: String) {
        storage.setString(SettingsKeys.MAIN_CURRENCY_CODE, code)
        _mainCurrencyCode.value = code
    }
}
