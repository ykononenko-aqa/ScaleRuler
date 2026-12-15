package com.ykononenko.controls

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
import com.ykononenko.testImage
import com.ykononenko.controls.buttons.BatchButton
import com.ykononenko.controls.buttons.BuildRulerButton
import com.ykononenko.controls.buttons.ConfirmAddNorthButton
import com.ykononenko.controls.buttons.ConfirmDeleteMeasurementButton
import com.ykononenko.controls.buttons.ConfirmStartMeasurementButton
import com.ykononenko.controls.buttons.MoveToCornerButton
import com.ykononenko.controls.buttons.SaveImageButton
import com.ykononenko.controls.buttons.SavePointButton
import com.ykononenko.controls.buttons.StartMeasurementButton
import com.ykononenko.controls.buttons.StartPointPlacementButton
import com.ykononenko.controls.buttons.ToggleOrientationButton
import com.ykononenko.model.Corner
import com.ykononenko.model.Point
import com.ykononenko.state.AppState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ButtonTransitionTest {

    @Test
    fun loadPhotoButtonTransitionsWhenImageOpened() {
        val service = FakeImageFileService()
        val session = EditorSession(service, settingsStore = FakeSettingsStore())
        val image = testImage()
        service.openResult = OpenImageResult.Success(image)

        session.press("LoadPhotoButton")

        assertEquals(AppState.PHOTO_LOADED, session.appState)
        assertTrue(session.image === image)
    }

    @Test
    fun loadPhotoButtonKeepsStateWhenOpenCancelled() {
        val service = FakeImageFileService(openResult = OpenImageResult.Cancelled)
        val session = EditorSession(service, settingsStore = FakeSettingsStore())

        session.press("LoadPhotoButton")

        assertEquals(AppState.IDLE, session.appState)
        assertNull(session.image)
    }

    @Test
    fun startPointPlacementEntersAwaitingFirstPoint() {
        val session = photoLoadedSession()

        StartPointPlacementButton().action(session)

        assertEquals(AppState.AWAITING_POINT_1, session.appState)
    }

    @Test
    fun startPointPlacementDoesNothingWithoutImage() {
        val session = EditorSession(
            FakeImageFileService(),
            settingsStore = FakeSettingsStore()
        )

        StartPointPlacementButton().action(session)

        assertEquals(AppState.IDLE, session.appState)
        assertNull(session.image)
    }

    @Test
    fun saveFirstPointRequiresPendingPoint() {
        val session = awaitingPoint1Session()

        SavePointButton(1).action(session)

        assertEquals(AppState.AWAITING_POINT_1, session.appState)
        assertNull(session.points.point1)
        assertNull(session.points.pendingPoint)
    }

    @Test
    fun saveFirstPointCommitsAndAdvances() {
        val session = awaitingPoint1Session()
        session.setPendingPoint(Point(11f, 22f))

        SavePointButton(1).action(session)

        assertEquals(AppState.AWAITING_POINT_2, session.appState)
        assertEquals(Point(11f, 22f), session.points.point1)
        assertNull(session.points.pendingPoint)
    }

    @Test
    fun saveSecondPointRequiresPendingPoint() {
        val session = awaitingPoint1Session()
        session.setPendingPoint(Point(1f, 1f))
        SavePointButton(1).action(session)
        assertEquals(AppState.AWAITING_POINT_2, session.appState)

        SavePointButton(2).action(session)

        assertEquals(AppState.AWAITING_POINT_2, session.appState)
        assertNull(session.points.point2)
        assertNull(session.points.pendingPoint)
    }

    @Test
    fun saveSecondPointCommitsAndCompletesPoints() {
        val session = awaitingPoint1Session()
        session.setPendingPoint(Point(10f, 20f))
        SavePointButton(1).action(session)
        session.setPendingPoint(Point(80f, 70f))

        SavePointButton(2).action(session)

        assertEquals(AppState.POINTS_SET, session.appState)
        assertEquals(Point(80f, 70f), session.points.point2)
        assertNull(session.points.pendingPoint)
    }

    @Test
    fun buildRulerButtonTransitionsOnSuccess() {
        val session = sessionWithPoints()
        session.updateMmText("50")

        BuildRulerButton().action(session)

        assertEquals(AppState.RULER_PLACED, session.appState)
        assertNotNull(session.ruler)
    }

    @Test
    fun buildRulerButtonStaysOnFailure() {
        val session = sessionWithPoints()

        BuildRulerButton().action(session)

        assertEquals(AppState.POINTS_SET, session.appState)
        assertNull(session.ruler)
    }

    @Test
    fun saveImageButtonCallsServiceAndKeepsState() {
        val service = FakeImageFileService()
        val session = sessionWithRuler(service)
        val state = session.appState
        val ruler = session.ruler

        SaveImageButton().action(session)

        assertEquals(1, service.saveCalls)
        assertEquals(ruler, service.savedRuler)
        assertEquals(state, session.appState)
    }

    @Test
    fun saveImageButtonKeepsStateWhenCancelled() {
        val service = FakeImageFileService(saveResult = ImageOperationResult.Cancelled)
        val session = sessionWithRuler(service)
        val state = session.appState

        SaveImageButton().action(session)

        assertEquals(1, service.saveCalls)
        assertEquals(state, session.appState)
    }

    @Test
    fun saveImageButtonFromNorthPlacedSavesArrowAndKeepsState() {
        val service = FakeImageFileService()
        val session = sessionWithNorth(service)
        val state = session.appState
        val arrow = session.northArrow

        SaveImageButton().action(session)

        assertEquals(1, service.saveCalls)
        assertEquals(arrow, service.savedNorthArrow)
        assertNull(service.savedRuler)
        assertEquals(state, session.appState)
    }

    @Test
    fun addNorthButtonOpensWarningFromPhotoLoaded() {
        val session = photoLoadedSession()
        val state = session.appState

        session.press("AddNorthButton")

        assertEquals(SessionDialog.NorthArrow, session.visibleDialog)
        assertEquals(state, session.appState)
    }

    @Test
    fun addNorthButtonOpensWarningFromRulerPlaced() {
        val session = sessionWithRuler()
        val state = session.appState

        session.press("AddNorthButton")

        assertEquals(SessionDialog.NorthArrow, session.visibleDialog)
        assertEquals(state, session.appState)
    }

    @Test
    fun addNorthButtonCreatesArrowSilentlyWhenWarningsSuppressed() {
        val session = photoLoadedSession()
        session.updateSuppressWarnings(true)

        session.press("AddNorthButton")

        assertEquals(AppState.NORTH_PLACED, session.appState)
        assertNotNull(session.northArrow)
        assertNull(session.ruler)
        assertNull(session.visibleDialog)
    }

    @Test
    fun addNorthButtonCreatesArrowSilentlyFromRulerPlaced() {
        val session = sessionWithRuler()
        val ruler = session.ruler
        session.updateSuppressWarnings(true)

        session.press("AddNorthButton")

        assertEquals(AppState.NORTH_PLACED, session.appState)
        assertNotNull(session.northArrow)
        assertEquals(ruler, session.ruler)
        assertNull(session.visibleDialog)
    }

    @Test
    fun confirmAddNorthFromPhotoLoadedCreatesArrow() {
        val session = photoLoadedSession()
        session.requestAddNorth()
        assertEquals(SessionDialog.NorthArrow, session.visibleDialog)

        ConfirmAddNorthButton().action(session)

        assertEquals(AppState.NORTH_PLACED, session.appState)
        assertNotNull(session.northArrow)
        assertNull(session.ruler)
        assertNull(session.visibleDialog)
    }

    @Test
    fun confirmAddNorthFromRulerPlacedKeepsRuler() {
        val session = sessionWithRuler()
        val ruler = session.ruler
        session.requestAddNorth()

        ConfirmAddNorthButton().action(session)

        assertEquals(AppState.NORTH_PLACED, session.appState)
        assertEquals(ruler, session.ruler)
        assertNotNull(session.northArrow)
        assertNull(session.visibleDialog)
    }

    @Test
    fun toggleOrientationButtonChangesOrientationAndKeepsState() {
        val session = sessionWithRuler()
        val before = assertNotNull(session.ruler).orientation

        ToggleOrientationButton().action(session)

        val after = assertNotNull(session.ruler).orientation
        assertTrue(before != after)
        assertEquals(AppState.RULER_PLACED, session.appState)
    }

    @Test
    fun moveToCornerButtonMovesRulerWhenNoNorthArrow() {
        val session = sessionWithRuler()
        val before = assertNotNull(session.ruler)

        MoveToCornerButton(Corner.TOP_LEFT).action(session)

        val after = assertNotNull(session.ruler)
        assertTrue(before.x != after.x || before.y != after.y)
        assertEquals(AppState.RULER_PLACED, session.appState)
        assertNull(session.northArrow)
    }

    @Test
    fun moveToCornerButtonMovesNorthArrowWhenPresent() {
        val session = sessionWithNorth()
        val before = assertNotNull(session.northArrow)

        MoveToCornerButton(Corner.TOP_LEFT).action(session)

        val after = assertNotNull(session.northArrow)
        assertTrue(before.centerX != after.centerX || before.centerY != after.centerY)
        assertEquals(AppState.NORTH_PLACED, session.appState)
        assertNull(session.ruler)
    }

    @Test
    fun batchButtonOpensDialogAndKeepsState() {
        val session = sessionWithRuler()
        val state = session.appState

        BatchButton().action(session)

        assertEquals(SessionDialog.Batch, session.visibleDialog)
        assertEquals(state, session.appState)
    }

    @Test
    fun startMeasurementWarnsFromRulerPlacedAndConfirms() {
        val session = sessionWithRuler()

        session.press("StartMeasurementButton")

        assertEquals(SessionDialog.MeasurementMode, session.visibleDialog)
        assertEquals(AppState.RULER_PLACED, session.appState)

        ConfirmStartMeasurementButton().action(session)

        assertEquals(AppState.MEASURING, session.appState)
        assertNull(session.visibleDialog)
    }

    @Test
    fun startMeasurementWarnsFromNorthPlacedWithRuler() {
        val session = sessionWithRulerAndNorth()
        assertNotNull(session.ruler)

        session.press("StartMeasurementButton")
        assertEquals(SessionDialog.MeasurementMode, session.visibleDialog)
        assertEquals(AppState.NORTH_PLACED, session.appState)

        ConfirmStartMeasurementButton().action(session)

        assertEquals(AppState.MEASURING, session.appState)
    }

    @Test
    fun startMeasurementDoesNothingWithoutRuler() {
        val session = sessionWithNorth()
        assertNull(session.ruler)

        StartMeasurementButton().action(session)

        assertEquals(AppState.NORTH_PLACED, session.appState)
        assertNull(session.visibleDialog)
    }

    @Test
    fun startMeasurementEntersSilentlyWhenWarningsSuppressed() {
        val session = sessionWithRuler()
        session.updateSuppressWarnings(true)

        session.press("StartMeasurementButton")

        assertEquals(AppState.MEASURING, session.appState)
        assertNull(session.visibleDialog)
    }

    @Test
    fun deleteMeasurementWarnsAndConfirms() {
        val session = measuringSession()
        session.setMeasurementPoint(Point(1f, 2f))

        session.press("DeleteMeasurementButton")

        assertEquals(SessionDialog.MeasurementDelete, session.visibleDialog)
        assertEquals(Point(1f, 2f), session.measurements.pendingPoint)
        assertEquals(AppState.MEASURING, session.appState)

        ConfirmDeleteMeasurementButton().action(session)

        assertNull(session.measurements.pendingPoint)
        assertNull(session.visibleDialog)
        assertEquals(AppState.MEASURING, session.appState)
    }

    @Test
    fun deleteMeasurementRemovesSilentlyWhenWarningsSuppressed() {
        val session = sessionWithMeasurement()
        session.updateSuppressWarnings(true)

        session.press("DeleteMeasurementButton")

        assertTrue(session.measurements.items.isEmpty())
        assertNull(session.visibleDialog)
    }

    @Test
    fun addNorthFromMeasuringReturnsToExistingArrowWithoutRecreatingIt() {
        val session = measuringSession(withNorth = true)
        val arrow = session.northArrow
        val ruler = session.ruler
        session.setMeasurementPoint(Point(5f, 6f))

        session.press("AddNorthButton")

        assertEquals(AppState.NORTH_PLACED, session.appState)
        assertEquals(arrow, session.northArrow)
        assertEquals(ruler, session.ruler)
        assertNull(session.measurements.pendingPoint)
    }

    @Test
    fun addNorthFromMeasuringCreatesArrowAndKeepsRuler() {
        val session = measuringSession()
        val ruler = session.ruler
        session.setMeasurementPoint(Point(5f, 6f))

        session.press("AddNorthButton")
        assertEquals(SessionDialog.NorthArrow, session.visibleDialog)
        assertEquals(AppState.MEASURING, session.appState)

        ConfirmAddNorthButton().action(session)

        assertEquals(AppState.NORTH_PLACED, session.appState)
        assertNotNull(session.northArrow)
        assertEquals(ruler, session.ruler)
        assertNull(session.measurements.pendingPoint)
    }

    @Test
    fun saveAndBatchWorkFromMeasuring() {
        val service = FakeImageFileService()
        val session = sessionWithMeasurement(service)
        assertEquals(AppState.MEASURING, session.appState)

        SaveImageButton().action(session)

        assertEquals(1, service.saveCalls)
        assertEquals(session.measurements.items, service.savedMeasurements)
        assertEquals(AppState.MEASURING, session.appState)

        BatchButton().action(session)

        assertEquals(SessionDialog.Batch, session.visibleDialog)
        assertEquals(AppState.MEASURING, session.appState)
    }
}
