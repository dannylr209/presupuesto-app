package com.dannylr.presupuesto.data

import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Arma el texto CSV del historial de gastos. Es puramente texto (sin `Intent` ni
 * `FileProvider`, eso queda del lado de cada plataforma): Android lo comparte con
 * `ACTION_SEND` (ver `CsvExporter` en el módulo `app`) y iOS con `ShareLink`/`UIActivityViewController`.
 */
object CsvBuilder {

    fun build(
        expenses: List<ExpenseEntity>,
        categories: List<CategoryEntity>,
        accounts: List<AccountEntity>
    ): String {
        val sb = StringBuilder()
        sb.append("Fecha,Monto,Categoría,Descripción,Cuenta,Automático\n")

        expenses.sortedBy { it.timestamp }.forEach { exp ->
            val cat = categories.firstOrNull { it.id == exp.categoryId }?.name ?: "Otro"
            val account = accounts.firstOrNull { it.id == exp.accountId }?.name ?: ""
            val desc = exp.desc.replace(",", ";").replace("\n", " ")
            sb.append(formatTimestamp(exp.timestamp)).append(',')
            sb.append(exp.amount).append(',')
            sb.append(cat.replace(",", ";")).append(',')
            sb.append(desc).append(',')
            sb.append(account.replace(",", ";")).append(',')
            sb.append(if (exp.fromNotification) "si" else "no").append('\n')
        }

        return sb.toString()
    }

    private fun formatTimestamp(epochMillis: Long): String {
        val instant = Instant.fromEpochMilliseconds(epochMillis)
        val dt = instant.toLocalDateTime(TimeZone.currentSystemDefault())
        fun pad(n: Int) = if (n < 10) "0$n" else "$n"
        return "${dt.year}-${pad(dt.monthNumber)}-${pad(dt.dayOfMonth)} ${pad(dt.hour)}:${pad(dt.minute)}"
    }
}
