package com.ykononenko.ui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.ykononenko.controls.ImageFileService
import com.ykononenko.logic.ImageConverter
import com.ykononenko.model.LengthUnit
import com.ykononenko.model.Measurement
import com.ykononenko.model.NorthArrowData
import com.ykononenko.model.RulerData
import org.jetbrains.skia.Image as SkiaImage
import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

/**
 * Реализация [ImageFileService] на системных диалогах Swing.
 */
class SwingImageFileService : ImageFileService {

    override fun openImage(
        initialDirectory: File?,
        onDirectorySelected: (File) -> Unit
    ): ImageBitmap? {
        val chooser = JFileChooser(initialDirectory?.takeIf { it.isDirectory }).apply {
            fileFilter = FileNameExtensionFilter(
                "Изображения (*.jpg, *.jpeg, *.png, *.bmp)",
                "jpg", "jpeg", "png", "bmp"
            )
            dialogTitle = "Выберите изображение"
        }
        if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) return null

        val file = chooser.selectedFile
        file.parentFile?.let(onDirectorySelected)
        return try {
            val bytes = file.readBytes()
            SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override fun saveImage(
        image: ImageBitmap,
        ruler: RulerData?,
        northArrow: NorthArrowData?,
        measurements: List<Measurement>,
        unit: LengthUnit,
        initialDirectory: File?,
        onDirectorySelected: (File) -> Unit
    ): Boolean {
        val directory = initialDirectory?.takeIf { it.isDirectory }
        val chooser = JFileChooser(directory).apply {
            fileFilter = FileNameExtensionFilter("PNG (*.png)", "png")
            selectedFile = if (directory != null) {
                File(directory, "result.png")
            } else {
                File("result.png")
            }
        }
        if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) return false

        val file = chooser.selectedFile
        file.parentFile?.let(onDirectorySelected)
        val out = if (file.extension.isBlank()) File("${file.absolutePath}.png") else file

        return try {
            val surface = ImageConverter.bitmapToSurface(
                image = image,
                ruler = ruler,
                northArrow = northArrow,
                measurements = measurements,
                unit = unit
            )
            ImageConverter.surfaceToFile(surface, out)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
