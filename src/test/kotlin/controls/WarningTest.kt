package com.ykononenko.controls

import com.ykononenko.measuringSession
import com.ykononenko.photoLoadedSession
import com.ykononenko.sessionWithRuler
import com.ykononenko.testImage
import com.ykononenko.model.Point
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WarningTest {

    @Test
    fun noDialogIsVisibleByDefault() {
        val session = photoLoadedSession()

        assertNull(session.activeDialog)
        assertNull(session.visibleDialog)
    }

    @Test
    fun northArrowDialogIsShownWhenRequested() {
        val session = photoLoadedSession()

        session.requestAddNorth()

        assertEquals(SessionDialog.NorthArrow, session.activeDialog)
        assertEquals(SessionDialog.NorthArrow, session.visibleDialog)
    }

    @Test
    fun suppressWarningsHidesWarningButKeepsItUnavailableUntilReenabled() {
        val session = photoLoadedSession()
        session.requestAddNorth()
        session.updateSuppressWarnings(true)

        assertEquals(SessionDialog.NorthArrow, session.activeDialog)
        assertNull(session.visibleDialog)

        session.updateSuppressWarnings(false)

        assertEquals(SessionDialog.NorthArrow, session.visibleDialog)
    }

    @Test
    fun measurementModeDialogIsShownWhenRequested() {
        val session = sessionWithRuler()

        session.requestMeasurementMode()

        assertEquals(SessionDialog.MeasurementMode, session.visibleDialog)
    }

    @Test
    fun measurementDeleteDialogIsShownWhenRequestedAndCanBeSuppressed() {
        val session = measuringSession()
        session.setMeasurementPoint(Point(1f, 2f))
        session.requestDeleteMeasurement()

        assertEquals(SessionDialog.MeasurementDelete, session.visibleDialog)

        session.updateSuppressWarnings(true)

        assertNull(session.visibleDialog)
    }

    @Test
    fun requestDeleteMeasurementDoesNothingWhenNothingToDelete() {
        val session = measuringSession()

        session.requestDeleteMeasurement()

        assertNull(session.activeDialog)
    }

    @Test
    fun newRequestReplacesPreviousDialog() {
        val session = sessionWithRuler()
        session.requestAddNorth()
        session.requestBatch()

        assertEquals(SessionDialog.Batch, session.activeDialog)
        assertEquals(SessionDialog.Batch, session.visibleDialog)
    }

    @Test
    fun dismissDialogClearsActiveDialog() {
        val session = photoLoadedSession()
        session.requestAddNorth()

        session.dismissDialog()

        assertNull(session.activeDialog)
        assertNull(session.visibleDialog)
    }

    @Test
    fun suppressWarningsDoesNotHideBatchDialog() {
        val session = sessionWithRuler()
        session.updateSuppressWarnings(true)
        session.requestBatch()

        assertEquals(SessionDialog.Batch, session.visibleDialog)
    }

    @Test
    fun resetForNewPhotoClearsActiveDialog() {
        val session = photoLoadedSession()
        session.requestAddNorth()

        session.resetForNewPhoto(testImage(300, 150))

        assertNull(session.activeDialog)
        assertNull(session.visibleDialog)
    }
}
