package com.ykononenko.controls

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import com.ykononenko.controls.state.CalibrationState
import com.ykononenko.controls.state.CanvasState
import com.ykononenko.controls.state.DialogState
import com.ykononenko.controls.state.MeasurementState
import com.ykononenko.controls.state.NorthArrowState
import com.ykononenko.controls.state.RulerState
import com.ykononenko.logic.RulerFactory
import com.ykononenko.logic.distanceBetween
import com.ykononenko.model.AppPoints
import com.ykononenko.model.Corner
import com.ykononenko.model.LengthUnit
import com.ykononenko.model.MeasurementColor
import com.ykononenko.model.MeasurementData
import com.ykononenko.model.NorthArrowData
import com.ykononenko.model.NorthArrowStyle
import com.ykononenko.model.Point
import com.ykononenko.model.RulerData
import com.ykononenko.model.RulerStyle
import com.ykononenko.state.AppState
import com.ykononenko.utils.parsePositiveFloat
import com.ykononenko.utils.parsePositiveInt
import java.io.File

/**
 * Единое изменяемое состояние приложения.
 *
 * Остаётся фасадом над внутренними state-holder'ами: публичные свойства читают
 * их `mutableStateOf`-поля, поэтому Compose отслеживает изменения. Все переходы
 * по кнопкам выполняются через [StateButton], а действия над данными — через
 * методы этого класса.
 *
 * @param fileService сервис диалогов загрузки и сохранения изображений
 * @param bottomBar модель элементов нижней панели
 * @param settingsStore хранилище пользовательских настроек
 */
