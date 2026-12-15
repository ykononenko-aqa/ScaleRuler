package com.ykononenko.logic

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.ykononenko.sessionWithMeasurement
import com.ykononenko.testImage
import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImageConverterTest {

    @TempDir
    lateinit var tempDir: File

    @Test
    fun bitmapToSurfaceDrawsMeasurementsAtImageResolution() {
        val session = sessionWithMeasurement()
        val image = assertNotNull(session.image)
        val ruler = assertNotNull(session.ruler)
        assertTrue(session.measurements.items.isNotEmpty())

        val surface = ImageConverter.bitmapToSurface(
            image = image,
            ruler = ruler,
            northArrow = null,
            unit = session.unit,
            measurements = session.measurements.items
        )

        try {
            assertEquals(image.width, surface.width)
            assertEquals(image.height, surface.height)
        } finally {
            surface.close()
        }
    }

    @Test
    fun renderToFileWritesPngAtImageResolution() {
        val image = testImage(37, 23)
        val output = File(tempDir, "result.png")

        ImageConverter.renderToFile(
            image = image,
            ruler = null,
            northArrow = null,
            unit = com.ykononenko.model.LengthUnit.MM,
            measurements = emptyList(),
            targetFile = output
        )

        assertTrue(output.isFile)
        val decoded = assertNotNull(ImageConverter.decode(output))
        assertEquals(37, decoded.width)
        assertEquals(23, decoded.height)
    }

    @Test
    fun renderToFilePreservesPixelChannelOrder() {
        val sourceSurface = Surface.makeRasterN32Premul(2, 2)
        sourceSurface.canvas.clear(Color.makeRGB(255, 0, 0))
        val snapshot = sourceSurface.makeImageSnapshot()
        val image: ImageBitmap = snapshot.toComposeImageBitmap()
        sourceSurface.close()

        val output = File(tempDir, "red.png")
        ImageConverter.renderToFile(
            image = image,
            ruler = null,
            northArrow = null,
            unit = com.ykononenko.model.LengthUnit.MM,
            measurements = emptyList(),
            targetFile = output
        )

        val decoded = assertNotNull(ImageConverter.decode(output))
        val pixels = IntArray(decoded.width * decoded.height)
        decoded.readPixels(pixels)
        assertTrue(pixels.all { it == Color.makeRGB(255, 0, 0) })
    }

    @Test
    fun decodeReturnsNullForInvalidFile() {
        val bad = File(tempDir, "bad.png").apply { writeText("not an image") }

        assertNull(ImageConverter.decode(bad))
    }
}
