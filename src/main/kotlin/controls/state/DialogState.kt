package com.ykononenko.controls.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ykononenko.controls.SessionDialog
import com.ykononenko.controls.isWarning

internal class DialogState(
    initialSuppressWarnings: Boolean = false,
    initialLastDirectory: String? = null
) {

    var activeDialog: SessionDialog? by mutableStateOf(null)
        private set

    var suppressWarnings: Boolean by mutableStateOf(initialSuppressWarnings)
        private set

    var lastDirectory: String? by mutableStateOf(initialLastDirectory)
        private set

    var lastError: String? by mutableStateOf(null)
        private set

    val visibleDialog: SessionDialog?
        get() = activeDialog?.takeUnless { suppressWarnings && it.isWarning }

    fun request(dialog: SessionDialog) {
        activeDialog = dialog
    }

    fun dismiss() {
        activeDialog = null
    }

    fun clear(dialog: SessionDialog) {
        if (activeDialog == dialog) activeDialog = null
    }

    fun updateSuppressWarnings(value: Boolean) {
        suppressWarnings = value
    }

    fun updateLastDirectory(path: String) {
        lastDirectory = path
    }

    fun updateError(message: String?) {
        lastError = message
    }

    fun clearTransient() {
        activeDialog = null
        lastError = null
    }
}
