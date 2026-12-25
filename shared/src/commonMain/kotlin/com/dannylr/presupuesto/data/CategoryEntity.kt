package com.dannylr.presupuesto.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val pct: Int,
    val colorHex: String,
    // palabras clave separadas por coma, usadas para adivinar la categoría de un gasto
    val keywords: String,
    val sortOrder: Int = 0
)

val DEFAULT_CATEGORIES = listOf(
    CategoryEntity("comida", "Comida", 20, "#4ADE80", "restaurante,comida,super,supermercado,walmart,paiz,mcdonalds,pollo,pizza,cafe,almuerzo", 0),
    CategoryEntity("transporte", "Transporte", 15, "#60A5FA", "gasolina,combustible,uber,taxi,bus,parqueo,parking,gas", 1),
    CategoryEntity("servicios", "Servicios", 15, "#FBBF24", "luz,agua,internet,telefono,cable,electricidad,energuate,tigo,claro", 2),
    CategoryEntity("entretenimiento", "Entretenimiento", 10, "#A78BFA", "netflix,cine,spotify,juego,steam,disney,hbo", 3),
    CategoryEntity("ahorro", "Ahorro", 15, "#34D399", "ahorro,deposito,transferencia propia", 4),
    CategoryEntity("deudas", "Deudas", 15, "#FB7185", "pago tarjeta,cuota,prestamo,préstamo,abono,credito,crédito", 5),
    CategoryEntity("otros", "Otros", 10, "#F87171", "", 6)
)
