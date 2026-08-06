/*
 * Copyright (c) 2026, Aktiv-Soft JSC.
 * See the LICENSE file at the top-level directory of this distribution.
 * All Rights Reserved.
 */

package ru.rutoken.tech

import ru.rutoken.rtpcscbridge.RtPcscBridge

class RutokenTechApplication : BaseApplication() {
    override fun onCreate() {
        super.onCreate()
        RtPcscBridge.setAppContext(this)
        RtPcscBridge.getTransportExtension().attachToLifecycle(this)
    }
}
