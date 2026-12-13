package com.dannylr.presupuesto.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    /**
     * Genera un CSV con todo el historial de gastos y devuelve un Intent de
     * "compartir" listo para lanzar (ACTION_SEND con el archivo adjunto).
     */
    fun buildShareIntent(
        context: Context,
        expenses: List<ExpenseEntity>,
        categories: List<CategoryEntity>,
        accounts: List<AccountEntity>
    ): Intent {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale("es", "GT"))
        val sb = StringBuilder()
        sb.append("Fecha,Monto,Categoría,Descripción,Cuenta,Automático\n")

        expenses.sortedBy { it.timestamp }.forEach { exp ->
            val cat = categories.firstOrNull { it.id == exp.categoryId }?.name ?: "Otro"
            val account = accounts.firstOrNull { it.id == exp.accountId }?.name ?: ""
            val desc = exp.desc.replace(",", ";").replace("\n", " ")
            sb.append(dateFormat.format(Date(exp.timestamp))).append(',')
            sb.append(exp.amount).append(',')
            sb.append(cat.replace(",", ";")).append(',')
            sb.append(desc).append(',')
            sb.append(account.replace(",", ";")).append(',')
            sb.append(if (exp.fromNotification) "si" else "no").append('\n')
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "presupuesto_gastos.csv")
        file.writeText(sb.toString())

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
