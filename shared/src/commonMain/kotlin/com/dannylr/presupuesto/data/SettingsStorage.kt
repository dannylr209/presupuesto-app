package com.dannylr.presupuesto.data

/**
 * Guardado simple de clave-valor: `SharedPreferences` en Android, `NSUserDefaults` en iOS.
 * `SettingsRepository` (en este mismo paquete) es quien expone esto como Flow para la UI;
 * acá abajo todo es síncrono y sin Context explícito en la firma común (en Android se
 * resuelve con `AndroidPlatformContext`, ver `Database.android.kt`).
 */
expect class SettingsStorage() {
    fun getString(key: String, default: String?): String?
    fun setString(key: String, value: String)
    fun getFloat(key: String, default: Float): Float
    fun setFloat(key: String, value: Float)
    fun getBoolean(key: String, default: Boolean): Boolean
    fun setBoolean(key: String, value: Boolean)
    fun getStringSet(key: String, default: Set<String>): Set<String>
    fun setStringSet(key: String, value: Set<String>)
}
