package com.ykononenko.controls

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.ykononenko.controls.buttons.AddNorthButton
import com.ykononenko.controls.buttons.BatchButton
import com.ykononenko.controls.buttons.BuildRulerButton
import com.ykononenko.controls.buttons.DeleteMeasurementButton
import com.ykononenko.controls.buttons.LoadPhotoButton
import com.ykononenko.controls.buttons.MoveToCornerButton
import com.ykononenko.controls.buttons.SaveImageButton
import com.ykononenko.controls.buttons.SaveMeasurementPointButton
import com.ykononenko.controls.buttons.SavePointButton
import com.ykononenko.controls.buttons.StartMeasurementButton
import com.ykononenko.controls.buttons.StartPointPlacementButton
import com.ykononenko.controls.buttons.ToggleOrientationButton
import com.ykononenko.controls.fields.SelectControl
import com.ykononenko.controls.fields.SliderControl
import com.ykononenko.controls.fields.TextFieldControl
import com.ykononenko.model.Corner
import com.ykononenko.model.LengthUnit
import com.ykononenko.model.MeasurementColor
import com.ykononenko.model.MeasurementData
import com.ykononenko.model.NorthArrowData
import com.ykononenko.model.NorthArrowStyle
import com.ykononenko.model.RulerStyle
import com.ykononenko.state.AppState
import com.ykononenko.state.AppStateGroups
import com.ykononenko.utils.isDecimalInput
import com.ykononenko.utils.isIntegerInput
import kotlin.math.roundToInt

/**
 * Модель нижней панели: список всех её элементов управления.
 *
 * Элементы хранят подпись, размер, строку, порядок, условие видимости и
 * действие. Фактическую раскладку выполняет Compose.
 */
class BottomBarModel(val controls: List<Control>) {

    /**
     * Возвращает видимые элементы, сгруппированные по строкам и отсортированные
     * по порядку.
     */
    fun visibleRows(session: EditorSession): List<List<Control>> =
        controls
            .filter { it.isVisible(session) }
            .sortedWith(compareBy({ it.row.ordinal }, { it.order }))
            .groupBy { it.row }
            .values
            .toList()

    companion object {

        /** Создаёт стандартный набор элементов нижней панели. */
        fun default(): BottomBarModel = BottomBarModel(
            settingsControls() + toolControls() + primaryControls()
        )
    }
}

private object Orders {

    const val SETTINGS_SIZE = 0
    const val SETTINGS_UNIT = 1
    const val SETTINGS_CELL_COUNT = 2
    const val SETTINGS_SCALE_PER_CELL = 3

    const val CORNER_TOP_LEFT = 0
    const val CORNER_TOP_RIGHT = 1
    const val CORNER_BOTTOM_LEFT = 2
    const val CORNER_BOTTOM_RIGHT = 3
    const val TOGGLE_ORIENTATION = 10
    const val RULER_STYLE = 20
    const val NORTH_COLOR = 21
    const val MEASUREMENT_COLOR = 22
    const val DELETE_MEASUREMENT = 30
    const val BATCH = 40
    const val ADD_NORTH_WITH_RULER = 60

    const val NORTH_SIZE_SLIDER = 0
    const val START_POINT_PLACEMENT = 0
    const val LOAD_PHOTO = 10
    const val START_MEASUREMENT = 10
    const val ADD_NORTH_WITHOUT_RULER = 20
    const val SAVE_POINT = 30
    const val SAVE_MEASUREMENT_POINT = 30
    const val MEASUREMENT_FONT_SLIDER = 40
    const val BUILD_RULER = 40
    const val SAVE_IMAGE = 50
}

private fun settingsControls(): List<Control> = listOf(
    TextFieldControl(
        title = "Введите размер: ",
        size = DpSize(80.dp, 48.dp),
        row = ControlRow.SETTINGS,
        order = Orders.SETTINGS_SIZE,
        visible = { it.appState == AppState.POINTS_SET },
        value = { it.mmText },
        filter = ::isDecimalInput,
        onValueChange = { session, value -> session.updateMmText(value) }
    ),
    SelectControl(
        title = "Единица измерения",
        size = DpSize(80.dp, 48.dp),
        row = ControlRow.SETTINGS,
        order = Orders.SETTINGS_UNIT,
        visible = { it.appState == AppState.POINTS_SET },
        options = LengthUnit.entries,
        optionLabel = { it.label },
        selected = { it.unit },
        onSelect = { session, unit -> session.selectUnit(unit) },
        buttonLabel = { it.unit.label }
    ),
    TextFieldControl(
        title = "Ячеек: ",
        size = DpSize(60.dp, 48.dp),
        row = ControlRow.SETTINGS,
        order = Orders.SETTINGS_CELL_COUNT,
        visible = { it.appState == AppState.POINTS_SET },
        value = { it.cellCountText },
        filter = ::isIntegerInput,
        onValueChange = { session, value -> session.updateCellCountText(value) }
    ),
    TextFieldControl(
        title = "Цена деления: ",
        size = DpSize(70.dp, 48.dp),
        row = ControlRow.SETTINGS,
        order = Orders.SETTINGS_SCALE_PER_CELL,
        visible = { it.appState == AppState.POINTS_SET },
        value = { it.scaleText },
        filter = ::isDecimalInput,
        onValueChange = { session, value -> session.updateScaleText(value) }
    )
)

