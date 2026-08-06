/*
 * Copyright (c) 2024, Aktiv-Soft JSC.
 * See the LICENSE file at the top-level directory of this distribution.
 * All Rights Reserved.
 */

package ru.rutoken.tech.ui.main

import android.content.res.Configuration.UI_MODE_NIGHT_MASK
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.accompanist.navigation.material.ModalBottomSheetLayout
import com.google.accompanist.navigation.material.rememberBottomSheetNavigator
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.compose.koinInject
import org.koin.compose.koinInject
import ru.rutoken.tech.R
import ru.rutoken.tech.pcsc.ControlPanelPrompt
import ru.rutoken.tech.pcsc.isControlPanelPageAvailable
import ru.rutoken.tech.pcsc.launchControlPanelPage
import ru.rutoken.tech.pkcs11.Pkcs11Launcher
import ru.rutoken.tech.session.AppSessionHolder
import ru.rutoken.tech.ui.about.AboutDestination
import ru.rutoken.tech.ui.bank.BankDestination
import ru.rutoken.tech.ui.ca.CaDestination
import ru.rutoken.tech.ui.shift.ShiftDestination
import ru.rutoken.tech.ui.theme.RutokenTechTheme
import ru.rutoken.tech.ui.utils.clearNavGraph

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        expandAppColorsToSystemBars()
        lifecycle.addObserver(get<Pkcs11Launcher>())

        setContent {
            RutokenTechTheme {
                RootContent()
            }
        }
    }

    @Composable
    private fun RootContent() {
        val sessionHolder: AppSessionHolder = koinInject()
        val bottomSheetNavigator = rememberBottomSheetNavigator()
        val navController = rememberNavController(bottomSheetNavigator)

        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination?.route ?: BankDestination.Start.route

        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val openDrawer = { scope.launch { drawerState.open() } }
        val closeDrawer = { scope.launch { drawerState.close() } }

        val navigateToSection = { route: String ->
            sessionHolder.resetSession()
            navController.navigate(route) { clearNavGraph(navController) }
        }

        if (drawerState.isOpen) {
            BackHandler { closeDrawer() }
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(drawerState) {
                    MainDrawerContent(
                        currentDestination = currentDestination,
                        onCloseDrawer = { closeDrawer() },
                        onNavigateToBank = { navigateToSection(BankDestination.Start.route) },
                        onNavigateToCa = { navigateToSection(CaDestination.Start.route) },
                        onNavigateToAbout = { navigateToSection(AboutDestination.About.route) },
                        onNavigateToShift = { navigateToSection(ShiftDestination.Start.route) }
                    )
                }
            },
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ModalBottomSheetLayout(bottomSheetNavigator) {
                    MainNavHost(
                        navHostController = navController,
                        openDrawer = { openDrawer() }
                    )
                }
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                )
            }
        }

        ControlPanelPromptEffect(snackbarHostState)
    }

    @Composable
    private fun ControlPanelPromptEffect(snackbarHostState: SnackbarHostState) {
        val prompt: ControlPanelPrompt = koinInject()
        val context = LocalContext.current
        val message = stringResource(id = R.string.control_panel_required)
        val actionLabel = stringResource(id = R.string.control_panel_install)
            .takeIf { context.isControlPanelPageAvailable() }

        LaunchedEffect(Unit) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (!prompt.shouldShow()) return@repeatOnLifecycle

                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = actionLabel,
                    withDismissAction = true,
                    duration = SnackbarDuration.Indefinite
                )
                if (result == SnackbarResult.ActionPerformed) {
                    context.launchControlPanelPage()
                } else {
                    prompt.onDismissed()
                }
            }
        }
    }

    /**
     * We take this code from the [SystemBarStyle.auto] method, but we need to strictly set
     * isNavigationBarContrastEnforced to false so that we can't use the default implementation.
     */
    private fun expandAppColorsToSystemBars() {
        val navigationBarStyle = if ((resources.configuration.uiMode and UI_MODE_NIGHT_MASK) == UI_MODE_NIGHT_YES) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(navigationBarStyle = navigationBarStyle)
    }
}
