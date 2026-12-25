package com.dannylr.presupuesto.data

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
private fun documentDirectory(): String {
    val paths = NSFileManager.defaultManager.URLsForDirectory(
        directory = NSDocumentDirectory,
        inDomains = NSUserDomainMask
    )
    @Suppress("UNCHECKED_CAST")
    val documentDirectory = (paths.firstOrNull() as? platform.Foundation.NSURL)
    return requireNotNull(documentDirectory?.path) { "No se encontró el directorio de documentos de iOS" }
}

actual fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    val dbFilePath = documentDirectory() + "/presupuesto.db"
    return Room.databaseBuilder<AppDatabase>(name = dbFilePath)
}
