package com.dealblink.shared.core.format

import com.dealblink.shared.core.config.AppConfig
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object CurrencyFormatter {
    private val indianLocale = Locale("en", "IN")

    fun formatInr(
        amount: Double,
        showDecimalsIfWhole: Boolean = false
    ): String {
        val safeAmount = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        val isWhole = abs(safeAmount - safeAmount.roundToInt()) < 0.005
        val formatter = NumberFormat.getNumberInstance(indianLocale).apply {
            minimumFractionDigits = if (!isWhole || showDecimalsIfWhole) 2 else 0
            maximumFractionDigits = if (!isWhole || showDecimalsIfWhole) 2 else 0
        }
        return "${AppConfig.DEFAULT_CURRENCY_SYMBOL}${formatter.format(safeAmount)}"
    }

    fun formatDiscount(
        discountPercentage: Double,
        discountAmount: Double
    ): String = when {
        discountPercentage > 0.0 -> {
            val pct = discountPercentage.roundToInt()
            if (abs(discountPercentage - pct) < 0.05) "$pct% OFF"
            else String.format(Locale.US, "%.1f%% OFF", discountPercentage)
        }
        discountAmount > 0.0 -> "${formatInr(discountAmount)} OFF"
        else -> ""
    }
}
