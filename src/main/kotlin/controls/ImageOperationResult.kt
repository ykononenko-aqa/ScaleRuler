package com.ykononenko.controls

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Результат операции сохранения изображения.
 */
sealed interface ImageOperationResult {

    /** Файл успешно сохранён. */
    data object Success : ImageOperationResult

    /** Пользователь отменил выбор файла. */
    data object Cancelled : ImageOperationResult

    /**
     * Операцию не удалось выполнить.
     *
     * @property message понятное пользователю сообщение об ошибке
     * @property cause исходное исключение, если оно есть
     */
    data class Failure(
        val message: String,
        val cause: Throwable? = null
    ) : ImageOperationResult
}

/**
 * Результат операции загрузки изображения.
 */
sealed interface OpenImageResult {

    /** Изображение успешно загружено. */
    data class Success(val image: ImageBitmap) : OpenImageResult

    /** Пользователь отменил выбор файла. */
    data object Cancelled : OpenImageResult

    /**
     * Изображение не удалось прочитать или декодировать.
     *
     * @property message понятное пользователю сообщение об ошибке
     * @property cause исходное исключение, если оно есть
     */
    data class Failure(
        val message: String,
        val cause: Throwable? = null
    ) : OpenImageResult
}
