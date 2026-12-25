package com.dannylr.presupuesto.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringExpenseDao {
    @Query("SELECT * FROM recurring_expenses ORDER BY dayOfMonth ASC")
    fun observeAll(): Flow<List<RecurringExpenseEntity>>

    @Query("SELECT * FROM recurring_expenses WHERE active = 1")
    suspend fun getActive(): List<RecurringExpenseEntity>

    @Insert
    suspend fun insert(item: RecurringExpenseEntity): Long

    @Update
    suspend fun update(item: RecurringExpenseEntity)

    @Delete
    suspend fun delete(item: RecurringExpenseEntity)
}