private fun toolControls(): List<Control> = listOf(
    MoveToCornerButton(Corner.TOP_LEFT, order = Orders.CORNER_TOP_LEFT),
    MoveToCornerButton(Corner.TOP_RIGHT, order = Orders.CORNER_TOP_RIGHT),
    MoveToCornerButton(Corner.BOTTOM_LEFT, order = Orders.CORNER_BOTTOM_LEFT),
    MoveToCornerButton(Corner.BOTTOM_RIGHT, order = Orders.CORNER_BOTTOM_RIGHT),
    ToggleOrientationButton(order = Orders.TOGGLE_ORIENTATION),
    SelectControl(
        title = "Стиль линейки",
        size = DpSize(150.dp, 48.dp),
        row = ControlRow.TOOLS,
        order = Orders.RULER_STYLE,
        visible = {
            it.appState == AppState.RULER_PLACED && it.northArrow == null
        },
        options = RulerStyle.entries,
        optionLabel = { it.label },
        selected = { it.ruler?.style ?: RulerStyle.BLOCKS },
        onSelect = { session, style -> session.setRulerStyle(style) },
        buttonLabel = { "Стиль линейки" }
    ),
    SelectControl(
        title = "Цвет указателя",
        size = DpSize(150.dp, 48.dp),
        row = ControlRow.TOOLS,
        order = Orders.NORTH_COLOR,
        visible = { it.northArrow != null },
        options = NorthArrowStyle.entries,
        optionLabel = { it.label },
        selected = { it.northArrow?.style ?: it.northStyle },
        onSelect = { session, style -> session.selectNorthStyle(style) },
        buttonLabel = { "Цвет указателя" }
    ),
    SelectControl(
        title = "Цвет точек и линии",
        size = DpSize(170.dp, 48.dp),
        row = ControlRow.TOOLS,
        order = Orders.MEASUREMENT_COLOR,
        visible = { it.appState == AppState.MEASURING },
        options = MeasurementColor.entries,
        optionLabel = { it.label },
        selected = { it.measurementColor },
        onSelect = { session, color -> session.selectMeasurementColor(color) },
        buttonLabel = { "Цвет точек и линии" }
    ),
    DeleteMeasurementButton(order = Orders.DELETE_MEASUREMENT),
    BatchButton(order = Orders.BATCH),
    AddNorthButton(
        from = AppStateGroups.CAN_ADD_NORTH_WITH_RULER,
        row = ControlRow.TOOLS,
        order = Orders.ADD_NORTH_WITH_RULER
    )
)

private fun primaryControls(): List<Control> = listOf(
    SliderControl(
        title = "Размер указателя: ",
        size = DpSize(160.dp, 48.dp),
        row = ControlRow.PRIMARY,
        order = Orders.NORTH_SIZE_SLIDER,
        visible = {
            it.appState == AppState.NORTH_PLACED && it.northArrow != null
        },
        value = { it.northArrow?.radiusFraction ?: NorthArrowData.DEFAULT_RADIUS_FRACTION },
        range = NorthArrowData.MIN_RADIUS_FRACTION..NorthArrowData.MAX_RADIUS_FRACTION,
        onValueChange = { session, value -> session.setNorthRadius(value) },
        valueLabel = { "${(it * 100f).roundToInt()}%" }
    ),
    AddNorthButton(
        from = AppStateGroups.CAN_ADD_NORTH_WITHOUT_RULER,
        row = ControlRow.PRIMARY,
        order = Orders.ADD_NORTH_WITHOUT_RULER
    ),
    SliderControl(
        title = "Размер шрифта: ",
        size = DpSize(160.dp, 48.dp),
        row = ControlRow.PRIMARY,
        order = Orders.MEASUREMENT_FONT_SLIDER,
        visible = { it.appState == AppState.MEASURING },
        value = { it.measurementFontSize },
        range = MeasurementData.MIN_FONT_PX..MeasurementData.MAX_FONT_PX,
        onValueChange = { session, value -> session.updateMeasurementFontSize(value) },
        valueLabel = { "${it.roundToInt()} px" }
    ),
    LoadPhotoButton(order = Orders.LOAD_PHOTO),
    StartPointPlacementButton(),
    StartMeasurementButton(order = Orders.START_MEASUREMENT),
    SavePointButton(number = 1, order = Orders.SAVE_POINT),
    SavePointButton(number = 2, order = Orders.SAVE_POINT),
    SaveMeasurementPointButton(number = 1, order = Orders.SAVE_MEASUREMENT_POINT),
    SaveMeasurementPointButton(number = 2, order = Orders.SAVE_MEASUREMENT_POINT),
    BuildRulerButton(order = Orders.BUILD_RULER),
    SaveImageButton(order = Orders.SAVE_IMAGE)
)
