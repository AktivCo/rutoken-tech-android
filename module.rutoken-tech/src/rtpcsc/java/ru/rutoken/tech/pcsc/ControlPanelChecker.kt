/*
 * Copyright (c) 2026, Aktiv-Soft JSC.
 * See the LICENSE file at the top-level directory of this distribution.
 * All Rights Reserved.
 */

package ru.rutoken.tech.pcsc

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PackageManager.NameNotFoundException
import android.os.Build

fun Context.isControlPanelMissing() = !isControlPanelInstalled()

private fun Context.isControlPanelInstalled(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(PCSC_PACKAGE_NAME, PackageManager.PackageInfoFlags.of(0))
            } else {
                packageManager.getPackageInfo(PCSC_PACKAGE_NAME, 0)
            }
            true
        } catch (e: NameNotFoundException) {
            false
        }
    } else {
        val application = packageManager.getInstalledApplications(0)
            .firstOrNull { it.packageName == PCSC_PACKAGE_NAME }
        application != null
    }
}
