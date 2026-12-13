package com.dannylr.presupuesto.data

data class ParsedExpense(
    val amount: Double,
    val merchant: String?,
    val guessedCategoryId: String
)

object ExpenseParser {

    // Q123.45 / GTQ 123.45 / $123.45
    private val amountRegex1 = Regex("""(?:Q\.?|GTQ\.?|\$)\s?([\d,]+\.?\d{0,2})""", RegexOption.IGNORE_CASE)
    // 123.45 quetzales / 123.45 gtq
    private val amountRegex2 = Regex("""([\d,]+\.\d{2})\s?(?:quetzales|gtq)""", RegexOption.IGNORE_CASE)
    // "...en Supermercado La Torre..."
    private val merchantRegex = Regex("""en\s+([\p{L}0-9\s.\-]{3,40})""", RegexOption.IGNORE_CASE)

    /**
     * Intenta extraer un gasto de un texto de notificación bancaria.
     * Devuelve null si no se pudo detectar ningún monto.
     */
    fun parse(text: String, categories: List<CategoryEntity>): ParsedExpense? {
        val amountMatch = amountRegex1.find(text) ?: amountRegex2.find(text)
        val amount = amountMatch?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull()
            ?: return null

        val merchant = merchantRegex.find(text)?.groupValues?.get(1)
            ?.trim()
            ?.split(".", "\n")
            ?.firstOrNull()
            ?.trim()

        val lowerText = text.lowercase()
        val guessed = categories.firstOrNull { cat ->
            cat.keywords.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .any { lowerText.contains(it) }
        } ?: categories.firstOrNull { it.id == "otros" } ?: categories.lastOrNull()

        return ParsedExpense(
            amount = amount,
            merchant = merchant,
            guessedCategoryId = guessed?.id ?: "otros"
        )
    }
}
