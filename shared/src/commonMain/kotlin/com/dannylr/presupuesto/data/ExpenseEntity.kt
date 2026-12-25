package com.dannylr.presupuesto.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val categoryId: String,
    val desc: String,
    val timestamp: Long,
    // "yyyy-M" -- a qué mes pertenece, para poder filtrar y empezar "mes nuevo"
    val monthKey: String,
    // true si vino de una notificación detectada automáticamente
    val fromNotification: Boolean = false,
    // cuenta opcional (efectivo/banco/tarjeta) a la que se asignó el gasto
    val accountId: Long? = null,
    // si no es null, este gasto fue generado automáticamente por un gasto recurrente
    val recurringSourceId: Long? = null
)
