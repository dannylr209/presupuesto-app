package com.dannylr.presupuesto.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

object CsvExporter {

    /**
     * Genera un CSV con todo el historial de gastos (el texto lo arma `CsvBuilder`,
     * compartido con iOS) y devuelve un Intent de "compartir" listo para lanzar
     * (ACTION_SEND con el archivo adjunto).
     */
    fun buildShareIntent(
        context: Context,
        expenses: List<ExpenseEntity>,
        categories: List<CategoryEntity>,
        accounts: List<AccountEntity>
    ): Intent {
        val csvText = CsvBuilder.build(expenses, categories, accounts)

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "presupuesto_gastos.csv")
        file.writeText(csvText)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
