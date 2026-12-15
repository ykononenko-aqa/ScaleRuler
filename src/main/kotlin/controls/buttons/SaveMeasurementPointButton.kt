package com.ykononenko.controls.buttons

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.ykononenko.controls.ControlRow
import com.ykononenko.controls.EditorSession
import com.ykononenko.state.AppStateGroups

/**
 * Фиксирует первую или вторую точку размерной линии.
 *
 * @param number номер точки: `1` или `2`
 */
class SaveMeasurementPointButton(
    number: Int,
    size: DpSize = DpSize(180.dp, 48.dp),
    row: ControlRow = ControlRow.PRIMARY,
    order: Int = 30
) : PointCommitButton(
    number = number,
    title = if (number == 1) "Сохранить первую точку" else "Сохранить вторую точку",
    from = AppStateGroups.CAN_MEASURE,
    size = size,
    row = row,
    order = order
) {

    override fun visibleWhen(session: EditorSession): Boolean =
        if (number == 1) {
            session.measurements.point1 == null
        } else {
            session.measurements.point1 != null
        }

    override fun commit(session: EditorSession, number: Int): Boolean =
        session.commitMeasurementPoint(number)
}
