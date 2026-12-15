package com.ykononenko.logic

import com.ykononenko.model.LengthUnit
import com.ykononenko.model.Measurement
import com.ykononenko.model.NorthArrowData
import com.ykononenko.model.RulerData
import java.io.File

/**
 * Прогресс пакетной обработки.
 *
 * @property current номер обрабатываемого файла (с единицы)
 * @property total общее число файлов
 * @property fileName имя обрабатываемого файла
 */
data class BatchProgress(
    val current: Int = 0,
    val total: Int = 0,
    val fileName: String = ""
)

/**
 * Итог пакетной обработки.
 *
 * @property processed количество успешно обработанных файлов
 * @property total общее количество найденных файлов
 * @property failedFiles имена файлов, которые не удалось обработать
 * @property cancelled `true`, если обработка была отменена пользователем
 * @property fatalError общая ошибка запуска или `null`
 */
data class BatchResult(
    val processed: Int,
    val total: Int,
    val failedFiles: List<String> = emptyList(),
    val cancelled: Boolean = false,
    val fatalError: String? = null
)

/**
 * Пакетная обработка: наносит линейку одного масштаба на все изображения папки.
 *
 * Все фото должны быть сняты при одинаковых настройках камеры, иначе масштаб
 * линейки будет неверным.
 */
object BatchProcessor {

    /**
     * Обрабатывает все изображения из [sourceDir] и сохраняет результат в PNG
     * в [targetDir].
     *
     * Для каждого фото файл декодируется один раз, после чего линейка и
     * указатель подгоняются под его размеры через [RulerFactory.fitToImage] и
     * [NorthArrowFactory.fitToImage], сохраняя исходный масштаб. Ошибка
     * отдельного файла не прерывает обработку остальных.
     *
     * @param sourceDir папка с исходными изображениями (JPG/JPEG/PNG/BMP)
     * @param targetDir папка для сохранения результатов
     * @param ruler линейка, задающая масштаб (для всех фото одинаковый), или
     *   `null`, если наносится только указатель на север
     * @param northArrow указатель на север или `null`
     * @param unit единица измерения для подписей линейки
     * @param measurements размерные линии в координатах текущего изображения;
     *   координаты переносятся на все фото без масштабирования
     * @param isCancelled проверяется перед каждым файлом; при `true` обработка
     *   завершается с частичным результатом
     * @param onProgress обратный вызов прогресса
     * @return частичный или полный результат обработки
     */
    fun process(
        sourceDir: File,
        targetDir: File,
        ruler: RulerData?,
        northArrow: NorthArrowData?,
        unit: LengthUnit,
        measurements: List<Measurement> = emptyList(),
        isCancelled: () -> Boolean = { false },
        onProgress: (BatchProgress) -> Unit = {}
    ): BatchResult {
        if (!sourceDir.isDirectory) {
            return BatchResult(
                processed = 0,
                total = 0,
                fatalError = "Папка-источник не найдена."
            )
        }
        val sameDirectory = runCatching {
            sourceDir.canonicalFile == targetDir.canonicalFile
        }.getOrDefault(false)
        if (sameDirectory) {
            return BatchResult(
                processed = 0,
                total = 0,
                fatalError = "Папки-источник и приёмник должны различаться."
            )
        }
        if (!targetDir.isDirectory && !targetDir.mkdirs()) {
            return BatchResult(
                processed = 0,
                total = 0,
                fatalError = "Не удалось создать папку для сохранения."
            )
        }

        val extensions = listOf("jpg", "jpeg", "png", "bmp")
        val listed = sourceDir.listFiles { f ->
            f.isFile && f.extension.lowercase() in extensions
        }
        if (listed == null) {
            return BatchResult(
                processed = 0,
                total = 0,
                fatalError = "Не удалось прочитать папку-источник."
            )
        }
        val files = listed.sortedBy { it.name }

        var successCount = 0
        val failedFiles = mutableListOf<String>()
        var cancelled = false

        for ((index, file) in files.withIndex()) {
            if (isCancelled()) {
                cancelled = true
                break
            }
            onProgress(BatchProgress(index + 1, files.size, file.name))
            try {
                val image = ImageConverter.decode(file)
                    ?: error("Не удалось декодировать изображение")
                val adjustedRuler = ruler?.let {
                    RulerFactory.fitToImage(it, image.width, image.height, unit)
                }
                val adjustedNorth = northArrow?.let {
                    NorthArrowFactory.fitToImage(it, image.width, image.height)
                }
                val targetFile = File(targetDir, file.nameWithoutExtension + ".png")
                ImageConverter.renderToFile(
                    image = image,
                    ruler = adjustedRuler,
                    northArrow = adjustedNorth,
                    unit = unit,
                    measurements = measurements,
                    targetFile = targetFile
                )
                successCount++
            } catch (_: Exception) {
                failedFiles += file.name
            }
        }
        return BatchResult(
            processed = successCount,
            total = files.size,
            failedFiles = failedFiles,
            cancelled = cancelled
        )
    }
}
