package com.ykononenko.controls.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ykononenko.model.AppPoints
import com.ykononenko.model.Point
import com.ykononenko.utils.DEFAULT_CELL_COUNT_TEXT
import com.ykononenko.utils.DEFAULT_SCALE_TEXT
import com.ykononenko.utils.isDecimalInput
import com.ykononenko.utils.isIntegerInput

internal class CalibrationState {

    var points: AppPoints by mutableStateOf(AppPoints())
        private set

    var mmText: String by mutableStateOf("")
        private set

    var cellCountText: String by mutableStateOf(DEFAULT_CELL_COUNT_TEXT)
        private set

    var scaleText: String by mutableStateOf(DEFAULT_SCALE_TEXT)
        private set

    fun setPendingPoint(point: Point) {
        points = points.copy(draft = points.draft.withPending(point))
    }

    fun commitPendingPoint(number: Int): Boolean {
        val next = commitDraft(
            draft = points.draft,
            number = number,
            onFirst = { draft -> points.copy(draft = draft) },
            onSecond = { _, point ->
                points.copy(draft = points.draft.clearPending(), point2 = point)
            }
        ) ?: return false
        points = next
        return true
    }

    fun clearPoints() {
        points = AppPoints()
    }

    fun updateMmText(value: String) {
        if (isDecimalInput(value)) mmText = value
    }

    fun updateCellCountText(value: String) {
        if (isIntegerInput(value)) cellCountText = value
    }

    fun updateScaleText(value: String) {
        if (isDecimalInput(value)) scaleText = value
    }

    fun reset() {
        points = AppPoints()
        mmText = ""
        cellCountText = DEFAULT_CELL_COUNT_TEXT
        scaleText = DEFAULT_SCALE_TEXT
    }
}
