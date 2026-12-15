package com.ykononenko.controls.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap

internal class CanvasState {

    var image: ImageBitmap? by mutableStateOf(null)
        private set

    var canvasSize: Size by mutableStateOf(Size.Zero)
        private set

    fun updateImage(value: ImageBitmap?) {
        image = value
    }

    fun updateCanvasSize(size: Size) {
        canvasSize = size
    }
}
