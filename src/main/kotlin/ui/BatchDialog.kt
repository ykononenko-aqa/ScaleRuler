package com.ykononenko.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.Button
import androidx.compose.material.Card
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ykononenko.logic.BatchProcessor
import com.ykononenko.logic.BatchProgress
import com.ykononenko.logic.BatchResult
import com.ykononenko.model.LengthUnit
import com.ykononenko.model.Measurement
import com.ykononenko.model.NorthArrowData
import com.ykononenko.model.RulerData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import javax.swing.JFileChooser

/**
 * Диалог пакетной обработки: выбор папок и запуск нанесения линейки на все фото.
 *
 * Обработка выполняется в фоновом потоке ([Dispatchers.IO]), прогресс
 * передаётся через [MutableStateFlow] и собирается в UI-потоке. Кнопка
 * «Отмена» запрашивает остановку после текущего файла.
 *
 * @param ruler линейка, задающая масштаб для всех изображений, или `null`, если
 *   наносится только указатель на север
 * @param northArrow указатель на север или `null`
 * @param measurements размерные линии для нанесения на все фото
 * @param unit единица измерения для подписей линейки
 * @param lastDirectory последняя использованная папка
 * @param onDirectorySelected обработчик выбора папки
 * @param onDismiss закрытие диалога
 */
@Composable
fun BatchDialog(
    ruler: RulerData?,
    northArrow: NorthArrowData?,
    measurements: List<Measurement>,
    unit: LengthUnit,
    lastDirectory: String?,
    onDirectorySelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var sourceDir by remember { mutableStateOf<File?>(null) }
    var targetDir by remember { mutableStateOf<File?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var isCancelling by remember { mutableStateOf(false) }
    var resultMessage by remember { mutableStateOf<String?>(null) }
    val progressFlow = remember { MutableStateFlow(BatchProgress()) }
    val progress by progressFlow.collectAsState()
    val cancelRequested = remember { AtomicBoolean(false) }
    val scope = rememberCoroutineScope()

    Dialog(onDismissRequest = { if (!isProcessing) onDismiss() }) {
        Card(
            modifier = Modifier.width(400.dp).padding(16.dp),
            elevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Пакетная обработка", fontSize = 18.sp, style = MaterialTheme.typography.h6)

                // Папка-источник
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Источник: ", fontSize = 14.sp)
                    Text(
                        text = sourceDir?.absolutePath ?: "не выбрана",
                        fontSize = 12.sp,
                        color = MaterialTheme.colors.onSurface.copy(alpha = 0.6f)
                    )
                }
                Button(onClick = {
                    sourceDir = chooseDirectory(
                        title = "Выберите папку с фотографиями",
                        initialDirectory = lastDirectory,
                        onDirectorySelected = onDirectorySelected
                    )
                }) {
                    Text("Выбрать папку-источник")
                }

                // Папка-приёмник
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Приёмник: ", fontSize = 14.sp)
                    Text(
                        text = targetDir?.absolutePath ?: "не выбрана",
                        fontSize = 12.sp,
                        color = MaterialTheme.colors.onSurface.copy(alpha = 0.6f)
                    )
                }
                Button(onClick = {
                    targetDir = chooseDirectory(
                        title = "Выберите папку для сохранения",
                        initialDirectory = lastDirectory,
                        onDirectorySelected = onDirectorySelected
                    )
                }) {
                    Text("Выбрать папку-приёмник")
                }

                // Прогресс
                if (isProcessing) {
                    Text(progress.fileName, fontSize = 12.sp)
                    LinearProgressIndicator(
                        progress = if (progress.total > 0) {
                            progress.current.toFloat() / progress.total
                        } else {
                            0f
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("${progress.current} из ${progress.total}", fontSize = 12.sp)
                }

                // Сообщение о результате
                resultMessage?.let {
                    Text(it, fontSize = 14.sp, color = MaterialTheme.colors.primary)
                }

                // Кнопки
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (isProcessing) {
                        Button(
                            onClick = {
                                if (!isCancelling) {
                                    isCancelling = true
                                    cancelRequested.set(true)
                                }
                            },
                            enabled = !isCancelling
                        ) {
                            Text(if (isCancelling) "Отмена..." else "Отмена")
                        }
                    } else {
                        if (resultMessage != null) {
                            TextButton(onClick = onDismiss) {
                                Text("Закрыть")
                            }
                        } else {
                            TextButton(onClick = onDismiss) {
                                Text("Отмена")
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val src = sourceDir
                                    val tgt = targetDir
                                    if (src != null && tgt != null) {
                                        isProcessing = true
                                        isCancelling = false
                                        cancelRequested.set(false)
                                        resultMessage = null
                                        progressFlow.value = BatchProgress()
                                        scope.launch {
                                            val result = withContext(Dispatchers.IO) {
                                                BatchProcessor.process(
                                                    sourceDir = src,
                                                    targetDir = tgt,
                                                    ruler = ruler,
                                                    northArrow = northArrow,
                                                    unit = unit,
                                                    measurements = measurements,
                                                    isCancelled = { cancelRequested.get() },
                                                    onProgress = { progressFlow.value = it }
                                                )
                                            }
                                            resultMessage = formatBatchResult(result)
                                            isProcessing = false
                                            isCancelling = false
                                        }
                                    }
                                },
                                enabled = sourceDir != null && targetDir != null
                            ) {
                                Text("Запустить")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatBatchResult(result: BatchResult): String {
    result.fatalError?.let { return it }
    val summary = if (result.cancelled) {
        "Обработка отменена. Обработано ${result.processed} из ${result.total} файлов."
    } else {
        "Готово. Обработано ${result.processed} файлов."
    }
    if (result.failedFiles.isEmpty()) return summary
    return "$summary\nНе удалось обработать: ${result.failedFiles.joinToString(", ")}."
}

/**
 * Открывает системный диалог выбора папки.
 *
 * @param title заголовок диалога
 * @param initialDirectory папка, в которой откроется диалог
 * @param onDirectorySelected вызывается с выбранной папкой
 * @return выбранная папка или `null`, если пользователь отменил выбор
 */
private fun chooseDirectory(
    title: String,
    initialDirectory: String?,
    onDirectorySelected: (String) -> Unit
): File? {
    val directory = initialDirectory?.let(::File)?.takeIf { it.isDirectory }
    val chooser = JFileChooser(directory).apply {
        dialogTitle = title
        fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        isAcceptAllFileFilterUsed = false
    }
    return if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
        chooser.selectedFile.also { onDirectorySelected(it.absolutePath) }
    } else {
        null
    }
}