class EditorSession(
    val fileService: ImageFileService,
    val bottomBar: BottomBarModel = BottomBarModel.default(),
    private val settingsStore: SettingsStore = PropertiesSettingsStore()
) {

    private var settings: AppSettings = settingsStore.load()
    private val calibration = CalibrationState()
    private val canvas = CanvasState()
    private val rulerState = RulerState()
    private val northArrowState = NorthArrowState()
    private val measurementState = MeasurementState()
    private val dialogState = DialogState(
        initialSuppressWarnings = settings.suppressWarnings,
        initialLastDirectory = settings.lastDirectory
    )

    /** Текущее состояние сценария. */
    var appState: AppState by mutableStateOf(AppState.IDLE)
        private set

    /** Отключены ли информационные предупреждения. */
    val suppressWarnings: Boolean get() = dialogState.suppressWarnings

    /** Последняя папка, в которой пользователь выбирал файлы или папки. */
    val lastDirectory: String? get() = dialogState.lastDirectory

    /** Загруженное изображение или `null`. */
    val image: ImageBitmap? get() = canvas.image

    /** Расставленные пользователем точки. */
    val points: AppPoints get() = calibration.points

    /** Размерные линии и незавершённые точки режима измерений. */
    val measurements: MeasurementData get() = measurementState.data

    /** Цвет новых размерных линий. */
    val measurementColor: MeasurementColor get() = measurementState.measurementColor

    /** Размер шрифта подписей размерных линий в пикселях. */
    val measurementFontSize: Float get() = measurementState.measurementFontSize

    /** Размещённая линейка или `null`. */
    val ruler: RulerData? get() = rulerState.ruler

    /** Указатель на север или `null`. */
    val northArrow: NorthArrowData? get() = northArrowState.northArrow

    /** Выбранная единица измерения. */
    val unit: LengthUnit get() = rulerState.unit

    /** Текст поля реального размера. */
    val mmText: String get() = calibration.mmText

    /** Текст поля количества ячеек. */
    val cellCountText: String get() = calibration.cellCountText

    /** Текст поля цены деления. */
    val scaleText: String get() = calibration.scaleText

    /** Цвет указателя на север. */
    val northStyle: NorthArrowStyle get() = northArrowState.northStyle

    /** Размер области Canvas. */
    val canvasSize: Size get() = canvas.canvasSize

    /** Активный диалог сессии или `null`. */
    val activeDialog: SessionDialog? get() = dialogState.activeDialog

    /** Диалог, который нужно показать сейчас с учётом [suppressWarnings]. */
    val visibleDialog: SessionDialog? get() = dialogState.visibleDialog

    /** Текст последней ошибки операции или `null`. */
    val lastError: String? get() = dialogState.lastError

    /** Есть ли что удалять в режиме измерений. */
    val hasMeasurementToDelete: Boolean get() = measurementState.hasMeasurementToDelete

    /** Выполняет переход в новое состояние. Доступен только действиям пакета `controls`. */
    internal fun transitionTo(state: AppState) {
        appState = state
    }

    /** Сбрасывает данные документа под новое фото, сохраняя настройки инструментов. */
    fun resetForNewPhoto(image: ImageBitmap) {
        canvas.updateImage(image)
        calibration.reset()
        measurementState.clearData()
        rulerState.reset()
        northArrowState.clearArrow()
        dialogState.clearTransient()
    }

    /** Фиксирует ожидающую калибровочную точку как первую или вторую. */
    fun commitPendingPoint(number: Int): Boolean =
        calibration.commitPendingPoint(number)

    /** Рассчитывает масштаб по точкам и введённому размеру и создаёт линейку. */
    fun buildRulerFromInputs(): Boolean {
        val mm = parsePositiveFloat(calibration.mmText) ?: return false
        val cellCount = parsePositiveInt(calibration.cellCountText) ?: return false
        val scalePerCell = parsePositiveFloat(calibration.scaleText) ?: return false
        val p1 = calibration.points.point1 ?: return false
        val p2 = calibration.points.point2 ?: return false
        val image = canvas.image ?: return false
        val distance = distanceBetween(p1, p2)
        if (distance <= 0f) return false

        rulerState.updateRuler(
            RulerFactory.create(
                image = image,
                scalePxPerMm = distance / mm,
                cellCount = cellCount,
                scalePerCell = scalePerCell,
                unit = rulerState.unit
            )
        )
        northArrowState.clearArrow()
        calibration.clearPoints()
        return true
    }

    /** Создаёт указатель на север в правом верхнем углу изображения. */
    fun createNorthArrow(): Boolean {
        val image = canvas.image ?: return false
        northArrowState.create(image.width, image.height)
        if (appState == AppState.PHOTO_LOADED) {
            rulerState.clearRuler()
        }
        clearDialog(SessionDialog.NorthArrow)
        measurementState.clearInProgress()
        return true
    }

    /** Открывает диалог выбора изображения с последней использованной папкой. */
    fun openImage(): OpenImageResult {
        dialogState.updateError(null)
        val result = fileService.openImage(
            initialDirectory = dialogState.lastDirectory?.let(::File),
            onDirectorySelected = { updateLastDirectory(it.absolutePath) }
        )
        if (result is OpenImageResult.Failure) {
            dialogState.updateError(result.message)
        }
        return result
    }

    /** Сохраняет текущее изображение с линейкой и указателем. */
    fun saveImage(): ImageOperationResult {
        dialogState.updateError(null)
        val image = canvas.image ?: run {
            val message = "Изображение не загружено."
            dialogState.updateError(message)
            return ImageOperationResult.Failure(message)
        }
        val result = fileService.saveImage(
            image = image,
            ruler = rulerState.ruler,
            northArrow = northArrowState.northArrow,
            measurements = measurementState.data.items,
            unit = rulerState.unit,
            initialDirectory = dialogState.lastDirectory?.let(::File),
            onDirectorySelected = { updateLastDirectory(it.absolutePath) }
        )
        if (result is ImageOperationResult.Failure) {
            dialogState.updateError(result.message)
        }
        return result
    }

    /** Закрывает сообщение о последней ошибке. */
    fun dismissError() {
        dialogState.updateError(null)
    }

    /** Запоминает точку клика в координатах изображения. */
    fun setPendingPoint(imagePoint: Point) {
        calibration.setPendingPoint(imagePoint)
    }

    /** Запоминает временную точку режима измерений в координатах изображения. */
    fun setMeasurementPoint(imagePoint: Point) {
        measurementState.setPendingPoint(imagePoint)
    }

    /** Фиксирует ожидающую точку измерения как первую или завершает линию. */
    fun commitMeasurementPoint(number: Int): Boolean =
        measurementState.commitPendingPoint(number)

    /** Удаляет незавершённую точку или последнюю завершённую линию. */
    fun removeLastMeasurement() {
        measurementState.removeLastMeasurement()
        clearDialog(SessionDialog.MeasurementDelete)
    }

    /** Выбирает цвет новых размерных линий и, при необходимости, последней линии. */
    fun selectMeasurementColor(color: MeasurementColor) {
        measurementState.selectColor(color)
    }

    /** Устанавливает размер шрифта для последней и будущих размерных линий. */
    fun updateMeasurementFontSize(value: Float) {
        measurementState.updateFontSize(value)
    }

    /** Очищает незавершённые точки текущей линии, не удаляя готовые линии. */
    fun clearMeasurementInProgress() {
        measurementState.clearInProgress()
        clearDialog(SessionDialog.MeasurementDelete)
    }

    /** Смещает линейку на заданное расстояние в пикселях изображения. */
    fun moveRulerBy(deltaImage: Offset) {
        rulerState.moveBy(deltaImage)
    }

    /** Смещает указатель на север в пикселях изображения. */
    fun moveNorthBy(deltaImage: Offset) {
        northArrowState.moveBy(deltaImage)
    }

    /** Поворачивает указатель на север на заданный угол в радианах. */
    fun rotateNorth(angleRad: Float) {
        northArrowState.rotate(angleRad)
    }

    /** Перемещает указатель, если он есть, иначе линейку, в выбранный угол. */
    fun moveSelectionToCorner(corner: Corner) {
        val image = canvas.image ?: return
        if (!northArrowState.moveToCorner(corner, image.width, image.height)) {
            rulerState.moveToCorner(corner, image)
        }
    }

    /** Переключает ориентацию линейки. */
    fun toggleRulerOrientation() {
        val image = canvas.image ?: return
        rulerState.toggleOrientation(image)
    }

    /** Устанавливает единицу измерения. */
    fun selectUnit(value: LengthUnit) {
        rulerState.selectUnit(value)
    }

    /** Включает или отключает показ информационных предупреждений. */
    fun updateSuppressWarnings(value: Boolean) {
        dialogState.updateSuppressWarnings(value)
        saveSettings()
    }

    /** Запоминает последнюю папку, выбранную в диалогах файлов. */
    fun updateLastDirectory(path: String) {
        dialogState.updateLastDirectory(path)
        saveSettings()
    }

    private fun saveSettings() {
        settings = AppSettings(
            suppressWarnings = dialogState.suppressWarnings,
            lastDirectory = dialogState.lastDirectory
        )
        settingsStore.save(settings)
    }

    /** Устанавливает стиль отрисовки линейки. */
    fun setRulerStyle(style: RulerStyle) {
        rulerState.setStyle(style)
    }

    /** Устанавливает цвет указателя на север. */
    fun selectNorthStyle(style: NorthArrowStyle) {
        northArrowState.selectStyle(style)
    }

    /** Устанавливает размер указателя на север как долю короткой стороны. */
    fun setNorthRadius(fraction: Float) {
        northArrowState.setRadiusFraction(fraction)
    }

    /** Обновляет текст реального размера, если ввод допустим. */
    fun updateMmText(value: String) {
        calibration.updateMmText(value)
    }

    /** Обновляет текст количества ячеек, если ввод допустим. */
    fun updateCellCountText(value: String) {
        calibration.updateCellCountText(value)
    }

    /** Обновляет текст цены деления, если ввод допустим. */
    fun updateScaleText(value: String) {
        calibration.updateScaleText(value)
    }

    /** Запоминает размер области Canvas. */
    fun updateCanvasSize(size: Size) {
        canvas.updateCanvasSize(size)
    }

    /** Открывает указанный диалог, заменяя предыдущий. */
    fun requestDialog(dialog: SessionDialog) {
        dialogState.request(dialog)
    }

    /** Закрывает активный диалог. */
    fun dismissDialog() {
        dialogState.dismiss()
    }

    /** Открывает предупреждение перед добавлением указателя. */
    fun requestAddNorth() = requestDialog(SessionDialog.NorthArrow)

    /** Закрывает предупреждение без добавления указателя. */
    fun dismissNorthWarning() = clearDialog(SessionDialog.NorthArrow)

    /** Открывает предупреждение перед входом в режим измерений. */
    fun requestMeasurementMode() = requestDialog(SessionDialog.MeasurementMode)

    /** Закрывает предупреждение без входа в режим измерений. */
    fun dismissMeasurementModeWarning() = clearDialog(SessionDialog.MeasurementMode)

    /** Открывает предупреждение перед удалением измерения. */
    fun requestDeleteMeasurement() {
        if (hasMeasurementToDelete) requestDialog(SessionDialog.MeasurementDelete)
    }

    /** Закрывает предупреждение без удаления. */
    fun dismissDeleteMeasurementWarning() = clearDialog(SessionDialog.MeasurementDelete)

    /** Подтверждает удаление и закрывает предупреждение. */
    fun confirmDeleteMeasurement() {
        clearDialog(SessionDialog.MeasurementDelete)
        removeLastMeasurement()
    }

    /** Открывает диалог пакетной обработки. */
    fun requestBatch() = requestDialog(SessionDialog.Batch)

    /** Закрывает диалог пакетной обработки. */
    fun dismissBatch() = clearDialog(SessionDialog.Batch)

    private fun clearDialog(dialog: SessionDialog) {
        dialogState.clear(dialog)
    }
}
