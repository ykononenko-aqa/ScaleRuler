package com.ykononenko

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.ykononenko.controls.AppSettings
import com.ykononenko.controls.ButtonControl
import com.ykononenko.controls.Control
import com.ykononenko.controls.EditorSession
import com.ykononenko.controls.ImageFileService
import com.ykononenko.controls.ImageOperationResult
import com.ykononenko.controls.OpenImageResult
import com.ykononenko.controls.SettingsStore
import com.ykononenko.controls.buttons.BuildRulerButton
import com.ykononenko.controls.buttons.ConfirmAddNorthButton
import com.ykononenko.controls.buttons.ConfirmStartMeasurementButton
import com.ykononenko.controls.buttons.SaveMeasurementPointButton
import com.ykononenko.controls.buttons.SavePointButton
import com.ykononenko.controls.buttons.StartMeasurementButton
import com.ykononenko.controls.buttons.StartPointPlacementButton
import com.ykononenko.model.LengthUnit
import com.ykononenko.model.Measurement
import com.ykononenko.model.NorthArrowData
import com.ykononenko.model.Point
import com.ykononenko.model.RulerData
import org.jetbrains.skia.Surface
import java.io.File

fun testImage(width: Int = 200, height: Int = 100): ImageBitmap {
    val surface = Surface.makeRasterN32Premul(width, height)
    return try {
        surface.makeImageSnapshot().toComposeImageBitmap()
    } finally {
        surface.close()
    }
}

class FakeImageFileService(
    var openResult: OpenImageResult = OpenImageResult.Cancelled,
    var saveResult: ImageOperationResult = ImageOperationResult.Success
) : ImageFileService {

    var directoryToReport: File? = null
    var lastOpenInitialDirectory: File? = null
        private set
    var lastSaveInitialDirectory: File? = null
        private set

    var saveCalls: Int = 0
        private set

    var savedImage: ImageBitmap? = null
        private set

    var savedRuler: RulerData? = null
        private set

    var savedNorthArrow: NorthArrowData? = null
        private set

    var savedUnit: LengthUnit? = null
        private set

    var savedMeasurements: List<Measurement> = emptyList()
        private set

    override fun openImage(
        initialDirectory: File?,
        onDirectorySelected: (File) -> Unit
    ): OpenImageResult {
        lastOpenInitialDirectory = initialDirectory
        directoryToReport?.let(onDirectorySelected)
        return openResult
    }

    override fun saveImage(
        image: ImageBitmap,
        ruler: RulerData?,
        northArrow: NorthArrowData?,
        measurements: List<Measurement>,
        unit: LengthUnit,
        initialDirectory: File?,
        onDirectorySelected: (File) -> Unit
    ): ImageOperationResult {
        lastSaveInitialDirectory = initialDirectory
        directoryToReport?.let(onDirectorySelected)
        saveCalls += 1
        savedImage = image
        savedRuler = ruler
        savedNorthArrow = northArrow
        savedMeasurements = measurements
        savedUnit = unit
        return saveResult
    }
}

class FakeSettingsStore(
    var settings: AppSettings = AppSettings()
) : SettingsStore {

    var loadCalls: Int = 0
        private set

    var saveCalls: Int = 0
        private set

    var savedSettings: AppSettings? = null
        private set

    override fun load(): AppSettings {
        loadCalls += 1
        return settings
    }

    override fun save(settings: AppSettings) {
        saveCalls += 1
        this.settings = settings
        savedSettings = settings
    }
}

fun EditorSession.controlByName(name: String): Control =
    bottomBar.controls.firstOrNull { it::class.simpleName == name }
        ?: error("Control $name is not present in the bottom bar model")

fun EditorSession.press(name: String) {
    val candidates = bottomBar.controls.filter {
        it::class.simpleName == name && it.isVisible(this)
    }
    val control = candidates.firstOrNull() ?: controlByName(name)
    (control as ButtonControl).action(this)
}

fun photoLoadedSession(
    service: FakeImageFileService = FakeImageFileService(),
    settingsStore: SettingsStore = FakeSettingsStore()
): EditorSession {
    val session = EditorSession(service, settingsStore = settingsStore)
    service.openResult = OpenImageResult.Success(testImage())
    session.press("LoadPhotoButton")
    return session
}

fun awaitingPoint1Session(
    service: FakeImageFileService = FakeImageFileService(),
    settingsStore: SettingsStore = FakeSettingsStore()
): EditorSession {
    val session = photoLoadedSession(service, settingsStore)
    StartPointPlacementButton().action(session)
    return session
}

fun sessionWithPoints(
    service: FakeImageFileService = FakeImageFileService(),
    settingsStore: SettingsStore = FakeSettingsStore()
): EditorSession {
    val session = awaitingPoint1Session(service, settingsStore)
    session.setPendingPoint(Point(20f, 30f))
    SavePointButton(1).action(session)
    session.setPendingPoint(Point(120f, 90f))
    SavePointButton(2).action(session)
    return session
}

fun sessionWithRuler(
    service: FakeImageFileService = FakeImageFileService(),
    settingsStore: SettingsStore = FakeSettingsStore()
): EditorSession {
    val session = sessionWithPoints(service, settingsStore)
    session.updateMmText("50")
    BuildRulerButton().action(session)
    return session
}

fun sessionWithNorth(
    service: FakeImageFileService = FakeImageFileService(),
    settingsStore: SettingsStore = FakeSettingsStore()
): EditorSession {
    val session = photoLoadedSession(service, settingsStore)
    session.requestAddNorth()
    ConfirmAddNorthButton().action(session)
    return session
}

fun sessionWithRulerAndNorth(
    service: FakeImageFileService = FakeImageFileService(),
    settingsStore: SettingsStore = FakeSettingsStore()
): EditorSession {
    val session = sessionWithRuler(service, settingsStore)
    session.requestAddNorth()
    ConfirmAddNorthButton().action(session)
    return session
}

fun measuringSession(
    service: FakeImageFileService = FakeImageFileService(),
    settingsStore: SettingsStore = FakeSettingsStore(),
    withNorth: Boolean = false
): EditorSession {
    val session = if (withNorth) {
        sessionWithRulerAndNorth(service, settingsStore)
    } else {
        sessionWithRuler(service, settingsStore)
    }
    StartMeasurementButton().action(session)
    ConfirmStartMeasurementButton().action(session)
    return session
}

fun sessionWithMeasurement(
    service: FakeImageFileService = FakeImageFileService(),
    settingsStore: SettingsStore = FakeSettingsStore()
): EditorSession {
    val session = measuringSession(service, settingsStore)
    session.setMeasurementPoint(Point(20f, 30f))
    SaveMeasurementPointButton(1).action(session)
    session.setMeasurementPoint(Point(120f, 30f))
    SaveMeasurementPointButton(2).action(session)
    return session
}

