package com.dannylr.presupuesto.data

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Context de aplicación guardado al arrancar la app (ver `PresupuestoApp` en el módulo
 * Android). Hace falta porque `getDatabaseBuilder()` no recibe parámetros (así puede
 * compartirse tal cual con iOS, que no tiene Context).
 */
object AndroidPlatformContext {
    lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }
}

actual fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    val appContext = AndroidPlatformContext.appContext
    val dbFile = appContext.getDatabasePath("presupuesto.db")
    return Room.databaseBuilder<AppDatabase>(
        context = appContext,
        name = dbFile.absolutePath
    )
}
