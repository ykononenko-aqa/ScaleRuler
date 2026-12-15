package com.ykononenko.controls

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.ykononenko.FakeImageFileService
import com.ykononenko.FakeSettingsStore
import com.ykononenko.awaitingPoint1Session
import com.ykononenko.measuringSession
import com.ykononenko.photoLoadedSession
import com.ykononenko.press
import com.ykononenko.sessionWithMeasurement
import com.ykononenko.sessionWithNorth
import com.ykononenko.sessionWithPoints
import com.ykononenko.sessionWithRuler
import com.ykononenko.sessionWithRulerAndNorth
import com.ykononenko.state.AppState
import com.ykononenko.model.Corner
import com.ykononenko.model.LengthUnit
import com.ykononenko.model.Measurement
import com.ykononenko.model.MeasurementColor
import com.ykononenko.model.MeasurementData
import com.ykononenko.model.NorthArrowStyle
import com.ykononenko.model.Point
import com.ykononenko.model.RulerStyle
import java.io.File
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EditorSessionTest {

    @Test
    fun initialStateHasDefaults() {
        val session = EditorSession(
            FakeImageFileService(),
            settingsStore = FakeSettingsStore()
        )

        assertEquals(AppState.IDLE, session.appState)
        assertNull(session.image)
        assertNull(session.ruler)
        assertNull(session.northArrow)
        assertEquals(LengthUnit.MM, session.unit)
        assertEquals("5", session.cellCountText)
        assertEquals("1", session.scaleText)
        assertEquals("", session.mmText)
        assertNull(session.points.pendingPoint)
        assertNull(session.points.point1)
        assertNull(session.points.point2)
        assertNull(session.activeDialog)
        assertNull(session.visibleDialog)
        assertFalse(session.suppressWarnings)
        assertNull(session.lastDirectory)
    }

    @Test
    fun loadPhotoTransitionsAndResetsFields() {
        val service = FakeImageFileService()
        val session = EditorSession(service, settingsStore = FakeSettingsStore())
        session.updateMmText("12")
        session.updateCellCountText("8")
        session.updateScaleText("2")

        val image = com.ykononenko.testImage()
        service.openResult = OpenImageResult.Success(image)
        session.press("LoadPhotoButton")

        assertEquals(AppState.PHOTO_LOADED, session.appState)
        assertTrue(session.image === image)
        assertNull(session.ruler)
        assertNull(session.northArrow)
        assertEquals("", session.mmText)
        assertEquals("5", session.cellCountText)
        assertEquals("1", session.scaleText)
    }

    @Test
    fun loadPhotoCancelledLeavesStateAndImageUnchanged() {
        val service = FakeImageFileService(openResult = OpenImageResult.Cancelled)
        val session = EditorSession(service, settingsStore = FakeSettingsStore())

        session.press("LoadPhotoButton")

        assertEquals(AppState.IDLE, session.appState)
        assertNull(session.image)
    }

    @Test
    fun publicGettersReflectStateChanges() {
        val session = awaitingPoint1Session()

        session.updateMmText("10")
        session.setPendingPoint(Point(1f, 2f))

        assertEquals("10", session.mmText)
        assertEquals(Point(1f, 2f), session.points.pendingPoint)
    }

    @Test
    fun resetForNewPhotoClearsEditorDataButKeepsState() {
        val session = sessionWithRuler()
        assertEquals(AppState.RULER_PLACED, session.appState)
        session.selectUnit(LengthUnit.CM)
        session.setPendingPoint(Point(1f, 2f))
        session.updateMmText("77")
        session.updateCellCountText("9")
        session.updateScaleText("3")

        val newImage = com.ykononenko.testImage(300, 150)
        session.resetForNewPhoto(newImage)

        assertTrue(session.image === newImage)
        assertEquals(AppState.RULER_PLACED, session.appState)
        assertNull(session.ruler)
        assertNull(session.northArrow)
        assertNull(session.points.pendingPoint)
        assertNull(session.points.point1)
        assertNull(session.points.point2)
        assertEquals("", session.mmText)
        assertEquals("5", session.cellCountText)
        assertEquals("1", session.scaleText)
        assertEquals(LengthUnit.MM, session.unit)
    }

    @Test
    fun setPendingPointStoresImageCoordinates() {
        val session = awaitingPoint1Session()

        session.setPendingPoint(Point(42f, 24f))

        assertEquals(Point(42f, 24f), session.points.pendingPoint)
    }

    @Test
    fun commitPendingPointRequiresPendingPoint() {
        val session = awaitingPoint1Session()

        assertFalse(session.commitPendingPoint(1))
        assertNull(session.points.point1)
        assertNull(session.points.pendingPoint)
    }

    @Test
    fun commitPendingPointCommitsFirstPoint() {
        val session = awaitingPoint1Session()
        session.setPendingPoint(Point(10f, 20f))

        assertTrue(session.commitPendingPoint(1))

        assertEquals(Point(10f, 20f), session.points.point1)
        assertNull(session.points.pendingPoint)
    }

    @Test
    fun commitPendingPointCommitsSecondPoint() {
        val session = awaitingPoint1Session()
        session.setPendingPoint(Point(10f, 20f))
        assertTrue(session.commitPendingPoint(1))
        session.setPendingPoint(Point(80f, 70f))

        assertTrue(session.commitPendingPoint(2))

        assertEquals(Point(80f, 70f), session.points.point2)
        assertNull(session.points.pendingPoint)
    }

    @Test
    fun commitPendingPointRejectsUnknownNumber() {
        val session = awaitingPoint1Session()
        session.setPendingPoint(Point(10f, 20f))

        assertFalse(session.commitPendingPoint(3))
        assertNull(session.points.point1)
        assertNull(session.points.point2)
        assertEquals(Point(10f, 20f), session.points.pendingPoint)
    }

    @Test
    fun buildRulerFromInputsCreatesRulerAndClearsPoints() {
        val session = sessionWithPoints()
        assertEquals(AppState.POINTS_SET, session.appState)
        session.updateMmText("50")

        assertTrue(session.buildRulerFromInputs())

        assertNotNull(session.ruler)
        assertEquals(AppState.POINTS_SET, session.appState)
        assertNull(session.points.pendingPoint)
        assertNull(session.points.point1)
        assertNull(session.points.point2)
    }

    @Test
    fun buildRulerFromInputsRequiresPoints() {
        val session = photoLoadedSession()
        session.updateMmText("50")

        assertFalse(session.buildRulerFromInputs())

        assertNull(session.ruler)
    }

    @Test
    fun buildRulerFromInputsRejectsInvalidValuesAndKeepsPoints() {
        val session = sessionWithPoints()

        session.updateMmText("0")
        assertFalse(session.buildRulerFromInputs())
        assertNull(session.ruler)
        assertNotNull(session.points.point1)

        session.updateMmText("50")
        session.updateCellCountText("0")
        assertFalse(session.buildRulerFromInputs())
        assertNull(session.ruler)
        assertNotNull(session.points.point1)

        session.updateCellCountText("5")
        session.updateScaleText("0")
        assertFalse(session.buildRulerFromInputs())
        assertNull(session.ruler)
        assertNotNull(session.points.point1)

        session.updateScaleText("1")
        session.updateMmText("")
        assertFalse(session.buildRulerFromInputs())
        assertNull(session.ruler)
        assertNotNull(session.points.point1)
    }

    @Test
    fun createNorthArrowHidesWarningAndKeepsState() {
        val session = photoLoadedSession()
        session.requestAddNorth()
        assertEquals(SessionDialog.NorthArrow, session.visibleDialog)

        assertTrue(session.createNorthArrow())

        assertNotNull(session.northArrow)
        assertNull(session.visibleDialog)
        assertEquals(AppState.PHOTO_LOADED, session.appState)
        assertNull(session.ruler)
    }

    @Test
    fun createNorthArrowKeepsExistingRuler() {
        val session = sessionWithRuler()
        val ruler = assertNotNull(session.ruler)

        assertTrue(session.createNorthArrow())

        assertNotNull(session.northArrow)
        assertEquals(ruler, session.ruler)
        assertEquals(AppState.RULER_PLACED, session.appState)
    }

    @Test
    fun saveImageCallsServiceOnceAndKeepsState() {
        val service = FakeImageFileService()
        val session = sessionWithRuler(service)
        val state = session.appState
        val ruler = session.ruler

        assertTrue(session.saveImage() is ImageOperationResult.Success)

        assertEquals(1, service.saveCalls)
        assertTrue(service.savedImage === session.image)
        assertEquals(ruler, service.savedRuler)
        assertNull(service.savedNorthArrow)
        assertEquals(session.unit, service.savedUnit)
        assertEquals(state, session.appState)
    }

    @Test
    fun saveImageCancelledKeepsState() {
        val service = FakeImageFileService(saveResult = ImageOperationResult.Cancelled)
        val session = sessionWithRuler(service)
        val state = session.appState

        assertEquals(ImageOperationResult.Cancelled, session.saveImage())

        assertEquals(1, service.saveCalls)
        assertEquals(state, session.appState)
        assertNull(session.lastError)
    }

    @Test
    fun saveImageFailureStoresUserMessageAndPreservesCause() {
        val cause = IllegalStateException("disk full")
        val service = FakeImageFileService(
            saveResult = ImageOperationResult.Failure("Не удалось сохранить файл", cause)
        )
        val session = sessionWithRuler(service)

        val result = session.saveImage()

        assertEquals(ImageOperationResult.Failure("Не удалось сохранить файл", cause), result)
        assertEquals("Не удалось сохранить файл", session.lastError)
        session.dismissError()
        assertNull(session.lastError)
    }

    @Test
    fun openImageFailureStoresMessageAndDoesNotResetPhoto() {
        val session = sessionWithRuler()
        val state = session.appState
        val ruler = session.ruler
        session.fileService.let { service ->
            (service as FakeImageFileService).openResult =
                OpenImageResult.Failure("Не удалось открыть файл")
        }

        session.press("LoadPhotoButton")

        assertEquals(state, session.appState)
        assertEquals(ruler, session.ruler)
        assertEquals("Не удалось открыть файл", session.lastError)
    }

    @Test
    fun moveRulerByChangesCoordinatesAndKeepsState() {
        val session = sessionWithRuler()
        val before = assertNotNull(session.ruler)
        val state = session.appState

        session.moveRulerBy(Offset(5f, 7f))

        val after = assertNotNull(session.ruler)
        assertEquals(before.x + 5f, after.x)
        assertEquals(before.y + 7f, after.y)
        assertEquals(state, session.appState)
    }

    @Test
    fun moveNorthByChangesCoordinatesAndKeepsState() {
        val session = sessionWithNorth()
        val before = assertNotNull(session.northArrow)
        val state = session.appState

        session.moveNorthBy(Offset(6f, -4f))

        val after = assertNotNull(session.northArrow)
        assertEquals(before.centerX + 6f, after.centerX)
        assertEquals(before.centerY - 4f, after.centerY)
        assertEquals(state, session.appState)
    }

    @Test
    fun rotateNorthChangesAngleAndKeepsState() {
        val session = sessionWithNorth()
        val before = assertNotNull(session.northArrow)
        val state = session.appState

        session.rotateNorth(0.5f)

        val after = assertNotNull(session.northArrow)
        assertTrue(abs(after.angleRad - before.angleRad) > 1e-5f)
        assertEquals(state, session.appState)
    }

    @Test
    fun moveSelectionToCornerMovesNorthArrowWhenPresent() {
        val session = sessionWithNorth()
        val before = assertNotNull(session.northArrow)

        session.moveSelectionToCorner(Corner.TOP_LEFT)

        val after = assertNotNull(session.northArrow)
        assertTrue(before.centerX != after.centerX || before.centerY != after.centerY)
        assertEquals(AppState.NORTH_PLACED, session.appState)
        assertNull(session.ruler)
    }

    @Test
    fun moveSelectionToCornerMovesRulerWhenNoNorthArrow() {
        val session = sessionWithRuler()
        val before = assertNotNull(session.ruler)

        session.moveSelectionToCorner(Corner.TOP_LEFT)

        val after = assertNotNull(session.ruler)
        assertTrue(before.x != after.x || before.y != after.y)
        assertEquals(AppState.RULER_PLACED, session.appState)
        assertNull(session.northArrow)
    }

    @Test
    fun toggleRulerOrientationChangesOrientationAndKeepsState() {
        val session = sessionWithRuler()
        val before = assertNotNull(session.ruler).orientation

        session.toggleRulerOrientation()

        val after = assertNotNull(session.ruler).orientation
        assertTrue(before != after)
        assertEquals(AppState.RULER_PLACED, session.appState)
    }

    @Test
    fun selectUnitUpdatesUnit() {
        val session = sessionWithRuler()

        session.selectUnit(LengthUnit.CM)

        assertEquals(LengthUnit.CM, session.unit)
    }

    @Test
    fun setRulerStyleUpdatesRulerStyle() {
        val session = sessionWithRuler()

        session.setRulerStyle(RulerStyle.BAR_BLACK)

        assertEquals(RulerStyle.BAR_BLACK, assertNotNull(session.ruler).style)
    }

    @Test
    fun selectNorthStyleUpdatesNorthStyle() {
        val session = sessionWithNorth()

        session.selectNorthStyle(NorthArrowStyle.WHITE)

        assertEquals(NorthArrowStyle.WHITE, assertNotNull(session.northArrow).style)
    }

    @Test
    fun setNorthRadiusUpdatesRadiusFraction() {
        val session = sessionWithNorth()

        session.setNorthRadius(0.25f)

        assertEquals(0.25f, assertNotNull(session.northArrow).radiusFraction)
    }

    @Test
    fun textAndCanvasInputsAreStored() {
        val session = sessionWithRuler()

        session.updateMmText("42")
        session.updateCellCountText("6")
        session.updateScaleText("2.5")
        session.updateCanvasSize(Size(640f, 480f))

        assertEquals("42", session.mmText)
        assertEquals("6", session.cellCountText)
        assertEquals("2.5", session.scaleText)
        assertEquals(Size(640f, 480f), session.canvasSize)
    }

    @Test
    fun requestAndDismissNorthWarning() {
        val session = photoLoadedSession()
        val state = session.appState

        session.requestAddNorth()
        assertEquals(SessionDialog.NorthArrow, session.visibleDialog)
        assertEquals(state, session.appState)

        session.dismissNorthWarning()
        assertNull(session.visibleDialog)
        assertEquals(state, session.appState)
    }

    @Test
    fun requestAndDismissBatchDialog() {
        val session = photoLoadedSession()
        val state = session.appState

        session.requestBatch()
        assertEquals(SessionDialog.Batch, session.visibleDialog)
        assertEquals(state, session.appState)

        session.dismissBatch()
        assertNull(session.visibleDialog)
        assertEquals(state, session.appState)
    }

    @Test
    fun suppressWarningsLoadsFromSettingsStore() {
        val store = FakeSettingsStore(AppSettings(suppressWarnings = true))

        val session = EditorSession(
            FakeImageFileService(),
            settingsStore = store
        )

        assertTrue(session.suppressWarnings)
        assertEquals(1, store.loadCalls)
    }

    @Test
    fun updateSuppressWarningsSavesSetting() {
        val store = FakeSettingsStore()
        val session = EditorSession(
            FakeImageFileService(),
            settingsStore = store
        )

        session.updateSuppressWarnings(true)

        assertTrue(session.suppressWarnings)
        assertEquals(1, store.saveCalls)
        assertEquals(AppSettings(suppressWarnings = true), store.savedSettings)
    }

    @Test
    fun lastDirectoryLoadsFromSettingsStore() {
        val store = FakeSettingsStore(AppSettings(lastDirectory = "/tmp/photos"))

        val session = EditorSession(
            FakeImageFileService(),
            settingsStore = store
        )

        assertEquals("/tmp/photos", session.lastDirectory)
    }

    @Test
    fun updateLastDirectorySavesSettingAndKeepsSuppressWarnings() {
        val store = FakeSettingsStore(AppSettings(suppressWarnings = true))
        val session = EditorSession(
            FakeImageFileService(),
            settingsStore = store
        )

        session.updateLastDirectory("/tmp/photos")

        assertEquals("/tmp/photos", session.lastDirectory)
        assertEquals(
            AppSettings(suppressWarnings = true, lastDirectory = "/tmp/photos"),
            store.savedSettings
        )
    }

    @Test
    fun updateSuppressWarningsKeepsLastDirectory() {
        val store = FakeSettingsStore(AppSettings(lastDirectory = "/tmp/photos"))
        val session = EditorSession(
            FakeImageFileService(),
            settingsStore = store
        )

        session.updateSuppressWarnings(true)

        assertEquals("/tmp/photos", session.lastDirectory)
        assertEquals(
            AppSettings(suppressWarnings = true, lastDirectory = "/tmp/photos"),
            store.savedSettings
        )
    }

    @Test
    fun openImageUsesLastDirectoryAndRemembersSelectedDirectory() {
        val store = FakeSettingsStore(AppSettings(lastDirectory = "/tmp/photos"))
        val service = FakeImageFileService()
        val selectedDirectory = File("/tmp/selected")
        service.directoryToReport = selectedDirectory
        service.openResult = OpenImageResult.Success(com.ykononenko.testImage())
        val session = EditorSession(service, settingsStore = store)

        session.press("LoadPhotoButton")

        assertEquals(File("/tmp/photos"), service.lastOpenInitialDirectory)
        assertEquals(selectedDirectory.absolutePath, session.lastDirectory)
        assertEquals(selectedDirectory.absolutePath, store.savedSettings?.lastDirectory)
    }

    @Test
    fun saveImageUsesLastDirectoryAndRemembersSelectedDirectory() {
        val store = FakeSettingsStore(AppSettings(lastDirectory = "/tmp/photos"))
        val service = FakeImageFileService()
        val selectedDirectory = File("/tmp/selected")
        val session = sessionWithRuler(service, store)
        service.directoryToReport = selectedDirectory
        assertEquals("/tmp/photos", session.lastDirectory)

        assertTrue(session.saveImage() is ImageOperationResult.Success)

        assertEquals(File("/tmp/photos"), service.lastSaveInitialDirectory)
        assertEquals(selectedDirectory.absolutePath, session.lastDirectory)
        assertEquals(selectedDirectory.absolutePath, store.savedSettings?.lastDirectory)
    }

    @Test
    fun resetForNewPhotoKeepsSuppressWarnings() {
        val store = FakeSettingsStore(AppSettings(suppressWarnings = true))
        val session = sessionWithRuler(settingsStore = store)
        assertTrue(session.suppressWarnings)

        session.resetForNewPhoto(com.ykononenko.testImage(300, 150))

        assertTrue(session.suppressWarnings)
    }

    @Test
    fun measurementPointsBuildCompletedLine() {
        val session = measuringSession()

        session.setMeasurementPoint(Point(10f, 20f))
        assertTrue(session.commitMeasurementPoint(1))
        assertEquals(Point(10f, 20f), session.measurements.point1)
        assertNull(session.measurements.pendingPoint)

        session.setMeasurementPoint(Point(110f, 20f))
        assertTrue(session.commitMeasurementPoint(2))

        assertEquals(
            listOf(Measurement(Point(10f, 20f), Point(110f, 20f), MeasurementColor.BLACK)),
            session.measurements.items
        )
        assertNull(session.measurements.point1)
        assertNull(session.measurements.pendingPoint)
    }

    @Test
    fun measurementPointsAccumulateMultipleLines() {
        val session = measuringSession()

        session.setMeasurementPoint(Point(0f, 0f))
        session.commitMeasurementPoint(1)
        session.setMeasurementPoint(Point(10f, 0f))
        session.commitMeasurementPoint(2)

        session.setMeasurementPoint(Point(0f, 10f))
        session.commitMeasurementPoint(1)
        session.setMeasurementPoint(Point(0f, 30f))
        session.commitMeasurementPoint(2)

        assertEquals(2, session.measurements.items.size)
    }

    @Test
    fun measurementCommitRequiresPendingAndFirstPoint() {
        val session = measuringSession()

        assertFalse(session.commitMeasurementPoint(1))

        session.setMeasurementPoint(Point(5f, 5f))
        assertFalse(session.commitMeasurementPoint(2))
        assertNull(session.measurements.point1)
        assertEquals(Point(5f, 5f), session.measurements.pendingPoint)
    }

    @Test
    fun measurementCommitRejectsUnknownNumber() {
        val session = measuringSession()

        session.setMeasurementPoint(Point(5f, 5f))
        assertFalse(session.commitMeasurementPoint(3))
        assertEquals(Point(5f, 5f), session.measurements.pendingPoint)
        assertNull(session.measurements.point1)
        assertTrue(session.measurements.items.isEmpty())
    }

    @Test
    fun removeMeasurementClearsPendingThenFirstPointThenLastLine() {
        val session = measuringSession()
        session.setMeasurementPoint(Point(1f, 1f))
        session.removeLastMeasurement()
        assertNull(session.measurements.pendingPoint)

        session.setMeasurementPoint(Point(2f, 2f))
        session.commitMeasurementPoint(1)
        session.removeLastMeasurement()
        assertNull(session.measurements.point1)

        session.setMeasurementPoint(Point(3f, 3f))
        session.commitMeasurementPoint(1)
        session.setMeasurementPoint(Point(4f, 4f))
        session.commitMeasurementPoint(2)
        assertEquals(1, session.measurements.items.size)

        session.removeLastMeasurement()
        assertTrue(session.measurements.items.isEmpty())
    }

    @Test
    fun measurementColorRecolorsLastLineWhenFirstPointNotSet() {
        val session = sessionWithMeasurement()

        session.selectMeasurementColor(MeasurementColor.WHITE)

        assertEquals(MeasurementColor.WHITE, session.measurementColor)
        assertEquals(
            MeasurementColor.WHITE,
            session.measurements.items.single().color
        )

        session.setMeasurementPoint(Point(0f, 20f))
        session.commitMeasurementPoint(1)
        session.setMeasurementPoint(Point(10f, 20f))
        session.commitMeasurementPoint(2)

        assertEquals(2, session.measurements.items.size)
        assertTrue(
            session.measurements.items.all { it.color == MeasurementColor.WHITE }
        )
    }

    @Test
    fun measurementColorDoesNotRecolorLastLineWhenFirstPointSet() {
        val session = sessionWithMeasurement()
        session.setMeasurementPoint(Point(0f, 10f))
        session.commitMeasurementPoint(1)

        session.selectMeasurementColor(MeasurementColor.WHITE)

        assertEquals(MeasurementColor.WHITE, session.measurementColor)
        assertEquals(
            MeasurementColor.BLACK,
            session.measurements.items.single().color
        )

        session.setMeasurementPoint(Point(10f, 10f))
        session.commitMeasurementPoint(2)

        assertEquals(MeasurementColor.BLACK, session.measurements.items[0].color)
        assertEquals(MeasurementColor.WHITE, session.measurements.items[1].color)
    }

    @Test
    fun measurementColorRecolorsOnlyLastLine() {
        val session = sessionWithMeasurement()
        session.setMeasurementPoint(Point(0f, 10f))
        session.commitMeasurementPoint(1)
        session.setMeasurementPoint(Point(10f, 10f))
        session.commitMeasurementPoint(2)
        assertEquals(2, session.measurements.items.size)

        session.selectMeasurementColor(MeasurementColor.WHITE)

        assertEquals(MeasurementColor.BLACK, session.measurements.items[0].color)
        assertEquals(MeasurementColor.WHITE, session.measurements.items[1].color)
    }

    @Test
    fun measurementColorWithPendingPointRecolorsLastLine() {
        val session = sessionWithMeasurement()
        session.setMeasurementPoint(Point(0f, 10f))
        assertNotNull(session.measurements.pendingPoint)
        assertNull(session.measurements.point1)

        session.selectMeasurementColor(MeasurementColor.WHITE)

        assertEquals(
            MeasurementColor.WHITE,
            session.measurements.items.single().color
        )
    }

    @Test
    fun measurementColorWithoutLinesOnlyUpdatesToolColor() {
        val session = measuringSession()

        session.selectMeasurementColor(MeasurementColor.WHITE)

        assertEquals(MeasurementColor.WHITE, session.measurementColor)
        assertTrue(session.measurements.items.isEmpty())
    }

    @Test
    fun measurementFontSizeIsClamped() {
        val session = measuringSession()

        session.updateMeasurementFontSize(1f)
        assertEquals(MeasurementData.MIN_FONT_PX, session.measurementFontSize)

        session.updateMeasurementFontSize(100f)
        assertEquals(MeasurementData.MAX_FONT_PX, session.measurementFontSize)

        session.updateMeasurementFontSize(24f)
        assertEquals(24f, session.measurementFontSize)
    }

    @Test
    fun resetForNewPhotoClearsMeasurementsButKeepsToolSettings() {
        val session = sessionWithMeasurement()
        session.selectMeasurementColor(MeasurementColor.WHITE)
        session.updateMeasurementFontSize(24f)

        session.resetForNewPhoto(com.ykononenko.testImage(300, 150))

        assertTrue(session.measurements.items.isEmpty())
        assertNull(session.measurements.pendingPoint)
        assertNull(session.measurements.point1)
        assertEquals(MeasurementColor.WHITE, session.measurementColor)
        assertEquals(24f, session.measurementFontSize)
    }

    @Test
    fun resetForNewPhotoKeepsToolSettings() {
        val store = FakeSettingsStore(AppSettings(suppressWarnings = true))
        val session = sessionWithRulerAndNorth(settingsStore = store)
        session.selectMeasurementColor(MeasurementColor.WHITE)
        session.updateMeasurementFontSize(24f)
        session.selectNorthStyle(NorthArrowStyle.WHITE)

        session.resetForNewPhoto(com.ykononenko.testImage(300, 150))

        assertTrue(session.suppressWarnings)
        assertEquals(MeasurementColor.WHITE, session.measurementColor)
        assertEquals(24f, session.measurementFontSize)
        assertEquals(NorthArrowStyle.WHITE, session.northStyle)
    }

    @Test
    fun saveImagePassesMeasurementsWithTheirFontSizes() {
        val service = FakeImageFileService()
        val session = sessionWithMeasurement(service)
        session.updateMeasurementFontSize(22f)

        assertTrue(session.saveImage() is ImageOperationResult.Success)

        assertEquals(session.measurements.items, service.savedMeasurements)
        assertEquals(22f, service.savedMeasurements.single().fontSizePx)
    }

    @Test
    fun fontSizeAffectsOnlyLastMeasurement() {
        val session = sessionWithMeasurement()

        session.setMeasurementPoint(Point(0f, 10f))
        session.commitMeasurementPoint(1)
        session.setMeasurementPoint(Point(10f, 10f))
        session.commitMeasurementPoint(2)

        session.updateMeasurementFontSize(24f)

        assertEquals(MeasurementData.DEFAULT_FONT_PX, session.measurements.items[0].fontSizePx)
        assertEquals(24f, session.measurements.items[1].fontSizePx)

        session.setMeasurementPoint(Point(0f, 20f))
        session.commitMeasurementPoint(1)
        session.setMeasurementPoint(Point(10f, 20f))
        session.commitMeasurementPoint(2)

        session.updateMeasurementFontSize(32f)

        assertEquals(MeasurementData.DEFAULT_FONT_PX, session.measurements.items[0].fontSizePx)
        assertEquals(24f, session.measurements.items[1].fontSizePx)
        assertEquals(32f, session.measurements.items[2].fontSizePx)
    }
}
