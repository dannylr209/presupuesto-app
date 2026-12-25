package com.dannylr.presupuesto.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    // "efectivo" | "banco" | "tarjeta" | "otro"
    val type: String,
    // código de moneda de esta cuenta (ver SUPPORTED_CURRENCIES), ej. "GTQ", "USD"
    val currencyCode: String = "GTQ",
    // saldo actual que el usuario registra a mano (disponible en débito/efectivo,
    // o lo que debe en una tarjeta de crédito): no se calcula solo, se edita desde Ajustes
    val balance: Double = 0.0
)

val DEFAULT_ACCOUNT_TYPES = listOf("Efectivo", "Cuenta de banco", "Tarjeta de crédito", "Otro")
