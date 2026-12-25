package com.dannylr.presupuesto.data

import platform.Foundation.NSUserDefaults

actual class SettingsStorage actual constructor() {

    private val defaults = NSUserDefaults.standardUserDefaults

    actual fun getString(key: String, default: String?): String? =
        defaults.stringForKey(key) ?: default

    actual fun setString(key: String, value: String) {
        defaults.setObject(value, key)
    }

    actual fun getFloat(key: String, default: Float): Float =
        if (defaults.objectForKey(key) != null) defaults.floatForKey(key) else default

    actual fun setFloat(key: String, value: Float) {
        defaults.setFloat(value, key)
    }

    actual fun getBoolean(key: String, default: Boolean): Boolean =
        if (defaults.objectForKey(key) != null) defaults.boolForKey(key) else default

    actual fun setBoolean(key: String, value: Boolean) {
        defaults.setBool(value, key)
    }

    actual fun getStringSet(key: String, default: Set<String>): Set<String> {
        @Suppress("UNCHECKED_CAST")
        val stored = defaults.arrayForKey(key) as? List<String>
        return stored?.toSet() ?: default
    }

    actual fun setStringSet(key: String, value: Set<String>) {
        defaults.setObject(value.toList(), key)
    }
}
