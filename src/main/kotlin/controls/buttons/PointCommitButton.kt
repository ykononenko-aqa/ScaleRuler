package com.ykononenko.controls.buttons

import androidx.compose.ui.unit.DpSize
import com.ykononenko.controls.ControlRow
import com.ykononenko.controls.EditorSession
import com.ykononenko.controls.StateButton
import com.ykononenko.state.AppState

/**
 * Кнопка фиксации первой или второй точки пары.
 *
 * Наследники задают набор состояний и видимость, а действие делегируют
 * соответствующему методу сессии.
 *
 * @param number номер точки: `1` или `2`
 */
abstract class PointCommitButton(
    protected val number: Int,
    from: Set<AppState>,
    to: AppState? = null,
    title: String,
    size: DpSize,
    row: ControlRow,
    order: Int
) : StateButton(title, from, to, size, row, order) {

    final override fun perform(session: EditorSession): Boolean =
        commit(session, number)

    protected abstract fun commit(session: EditorSession, number: Int): Boolean
}
