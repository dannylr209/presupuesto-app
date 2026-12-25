package com.dannylr.presupuesto.data

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Base de datos Room compartida entre Android e iOS (Kotlin Multiplatform).
 *
 * El constructor concreto (`AppDatabaseConstructor`) lo genera el compilador de Room
 * en cada plataforma; por eso queda como `expect object` acá y cada plataforma solo
 * necesita proveer un `RoomDatabase.Builder` (ver `Database.android.kt` / `Database.ios.kt`).
 */
@Database(
    entities = [
        CategoryEntity::class,
        ExpenseEntity::class,
        DebtEntity::class,
        RecurringExpenseEntity::class,
        SavingsGoalEntity::class,
        AccountEntity::class
    ],
    version = 4,
    exportSchema = false
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun debtDao(): DebtDao
    abstract fun recurringExpenseDao(): RecurringExpenseDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun accountDao(): AccountDao
}

// El compilador de Room (KSP) genera la implementación `actual` de este objeto.
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

/** Cada plataforma sabe dónde debe vivir el archivo de la base de datos. */
expect fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase>

private var instance: AppDatabase? = null

/**
 * Punto de entrada único a la base de datos, igual en Android e iOS.
 * La primera vez que se pide, arma el builder de la plataforma, agrega el driver de
 * SQLite embebido (no depende del SQLite del sistema) y siembra las categorías por
 * defecto si la tabla está vacía — igual que hacía `AppDatabase.getInstance` en la
 * versión solo-Android.
 */
fun getAppDatabase(): AppDatabase {
    return instance ?: run {
        val db = getDatabaseBuilder()
            // App personal en desarrollo: si cambia el esquema, reconstruimos la base en
            // vez de escribir migraciones manuales para cada versión (igual que antes).
            .fallbackToDestructiveMigration(dropAllTables = true)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        instance = db

        CoroutineScope(Dispatchers.IO).launch {
            if (db.categoryDao().count() == 0) {
                db.categoryDao().insertAll(DEFAULT_CATEGORIES)
            }
        }

        db
    }
}
