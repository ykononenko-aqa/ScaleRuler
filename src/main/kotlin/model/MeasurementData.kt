package com.ykononenko.model

/**
 * Цвет размерной линии, её точек и подписи.
 *
 * @property label подпись цвета, отображаемая пользователю
 */
enum class MeasurementColor(val label: String) {

    /** Чёрная линия (для светлых фотографий). */
    BLACK("Чёрный"),

    /** Белая линия (для тёмных фотографий). */
    WHITE("Белый")
}

/**
 * Завершённая размерная линия между двумя точками.
 *
 * Все координаты хранятся в пикселях исходного изображения.
 *
 * @property point1 первая точка в координатах изображения
 * @property point2 вторая точка в координатах изображения
 * @property color цвет линии, точек и подписи
 * @property fontSizePx размер шрифта подписи, зафиксированный при создании линии
 */
data class Measurement(
    val point1: Point,
    val point2: Point,
    val color: MeasurementColor = MeasurementColor.BLACK,
    val fontSizePx: Float = MeasurementData.DEFAULT_FONT_PX
)

/**
 * Состояние режима размерных линий.
 *
 * @property items завершённые линии и их подписи
 * @property draft черновик текущей пары точек
 */
data class MeasurementData(
    val items: List<Measurement> = emptyList(),
    val draft: DraftPointPair = DraftPointPair()
) {

    /** Временная точка до фиксации. */
    val pendingPoint: Point?
        get() = draft.pendingPoint

    /** Зафиксированная первая точка до сохранения второй. */
    val point1: Point?
        get() = draft.firstPoint

    companion object {

        /** Размер шрифта подписи по умолчанию в пикселях. */
        const val DEFAULT_FONT_PX = 16f

        /** Минимальный размер шрифта подписи в пикселях. */
        const val MIN_FONT_PX = 8f

        /** Максимальный размер шрифта подписи в пикселях. */
        const val MAX_FONT_PX = 48f
    }
}
