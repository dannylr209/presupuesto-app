package com.dannylr.presupuesto.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [CategoryEntity::class, ExpenseEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "presupuesto.db"
                ).build()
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
