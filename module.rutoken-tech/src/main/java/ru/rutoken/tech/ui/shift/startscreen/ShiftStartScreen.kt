/*
 * Copyright (c) 2025, Aktiv-Soft JSC.
 * See the LICENSE file at the top-level directory of this distribution.
 * All Rights Reserved.
 */

package ru.rutoken.tech.ui.shift.startscreen

import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.rutoken.tech.R
import ru.rutoken.tech.ui.User
import ru.rutoken.tech.ui.components.AppIcons
import ru.rutoken.tech.ui.components.CertificateCard
import ru.rutoken.tech.ui.components.MenuScreenTopAppBar
import ru.rutoken.tech.ui.components.PrimaryButtonBox
import ru.rutoken.tech.ui.components.RutokenTechTopAppBarAction
import ru.rutoken.tech.ui.components.alertdialog.ConfirmationAlertDialog
import ru.rutoken.tech.ui.theme.RutokenTechTheme
import ru.rutoken.tech.ui.theme.bodyMediumOnSurfaceVariant

@Composable
fun ShiftStartScreen(
    viewModel: ShiftStartScreenViewModel,
    onNavigateToUserLogin: () -> Unit,
    onNavigateToUserAdding: () -> Unit,
    openDrawer: () -> Unit,
) {
    val showDeleteUsersDialog by viewModel.showDeleteUsersDialog.observeAsState(false)
    if (showDeleteUsersDialog) {
        ConfirmationAlertDialog(
            text = stringResource(id = R.string.delete_all_users),
            dismissText = stringResource(id = R.string.cancel),
            confirmText = stringResource(id = R.string.delete),
            onDismiss = viewModel::onDismissDeleteUsersDialog,
            onConfirm = viewModel::deleteAllUsers
        )
    }

    LaunchedEffect(Unit) {
        viewModel.loadUsers()
    }

    val userLoginSessionLoaded by viewModel.loginAppSessionLoaded.observeAsState(false)
    LaunchedEffect(userLoginSessionLoaded) {
        if (userLoginSessionLoaded) {
            viewModel.onNavigateToUserLogin()
            onNavigateToUserLogin()
        }
    }

    val users by viewModel.users.observeAsState(emptyList())
    ShiftStartScreen(
        users = users,
        onDeleteUsers = viewModel::onShowDeleteUsersDialog,
        onUserClicked = viewModel::onUserClicked,
        onAddUserClicked = {
            viewModel.onNavigateToAddUser()
            onNavigateToUserAdding()
        },
        openDrawer = openDrawer
    )
}

@Composable
private fun ShiftStartScreen(
    users: List<User>,
    onDeleteUsers: () -> Unit,
    onUserClicked: (User) -> Unit,
    onAddUserClicked: () -> Unit,
    openDrawer: () -> Unit,
) {
    Scaffold(
        topBar = {
            MenuScreenTopAppBar(
                screenName = stringResource(id = R.string.shift_header_title),
                openDrawer = openDrawer,
                actions = listOf(
                    RutokenTechTopAppBarAction(
                        actionContent = if (users.isNotEmpty()) {
                            { AppIcons.Delete() }
                        } else {
                            { /* Nothing to show */ }
                        },
                        onActionClick = onDeleteUsers
                    )
                ),
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            UserList(modifier = Modifier.weight(1f, false), users = users, onUserClicked = onUserClicked)
            PrimaryButtonBox(text = stringResource(id = R.string.add_user)) {
                onAddUserClicked()
            }
        }
    }
}

@Composable
private fun UserList(modifier: Modifier, users: List<User>, onUserClicked: (User) -> Unit) {
    CompositionLocalProvider(
        LocalOverscrollConfiguration provides null
    ) {
        val verticalAlignment = if (users.isEmpty()) Alignment.CenterVertically else Alignment.Top
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, verticalAlignment)
        ) {
            if (users.isEmpty()) {
                Text(
                    text = stringResource(id = R.string.no_added_users),
                    style = bodyMediumOnSurfaceVariant,
                )
            } else {
                users.forEach {
                    CertificateCard(
                        name = it.name,
                        position = it.position ?: stringResource(R.string.not_set),
                        certificateExpirationDate = it.certificateExpirationDate,
                        errorText = it.errorText,
                        onClick = { onUserClicked(it) }
                    )
                }
            }
        }
    }
}

@Composable
@PreviewLightDark
private fun ShiftStartScreenWithUsersPreview() {
    val testUsers = listOf(
        User(0, "Иванов Михаил Романович", "Дизайнер", "07.03.2024"),
        User(1, "Иванов Михаил Романович", "Дизайнер", "08.03.2024"),
        User(
            2,
            "Иванов Михаил Романович",
            "Дизайнер",
            "07.03.2024",
            "Срок действия сертификата истек"
        ),
        User(
            5,
            "Иванов Михаил Романович",
            "Дизайнер",
            "07.03.2024",
            "Срок действия сертификата ещё не наступил"
        )
    )

    RutokenTechTheme {
        ShiftStartScreen(
            users = testUsers,
            onDeleteUsers = { },
            onUserClicked = {},
            onAddUserClicked = {},
            openDrawer = {}
        )
    }
}

@Composable
@PreviewLightDark
private fun ShiftStartScreenNoUsersPreview() {
    RutokenTechTheme {
        ShiftStartScreen(
            users = listOf(),
            onDeleteUsers = { },
            onUserClicked = {},
            onAddUserClicked = {},
            openDrawer = {}
        )
    }
}