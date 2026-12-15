package com.ykononenko.ui

import androidx.compose.ui.graphics.ImageBitmap
import com.ykononenko.controls.ImageFileService
import com.ykononenko.controls.ImageOperationResult
import com.ykononenko.controls.OpenImageResult
import com.ykononenko.logic.ImageConverter
import com.ykononenko.model.LengthUnit
import com.ykononenko.model.Measurement
import com.ykononenko.model.NorthArrowData
import com.ykononenko.model.RulerData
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
    ): OpenImageResult {
        val chooser = JFileChooser(initialDirectory?.takeIf { it.isDirectory }).apply {
            fileFilter = FileNameExtensionFilter(
                "Изображения (*.jpg, *.jpeg, *.png, *.bmp)",
                "jpg", "jpeg", "png", "bmp"
            )
            dialogTitle = "Выберите изображение"
        }
        if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) {
            return OpenImageResult.Cancelled
        }

        val file = chooser.selectedFile
        file.parentFile?.let(onDirectorySelected)
        val image = ImageConverter.decode(file)
        return if (image != null) {
            OpenImageResult.Success(image)
        } else {
            OpenImageResult.Failure(
                "Не удалось открыть изображение. Проверьте, что файл не повреждён " +
                    "и имеет формат JPG, PNG или BMP."
            )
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
    ): ImageOperationResult {
        val directory = initialDirectory?.takeIf { it.isDirectory }
        val chooser = JFileChooser(directory).apply {
            fileFilter = FileNameExtensionFilter("PNG (*.png)", "png")
            selectedFile = if (directory != null) {
                File(directory, "result.png")
            } else {
                File("result.png")
            }
        }
        if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) {
            return ImageOperationResult.Cancelled
        }

        val file = chooser.selectedFile
        file.parentFile?.let(onDirectorySelected)
        val out = if (file.extension.isBlank()) File("${file.absolutePath}.png") else file

        return try {
            ImageConverter.renderToFile(
                image = image,
                ruler = ruler,
                northArrow = northArrow,
                measurements = measurements,
                unit = unit,
                targetFile = out
            )
            ImageOperationResult.Success
        } catch (e: Exception) {
            ImageOperationResult.Failure(
                "Не удалось сохранить изображение. Проверьте, что выбрана " +
                    "доступная папка и на диске достаточно места.",
                cause = e
            )
        }
    }
}
