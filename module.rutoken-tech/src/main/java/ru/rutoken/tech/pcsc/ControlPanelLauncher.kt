/*
 * Copyright (c) 2026, Aktiv-Soft JSC.
 * See the LICENSE file at the top-level directory of this distribution.
 * All Rights Reserved.
 */

package ru.rutoken.tech.pcsc

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

const val PCSC_PACKAGE_NAME = "ru.rutoken"

private const val PCSC_STORE_URL = "market://details?id=$PCSC_PACKAGE_NAME"
private const val PCSC_RUSTORE_URL = "https://www.rustore.ru/catalog/app/$PCSC_PACKAGE_NAME"

private val storePageIntent get() = Intent(Intent.ACTION_VIEW, PCSC_STORE_URL.toUri())
private val ruStorePageIntent get() = Intent(Intent.ACTION_VIEW, PCSC_RUSTORE_URL.toUri())

fun Context.isControlPanelPageAvailable() = storePageIntent.resolveActivity(packageManager) != null

private fun Context.tryStartActivity(intent: Intent) = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}

fun Context.launchControlPanelPage() {
    if (!tryStartActivity(storePageIntent))
        tryStartActivity(ruStorePageIntent)
}
