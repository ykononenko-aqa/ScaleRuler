package com.ykononenko.logic

import kotlin.test.Test
import kotlin.test.assertEquals

class LabelTextTest {

    @Test
    fun integerValueHasNoFractionOrExponent() {
        assertEquals("5", formatRulerValue(5f))
        assertEquals("10000000", formatRulerValue(10000000f))
    }

    @Test
    fun fractionalValueHasNoTrailingZerosOrExponent() {
        assertEquals("1.5", formatRulerValue(1.5f))
        assertEquals("12.5", formatRulerValue(12.50f))
        assertEquals("0.0001", formatRulerValue(0.0001f))
    }
}
