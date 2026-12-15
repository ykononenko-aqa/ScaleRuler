package com.ykononenko.controls

import androidx.compose.ui.graphics.ImageBitmap
import com.ykononenko.model.LengthUnit
import com.ykononenko.model.Measurement
import com.ykononenko.model.NorthArrowData
import com.ykononenko.model.RulerData
import java.io.File

/**
 * Абстракция над диалогами загрузки и сохранения изображений.
 *
 * Позволяет тестировать действия приложения без открытия системных окон.
 */
interface ImageFileService {

    /**
     * Открывает диалог выбора изображения и загружает выбранный файл.
     *
     * @param initialDirectory папка, в которой откроется диалог
     * @param onDirectorySelected вызывается с папкой выбранного файла
     * @return результат загрузки: изображение, отмена или ошибка чтения
     */
    fun openImage(
        initialDirectory: File?,
        onDirectorySelected: (File) -> Unit
    ): OpenImageResult

    /**
     * Открывает диалог сохранения и записывает изображение вместе с линейкой,
     * указателем на север и размерными линиями в PNG.
     *
     * @param initialDirectory папка, в которой откроется диалог
     * @param onDirectorySelected вызывается с папкой выбранного файла
     * @return результат сохранения: успех, отмена или ошибка записи
     */
    fun saveImage(
        image: ImageBitmap,
        ruler: RulerData?,
        northArrow: NorthArrowData?,
        measurements: List<Measurement>,
        unit: LengthUnit,
        initialDirectory: File?,
        onDirectorySelected: (File) -> Unit
    ): ImageOperationResult
}
