package com.dannylr.presupuesto.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

val Context.dataStore by preferencesDataStore(name = "presupuesto_settings")

object SettingsKeys {
    val INCOME = floatPreferencesKey("income")
    val MONTH_KEY = stringPreferencesKey("month_key")
    val WATCHED_PACKAGES = stringSetPreferencesKey("watched_packages")
    val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
    val MAIN_CURRENCY_CODE = stringPreferencesKey("main_currency_code")
}

fun currentMonthKey(): String {
    val cal = Calendar.getInstance()
    return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}"
}

class SettingsRepository(private val context: Context) {

    val income: Flow<Float> = context.dataStore.data.map { it[SettingsKeys.INCOME] ?: 0f }

    val monthKey: Flow<String> = context.dataStore.data.map {
        it[SettingsKeys.MONTH_KEY] ?: currentMonthKey()
    }

    val watchedPackages: Flow<Set<String>> = context.dataStore.data.map {
        it[SettingsKeys.WATCHED_PACKAGES] ?: emptySet()
    }

    suspend fun setIncome(value: Float) {
        context.dataStore.edit { it[SettingsKeys.INCOME] = value }
    }

    suspend fun setMonthKey(value: String) {
        context.dataStore.edit { it[SettingsKeys.MONTH_KEY] = value }
    }

    suspend fun setWatchedPackages(packages: Set<String>) {
        context.dataStore.edit { it[SettingsKeys.WATCHED_PACKAGES] = packages }
    }

    val appLockEnabled: Flow<Boolean> = context.dataStore.data.map { it[SettingsKeys.APP_LOCK_ENABLED] ?: false }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[SettingsKeys.APP_LOCK_ENABLED] = enabled }
    }

    // Moneda usada para el ingreso, las categorías y el total de gastos. No convierte
    // entre monedas: cada cuenta puede tener la suya propia para su saldo (ver AccountEntity).
    val mainCurrencyCode: Flow<String> = context.dataStore.data.map { it[SettingsKeys.MAIN_CURRENCY_CODE] ?: "GTQ" }

    suspend fun setMainCurrencyCode(code: String) {
        context.dataStore.edit { it[SettingsKeys.MAIN_CURRENCY_CODE] = code }
    }
}
