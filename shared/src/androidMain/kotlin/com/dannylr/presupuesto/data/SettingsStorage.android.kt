package com.dannylr.presupuesto.data

import android.content.Context
import android.content.SharedPreferences

actual class SettingsStorage actual constructor() {

    private val prefs: SharedPreferences =
        AndroidPlatformContext.appContext.getSharedPreferences("presupuesto_settings", Context.MODE_PRIVATE)

    actual fun getString(key: String, default: String?): String? = prefs.getString(key, default)

    actual fun setString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    actual fun getFloat(key: String, default: Float): Float = prefs.getFloat(key, default)

    actual fun setFloat(key: String, value: Float) {
        prefs.edit().putFloat(key, value).apply()
    }

    actual fun getBoolean(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)

    actual fun setBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    actual fun getStringSet(key: String, default: Set<String>): Set<String> =
        prefs.getStringSet(key, default) ?: default

    actual fun setStringSet(key: String, value: Set<String>) {
        // copia defensiva: SharedPreferences no debe quedarse con un Set mutable que
        // el llamador podría seguir modificando por fuera.
        prefs.edit().putStringSet(key, value.toHashSet()).apply()
    }
}
