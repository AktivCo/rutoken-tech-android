/*
 * Copyright (c) 2024, Aktiv-Soft JSC.
 * See the LICENSE file at the top-level directory of this distribution.
 * All Rights Reserved.
 */

package ru.rutoken.tech.ui.about

import androidx.navigation.NavGraphBuilder
import ru.rutoken.tech.ui.main.Destination
import ru.rutoken.tech.ui.main.composable

/**
 * About section destinations.
 */
sealed class AboutDestination(override val route: String) : Destination {
    data object About : AboutDestination("about/about")
}

fun NavGraphBuilder.addAboutDestinations(openDrawer: () -> Unit) {
    composable(AboutDestination.About) {
        AboutScreen(openDrawer)
    }
}