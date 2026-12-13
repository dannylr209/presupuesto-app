package com.dannylr.presupuesto.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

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
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun debtDao(): DebtDao
    abstract fun recurringExpenseDao(): RecurringExpenseDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun accountDao(): AccountDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "presupuesto.db"
                )
                    // App personal en desarrollo: si cambia el esquema, reconstruimos la
                    // base en vez de escribir migraciones manuales para cada versión.
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance

                // Sembrar categorías por defecto si la tabla está vacía
                CoroutineScope(Dispatchers.IO).launch {
                    if (instance.categoryDao().count() == 0) {
                        instance.categoryDao().insertAll(DEFAULT_CATEGORIES)
                    }
                }

                instance
            }
        }
    }
}
