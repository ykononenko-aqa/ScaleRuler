package com.ykononenko.model

/**
 * Точка в координатах исходного изображения.
 *
 * @property x координата X в пикселях изображения
 * @property y координата Y в пикселях изображения
 */
data class Point(
    val x: Float,
    val y: Float
)

/**
 * Черновик пары точек: ожидающая точка и зафиксированная первая точка.
 *
 * @property pendingPoint временная точка до подтверждения
 * @property firstPoint зафиксированная первая точка
 */
data class DraftPointPair(
    val pendingPoint: Point? = null,
    val firstPoint: Point? = null
) {

    /** Запоминает ожидающую точку. */
    fun withPending(point: Point): DraftPointPair =
        copy(pendingPoint = point)

    /** Фиксирует ожидающую точку как первую. */
    fun commitFirst(): DraftPointPair? =
        pendingPoint?.let { copy(firstPoint = it, pendingPoint = null) }

    /** Забирает вторую точку и очищает черновик. */
    fun takeSecond(): Pair<DraftPointPair, Point>? {
        val second = pendingPoint ?: return null
        if (firstPoint == null) return null
        return DraftPointPair() to second
    }

    /** Очищает ожидающую точку, сохраняя первую. */
    fun clearPending(): DraftPointPair = copy(pendingPoint = null)

    /** Очищает зафиксированную первую точку, сохраняя ожидающую. */
    fun clearFirst(): DraftPointPair = copy(firstPoint = null)

    /** Полностью очищает черновик. */
    fun clear(): DraftPointPair = DraftPointPair()
}

/**
 * Набор точек, расставляемых пользователем для калибровки масштаба.
 *
 * @property draft черновик текущей пары точек
 * @property point2 вторая точка в координатах исходного изображения
 */
data class AppPoints(
    val draft: DraftPointPair = DraftPointPair(),
    val point2: Point? = null
) {

    /** Временная точка в координатах исходного изображения (до подтверждения). */
    val pendingPoint: Point?
        get() = draft.pendingPoint

    /** Первая точка в координатах исходного изображения. */
    val point1: Point?
        get() = draft.firstPoint
}
