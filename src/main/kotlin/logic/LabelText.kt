package com.ykononenko.logic

import java.math.BigDecimal

/**
 * Форматирует числовое значение подписи без экспоненциальной записи и лишних
 * нулей, с точкой в качестве десятичного разделителя.
 */
fun formatRulerValue(value: Float): String =
    BigDecimal(value.toString()).stripTrailingZeros().toPlainString()
