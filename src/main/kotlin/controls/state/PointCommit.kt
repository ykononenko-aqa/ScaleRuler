package com.ykononenko.controls.state

import com.ykononenko.model.DraftPointPair
import com.ykononenko.model.Point

internal inline fun <T> commitDraft(
    draft: DraftPointPair,
    number: Int,
    onFirst: (DraftPointPair) -> T,
    onSecond: (DraftPointPair, Point) -> T
): T? = when (number) {
    1 -> draft.commitFirst()?.let(onFirst)
    2 -> draft.takeSecond()?.let { (next, point) -> onSecond(next, point) }
    else -> null
}
