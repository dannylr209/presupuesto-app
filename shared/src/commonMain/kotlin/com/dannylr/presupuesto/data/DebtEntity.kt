package com.dannylr.presupuesto.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    // monto original de la deuda
    val totalAmount: Double,
    // cuánto ya se ha abonado
    val paidAmount: Double = 0.0,
    // cuota mensual sugerida (opcional, 0 si no aplica)
    val monthlyPayment: Double = 0.0,
    // día del mes en que vence (1-31, 0 si no aplica)
    val dueDay: Int = 0,
    val notes: String = ""
) {
    val remaining: Double get() = (totalAmount - paidAmount).coerceAtLeast(0.0)
    val progressPct: Float get() = if (totalAmount <= 0) 0f else (paidAmount / totalAmount).toFloat().coerceIn(0f, 1f)
    val isPaidOff: Boolean get() = remaining <= 0.0
}
