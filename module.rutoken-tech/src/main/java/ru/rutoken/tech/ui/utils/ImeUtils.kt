/*
 * Copyright (c) 2024, Aktiv-Soft JSC.
 * See the LICENSE file at the top-level directory of this distribution.
 * All Rights Reserved.
 */

package ru.rutoken.tech.ui.utils

import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.SoftwareKeyboardController
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private const val FOCUS_REQUEST_DELAY_MILLIS = 150L

fun getHideKeyboardAction(focusManager: FocusManager, keyboardController: SoftwareKeyboardController?): () -> Unit {
    return {
        keyboardController?.hide()
        focusManager.clearFocus(true)
    }
}

suspend fun FocusRequester.requestTextInputFocus(keyboardController: SoftwareKeyboardController?) {
    delay(FOCUS_REQUEST_DELAY_MILLIS.milliseconds) // Some devices do not show keyboard on autofocus without this delay
    requestFocus()
    keyboardController?.show()
}
