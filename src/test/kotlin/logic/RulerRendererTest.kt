package com.ykononenko.logic

import com.ykononenko.model.LengthUnit
import com.ykononenko.model.RulerData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RulerRendererTest {

    @Test
    fun labelHigherThanRulerIsMovedOutside() {
        val ruler = RulerData(
            x = 0f,
            y = 0f,
            scalePxPerMm = 10f,
            cellCount = 5,
            scalePerCell = 10f
        )

        val overflow = RulerRenderers.of(ruler.style).labelOverflow(ruler, LengthUnit.MM)

        assertTrue(overflow.startPx > 0f)
        assertTrue(overflow.endPx > 0f)
    }

    @Test
    fun labelFittingBothDimensionsStaysInside() {
        val ruler = RulerData(
            x = 0f,
            y = 0f,
            scalePxPerMm = 100f,
            cellCount = 5,
            scalePerCell = 10f
        )

        val overflow = RulerRenderers.of(ruler.style).labelOverflow(ruler, LengthUnit.MM)

        assertEquals(LabelOverflow.NONE, overflow)
    }

    @Test
    fun labelWiderThanCellIsMovedOutside() {
        val ruler = RulerData(
            x = 0f,
            y = 0f,
            scalePxPerMm = 100f,
            cellCount = 5,
            scalePerCell = 0.001f
        )

        val overflow = RulerRenderers.of(ruler.style).labelOverflow(ruler, LengthUnit.MM)

        assertTrue(overflow.startPx > 0f)
        assertTrue(overflow.endPx > 0f)
    }

    @Test
    fun singleCellLabelHasNoStartOverflow() {
        val ruler = RulerData(
            x = 0f,
            y = 0f,
            scalePxPerMm = 10f,
            cellCount = 1,
            scalePerCell = 10f
        )

        val overflow = RulerRenderers.of(ruler.style).labelOverflow(ruler, LengthUnit.MM)

        assertEquals(0f, overflow.startPx)
        assertTrue(overflow.endPx > 0f)
    }
}
