package com.dannylr.presupuesto.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recurring_expenses")
data class RecurringExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amount: Double,
    val categoryId: String,
    // día del mes en que se cobra, 1-28 para evitar líos con meses cortos
    val dayOfMonth: Int,
    val active: Boolean = true
)
