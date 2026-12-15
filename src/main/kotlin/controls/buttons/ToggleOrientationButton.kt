package com.ykononenko.controls.buttons

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.ykononenko.controls.ControlRow
import com.ykononenko.controls.EditorSession
import com.ykononenko.controls.StateButton
import com.ykononenko.model.RulerOrientation
import com.ykononenko.state.AppStateGroups

/** Переключает ориентацию линейки. */
class ToggleOrientationButton(
    size: DpSize = DpSize(48.dp, 48.dp),
    row: ControlRow = ControlRow.TOOLS,
    order: Int = 10
) : StateButton(
    title = "↕",
    from = AppStateGroups.CAN_EDIT_RULER,
    size = size,
    row = row,
    order = order
) {

    override fun displayTitle(session: EditorSession): String =
        if (session.ruler?.orientation == RulerOrientation.VERTICAL) "↔" else "↕"

    override fun visibleWhen(session: EditorSession): Boolean =
        session.ruler != null && session.northArrow == null

    override fun perform(session: EditorSession): Boolean {
        session.toggleRulerOrientation()
        return true
    }
}
