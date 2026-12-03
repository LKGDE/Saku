package com.saku.finance.domain.model

import java.util.Currency
import java.util.Locale

data class CurrencyOption(
    val code: String,
    val displayName: String,
    val symbol: String
)

data class LanguageOption(
    val code: String,
    val displayName: String,
    val nativeName: String
)

object CurrencyCatalog {
    val options: List<CurrencyOption> by lazy {
        Currency.getAvailableCurrencies()
            .map { currency ->
                val locale = Locale.ENGLISH
                CurrencyOption(
                    code = currency.currencyCode,
                    displayName = currency.getDisplayName(locale).ifBlank { currency.currencyCode },
                    symbol = currency.symbol
                )
            }
            .distinctBy { it.code }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { "${it.code} ${it.displayName}" })
    }

    fun find(code: String): CurrencyOption =
        options.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: options.firstOrNull { it.code == "IDR" }
            ?: CurrencyOption("IDR", "Indonesian Rupiah", "Rp")
}

object LanguageCatalog {
    val options: List<LanguageOption> by lazy {
        Locale.getISOLanguages()
            .map { code ->
                val locale = Locale(code)
                val display = locale.getDisplayLanguage(Locale.ENGLISH)
                val native = locale.getDisplayLanguage(locale)
                LanguageOption(
                    code = code,
                    displayName = display.replaceFirstChar { it.uppercase(Locale.ENGLISH) }.ifBlank { code },
                    nativeName = native.replaceFirstChar { it.uppercase(locale) }.ifBlank { code }
                )
            }
            .distinctBy { it.code }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName })
    }

    fun find(code: String): LanguageOption =
        options.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: options.firstOrNull { it.code == "id" }
            ?: LanguageOption("id", "Indonesian", "Bahasa Indonesia")
}
