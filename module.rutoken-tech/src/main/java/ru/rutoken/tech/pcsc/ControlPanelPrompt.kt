/*
 * Copyright (c) 2026, Aktiv-Soft JSC.
 * See the LICENSE file at the top-level directory of this distribution.
 * All Rights Reserved.
 */

package ru.rutoken.tech.pcsc

import android.content.Context

class ControlPanelPrompt(private val context: Context) {
    private var isDismissed = false

    fun shouldShow() = !isDismissed && context.isControlPanelMissing()

    fun onDismissed() {
        isDismissed = true
    }
}
