package com.ykononenko.controls.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.ykononenko.logic.NorthArrowFactory
import com.ykononenko.model.Corner
import com.ykononenko.model.NorthArrowData
import com.ykononenko.model.NorthArrowStyle

internal class NorthArrowState {

    var northArrow: NorthArrowData? by mutableStateOf(null)
        private set

    var northStyle: NorthArrowStyle by mutableStateOf(NorthArrowStyle.BLACK)
        private set

    fun create(imageWidth: Int, imageHeight: Int) {
        northArrow = NorthArrowFactory.create(imageWidth, imageHeight, northStyle)
    }

    fun clearArrow() {
        northArrow = null
    }

    fun moveBy(deltaImage: Offset) {
        val arrow = northArrow ?: return
        northArrow = NorthArrowFactory.move(arrow, deltaImage.x, deltaImage.y)
    }

    fun rotate(angleRad: Float) {
        northArrow = northArrow?.copy(angleRad = angleRad)
    }

    fun moveToCorner(corner: Corner, imageWidth: Int, imageHeight: Int): Boolean {
        val arrow = northArrow ?: return false
        northArrow = NorthArrowFactory.moveToCorner(
            north = arrow,
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            corner = corner
        )
        return true
    }

    fun selectStyle(style: NorthArrowStyle) {
        northStyle = style
        northArrow = northArrow?.copy(style = style)
    }

    fun setRadiusFraction(fraction: Float) {
        northArrow = northArrow?.let { NorthArrowFactory.setRadiusFraction(it, fraction) }
    }
}
