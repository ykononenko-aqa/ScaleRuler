package com.ykononenko.controls

/** Диалог или предупреждение, открытое в сессии. */
sealed interface SessionDialog {

    data object NorthArrow : SessionDialog
    data object MeasurementMode : SessionDialog
    data object MeasurementDelete : SessionDialog
    data object Batch : SessionDialog
}

/** Предупреждения скрываются общей настройкой, пакетный диалог — нет. */
internal val SessionDialog.isWarning: Boolean
    get() = this != SessionDialog.Batch
