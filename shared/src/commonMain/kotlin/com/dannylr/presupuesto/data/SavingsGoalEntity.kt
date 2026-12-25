package com.dannylr.presupuesto.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double = 0.0
) {
    val progressPct: Float get() = if (targetAmount <= 0) 0f else (savedAmount / targetAmount).toFloat().coerceIn(0f, 1f)
    val isComplete: Boolean get() = savedAmount >= targetAmount
    val remaining: Double get() = (targetAmount - savedAmount).coerceAtLeast(0.0)
}
