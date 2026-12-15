package com.ykononenko.logic

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.ykononenko.model.LengthUnit
import com.ykononenko.model.Measurement
import com.ykononenko.model.NorthArrowData
import com.ykononenko.model.RulerData
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image as SkiaImage
import org.jetbrains.skia.Surface
import java.io.File

/**
 * Конвертация изображений через Skia: подготовка поверхности для рисования и
 * сохранение результата в PNG.
 */
object ImageConverter {

    /**
     * Декодирует файл изображения в [ImageBitmap].
     *
     * @param file файл изображения (JPG/PNG/BMP)
     * @return изображение или `null`, если файл не удалось прочитать или декодировать
     */
    fun decode(file: File): ImageBitmap? =
        runCatching {
            SkiaImage.makeFromEncoded(file.readBytes()).toComposeImageBitmap()
        }.getOrNull()

    /**
     * Создаёт поверхность с изображением и, при наличии, нанесённой линейкой,
     * размерными линиями и указателем на север.
     *
     * Владелец возвращаемой поверхности — вызывающий код: её нужно закрыть
     * методом [Surface.close] после использования.
     *
     * @param image исходное изображение
     * @param ruler линейка для наложения или `null`, чтобы вернуть только изображение
     * @param northArrow указатель на север или `null`
     * @param unit единица измерения для подписей линейки
     * @param measurements размерные линии в координатах изображения
     * @return поверхность в разрешении исходного изображения
     */
    fun bitmapToSurface(
        image: ImageBitmap,
        ruler: RulerData?,
        northArrow: NorthArrowData?,
        unit: LengthUnit,
        measurements: List<Measurement> = emptyList()
    ): Surface {
        val w = image.width
        val h = image.height
        val surface = Surface.makeRasterN32Premul(w, h)
        try {
            val canvas = surface.canvas
            val skiaImage = SkiaImage.makeFromBitmap(image.asSkiaBitmap())
            try {
                canvas.drawImage(skiaImage, 0f, 0f)
            } finally {
                skiaImage.close()
            }

            if (ruler != null) {
                RulerRenderers.of(ruler.style).draw(canvas, ruler, 1f, ruler.x, ruler.y, unit)
                MeasurementRenderer.draw(
                    canvas = canvas,
                    measurements = measurements,
                    ruler = ruler,
                    unit = unit,
                    scale = 1f,
                    offsetX = 0f,
                    offsetY = 0f
                )
            }

            if (northArrow != null) {
                NorthArrowRenderer.draw(canvas, northArrow, w, h, 1f, 0f, 0f)
            }

            return surface
        } catch (e: Exception) {
            surface.close()
            throw e
        }
    }

    /**
     * Рисует итоговое изображение и сохраняет его в PNG-файл, закрывая
     * поверхность в любом случае.
     *
     * @param image исходное изображение
     * @param ruler линейка для наложения или `null`
     * @param northArrow указатель на север или `null`
     * @param unit единица измерения для подписей линейки
     * @param measurements размерные линии в координатах изображения
     * @param targetFile файл для записи
     * @throws Exception если не удалось закодировать или записать изображение
     */
    fun renderToFile(
        image: ImageBitmap,
        ruler: RulerData?,
        northArrow: NorthArrowData?,
        unit: LengthUnit,
        measurements: List<Measurement>,
        targetFile: File
    ) {
        val surface = bitmapToSurface(image, ruler, northArrow, unit, measurements)
        try {
            surfaceToFile(surface, targetFile)
        } finally {
            surface.close()
        }
    }

    /**
     * Кодирует поверхность в PNG-файл.
     *
     * @param surface поверхность с итоговым изображением
     * @param targetFile файл для записи
     * @throws Exception если не удалось закодировать изображение
     */
    fun surfaceToFile(surface: Surface, targetFile: File) {
        val resultImage = surface.makeImageSnapshot()
        try {
            val encoded = resultImage.encodeToData(EncodedImageFormat.PNG, 100)
                ?: error("Не удалось закодировать изображение")
            try {
                targetFile.writeBytes(encoded.bytes)
            } finally {
                encoded.close()
            }
        } finally {
            resultImage.close()
        }
    }
}
