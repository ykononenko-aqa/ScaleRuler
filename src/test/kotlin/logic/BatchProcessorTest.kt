package com.ykononenko.logic

import com.ykononenko.model.LengthUnit
import com.ykononenko.model.Measurement
import com.ykononenko.model.MeasurementColor
import com.ykononenko.model.Point
import com.ykononenko.model.RulerData
import com.ykononenko.testImage
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BatchProcessorTest {

    @TempDir
    lateinit var tempDir: File

    private fun sourceDir(): File = File(tempDir, "source").apply { mkdirs() }

    private fun targetDir(): File = File(tempDir, "target")

    private fun writeImage(file: File, width: Int = 20, height: Int = 10) {
        file.parentFile?.mkdirs()
        ImageConverter.renderToFile(
            image = testImage(width, height),
            ruler = null,
            northArrow = null,
            unit = LengthUnit.MM,
            measurements = emptyList(),
            targetFile = file
        )
    }

    @Test
    fun processesSupportedImagesAndCreatesTargetDirectory() {
        val source = sourceDir()
        writeImage(File(source, "b.jpg"))
        writeImage(File(source, "a.png"))
        File(source, "note.txt").writeText("not an image")
        val target = targetDir()

        val result = BatchProcessor.process(
            sourceDir = source,
            targetDir = target,
            ruler = null,
            northArrow = null,
            unit = LengthUnit.MM
        )

        assertEquals(2, result.processed)
        assertEquals(2, result.total)
        assertTrue(result.failedFiles.isEmpty())
        assertFalse(result.cancelled)
        assertTrue(target.isDirectory)
        assertTrue(File(target, "a.png").isFile)
        assertTrue(File(target, "b.png").isFile)
    }

    @Test
    fun failingFileDoesNotStopOthers() {
        val source = sourceDir()
        File(source, "a_bad.png").writeText("broken")
        writeImage(File(source, "b_good.png"))
        val target = targetDir()

        val result = BatchProcessor.process(
            sourceDir = source,
            targetDir = target,
            ruler = null,
            northArrow = null,
            unit = LengthUnit.MM
        )

        assertEquals(1, result.processed)
        assertEquals(2, result.total)
        assertEquals(listOf("a_bad.png"), result.failedFiles)
        assertTrue(File(target, "b_good.png").isFile)
        assertFalse(File(target, "a_bad.png").exists())
    }

    @Test
    fun cancellationStopsAfterCurrentFile() {
        val source = sourceDir()
        writeImage(File(source, "a.png"))
        writeImage(File(source, "b.png"))
        writeImage(File(source, "c.png"))
        val target = targetDir()
        var checks = 0
        val progressEvents = mutableListOf<BatchProgress>()

        val result = BatchProcessor.process(
            sourceDir = source,
            targetDir = target,
            ruler = null,
            northArrow = null,
            unit = LengthUnit.MM,
            isCancelled = { checks += 1; checks > 1 },
            onProgress = { progressEvents += it }
        )

        assertTrue(result.cancelled)
        assertEquals(1, result.processed)
        assertEquals(3, result.total)
        assertEquals(1, progressEvents.size)
        assertEquals("a.png", progressEvents.single().fileName)
        assertTrue(File(target, "a.png").isFile)
        assertFalse(File(target, "b.png").exists())
    }

    @Test
    fun rulerAndMeasurementsAreTransferredToDifferentSizedPhotos() {
        val source = sourceDir()
        writeImage(File(source, "wide.png"), width = 40, height = 10)
        writeImage(File(source, "tall.png"), width = 10, height = 40)
        val target = targetDir()
        val ruler = RulerData(
            x = 0f,
            y = 0f,
            scalePxPerMm = 2f,
            cellCount = 5,
            scalePerCell = 1f
        )
        val measurement = Measurement(
            point1 = Point(1f, 2f),
            point2 = Point(3f, 4f),
            color = MeasurementColor.BLACK,
            fontSizePx = 12f
        )

        val result = BatchProcessor.process(
            sourceDir = source,
            targetDir = target,
            ruler = ruler,
            northArrow = null,
            unit = LengthUnit.MM,
            measurements = listOf(measurement)
        )

        assertEquals(2, result.processed)
        val wide = assertNotNull(ImageConverter.decode(File(target, "wide.png")))
        val tall = assertNotNull(ImageConverter.decode(File(target, "tall.png")))
        assertEquals(40, wide.width)
        assertEquals(10, wide.height)
        assertEquals(10, tall.width)
        assertEquals(40, tall.height)
    }

    @Test
    fun missingSourceDirectoryReturnsFatalError() {
        val result = BatchProcessor.process(
            sourceDir = File(tempDir, "missing"),
            targetDir = targetDir(),
            ruler = null,
            northArrow = null,
            unit = LengthUnit.MM
        )

        assertEquals(0, result.processed)
        assertNotNull(result.fatalError)
        assertTrue(result.failedFiles.isEmpty())
    }

    @Test
    fun sameSourceAndTargetIsRejected() {
        val source = sourceDir()
        writeImage(File(source, "a.png"))

        val result = BatchProcessor.process(
            sourceDir = source,
            targetDir = source,
            ruler = null,
            northArrow = null,
            unit = LengthUnit.MM
        )

        assertEquals(0, result.processed)
        assertNotNull(result.fatalError)
        assertTrue(File(source, "a.png").isFile)
    }
}
