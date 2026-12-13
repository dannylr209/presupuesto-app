package com.dannylr.presupuesto.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    // "efectivo" | "banco" | "tarjeta" | "otro"
    val type: String
)

val DEFAULT_ACCOUNT_TYPES = listOf("Efectivo", "Cuenta de banco", "Tarjeta de crédito", "Otro")
