package com.ykononenko.state

/** Именованные группы состояний, в которых доступны действия интерфейса. */
object AppStateGroups {

    val CAN_LOAD_PHOTO = setOf(AppState.IDLE)

    val CAN_START_POINT_PLACEMENT = setOf(AppState.PHOTO_LOADED)

    val CAN_BUILD_RULER = setOf(AppState.POINTS_SET)

    val CAN_SAVE = setOf(
        AppState.RULER_PLACED,
        AppState.NORTH_PLACED,
        AppState.MEASURING
    )

    val CAN_BATCH = CAN_SAVE

    val CAN_START_MEASUREMENT = setOf(
        AppState.RULER_PLACED,
        AppState.NORTH_PLACED
    )

    val CAN_ADD_NORTH = setOf(
        AppState.PHOTO_LOADED,
        AppState.RULER_PLACED,
        AppState.MEASURING
    )

    val CAN_ADD_NORTH_WITH_RULER = setOf(
        AppState.RULER_PLACED,
        AppState.MEASURING
    )

    val CAN_ADD_NORTH_WITHOUT_RULER = setOf(AppState.PHOTO_LOADED)

    val CAN_MOVE_SELECTION = setOf(
        AppState.RULER_PLACED,
        AppState.NORTH_PLACED
    )

    val CAN_EDIT_RULER = setOf(
        AppState.RULER_PLACED,
        AppState.NORTH_PLACED
    )

    val CAN_MEASURE = setOf(AppState.MEASURING)
}
