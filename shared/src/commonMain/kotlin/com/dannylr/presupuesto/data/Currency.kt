package com.dannylr.presupuesto.data

data class CurrencyOption(val code: String, val symbol: String, val label: String)

/**
 * Lista corta de monedas de la región + un par de internacionales. No hay conversión
 * automática entre monedas: cada cuenta solo usa su símbolo para mostrarse, y el
 * presupuesto general (ingreso, categorías) usa la "moneda principal" elegida en Ajustes.
 */
val SUPPORTED_CURRENCIES = listOf(
    CurrencyOption("GTQ", "Q", "Quetzal guatemalteco (Q)"),
    CurrencyOption("USD", "$", "Dólar estadounidense ($)"),
    CurrencyOption("EUR", "€", "Euro (€)"),
    CurrencyOption("MXN", "MX$", "Peso mexicano (MX$)"),
    CurrencyOption("HNL", "L", "Lempira hondureño (L)"),
    CurrencyOption("CRC", "₡", "Colón costarricense (₡)"),
    CurrencyOption("COP", "CO$", "Peso colombiano (CO$)"),
    CurrencyOption("PAB", "B/.", "Balboa panameño (B/.)")
)

fun currencySymbolFor(code: String): String =
    SUPPORTED_CURRENCIES.firstOrNull { it.code == code }?.symbol ?: code
