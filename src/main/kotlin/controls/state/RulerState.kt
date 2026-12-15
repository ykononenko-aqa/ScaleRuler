package com.ykononenko.controls.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import com.ykononenko.logic.RulerFactory
import com.ykononenko.model.Corner
import com.ykononenko.model.LengthUnit
import com.ykononenko.model.RulerData
import com.ykononenko.model.RulerStyle

internal class RulerState {

    var ruler: RulerData? by mutableStateOf(null)
        private set

    var unit: LengthUnit by mutableStateOf(LengthUnit.MM)
        private set

    fun updateRuler(value: RulerData?) {
        ruler = value
    }

    fun clearRuler() {
        ruler = null
    }

    fun moveBy(deltaImage: Offset) {
        val current = ruler ?: return
        ruler = current.copy(
            x = current.x + deltaImage.x,
            y = current.y + deltaImage.y
        )
    }

    fun moveToCorner(corner: Corner, image: ImageBitmap) {
        val current = ruler ?: return
        ruler = RulerFactory.moveToCorner(current, image, corner, unit)
    }

    fun toggleOrientation(image: ImageBitmap) {
        val current = ruler ?: return
        ruler = RulerFactory.toggleOrientation(current, image, unit)
    }

    fun setStyle(style: RulerStyle) {
        ruler = ruler?.copy(style = style)
    }

    fun selectUnit(value: LengthUnit) {
        unit = value
    }

    fun reset() {
        ruler = null
        unit = LengthUnit.MM
    }
}
