package com.ykononenko.controls.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ykononenko.model.Measurement
import com.ykononenko.model.MeasurementColor
import com.ykononenko.model.MeasurementData
import com.ykononenko.model.Point

internal class MeasurementState {

    var data: MeasurementData by mutableStateOf(MeasurementData())
        private set

    var measurementColor: MeasurementColor by mutableStateOf(MeasurementColor.BLACK)
        private set

    var measurementFontSize: Float by mutableStateOf(MeasurementData.DEFAULT_FONT_PX)
        private set

    val hasMeasurementToDelete: Boolean
        get() = data.pendingPoint != null ||
            data.point1 != null ||
            data.items.isNotEmpty()

    fun setPendingPoint(point: Point) {
        data = data.copy(draft = data.draft.withPending(point))
    }

    fun commitPendingPoint(number: Int): Boolean {
        val next = commitDraft(
            draft = data.draft,
            number = number,
            onFirst = { draft -> data.copy(draft = draft) },
            onSecond = { draft, point ->
                val first = data.point1 ?: return false
                data.copy(
                    items = data.items + Measurement(
                        point1 = first,
                        point2 = point,
                        color = measurementColor,
                        fontSizePx = measurementFontSize
                    ),
                    draft = draft
                )
            }
        ) ?: return false
        data = next
        return true
    }

    fun removeLastMeasurement() {
        val current = data
        val draft = current.draft
        data = when {
            draft.pendingPoint != null -> current.copy(draft = draft.clearPending())
            draft.firstPoint != null -> current.copy(draft = draft.clearFirst())
            current.items.isNotEmpty() -> current.copy(items = current.items.dropLast(1))
            else -> current
        }
    }

    fun selectColor(color: MeasurementColor) {
        measurementColor = color
        if (data.point1 == null) {
            updateLastMeasurement { it.copy(color = color) }
        }
    }

    fun updateFontSize(value: Float) {
        val clamped = value.coerceIn(
            MeasurementData.MIN_FONT_PX,
            MeasurementData.MAX_FONT_PX
        )
        measurementFontSize = clamped
        updateLastMeasurement { it.copy(fontSizePx = clamped) }
    }

    fun clearInProgress() {
        data = data.copy(draft = data.draft.clear())
    }

    fun clearData() {
        data = MeasurementData()
    }

    private inline fun updateLastMeasurement(transform: (Measurement) -> Measurement) {
        val items = data.items
        if (items.isEmpty()) return
        data = data.copy(
            items = items.dropLast(1) + transform(items.last())
        )
    }
}
