/*
 * Copyright (c) 2024, Aktiv-Soft JSC.
 * See the LICENSE file at the top-level directory of this distribution.
 * All Rights Reserved.
 */

package ru.rutoken.tech.ui.ca.generateobjects.certificate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.rutoken.tech.R
import ru.rutoken.tech.ui.ca.generateobjects.keypair.CkaID
import ru.rutoken.tech.ui.ca.generateobjects.keypair.convertToDefaultString
import ru.rutoken.tech.ui.components.BottomSheetDragHandle
import ru.rutoken.tech.ui.components.BottomSheetTitle
import ru.rutoken.tech.ui.components.ProgressIndicatorDialog
import ru.rutoken.tech.ui.components.StickyPrimaryButtonBox
import ru.rutoken.tech.ui.components.TextGroup
import ru.rutoken.tech.ui.components.TextGroupItem
import ru.rutoken.tech.ui.components.alertdialog.ConnectTokenDialog
import ru.rutoken.tech.ui.components.alertdialog.ErrorAlertDialog
import ru.rutoken.tech.ui.components.alertdialog.SimpleAlertDialog
import ru.rutoken.tech.ui.components.bottomSheetCornerShape
import ru.rutoken.tech.ui.theme.RutokenTechTheme
import ru.rutoken.tech.ui.utils.DialogState
import ru.rutoken.tech.ui.utils.bottomSheetWindowInsets
import ru.rutoken.tech.ui.utils.errorDialogData
import ru.rutoken.tech.ui.utils.expandedSheetState
import ru.rutoken.tech.ui.utils.getHideKeyboardAction
import ru.rutoken.tech.ui.utils.requestTextInputFocus

@Composable
fun GenerateCertificateScreen(
    viewModel: GenerateCertificateViewModel,
    onNavigateBack: () -> Unit,
    onLogout: () -> Unit,
) {
    val keyPairs by viewModel.keyPairs.observeAsState(emptyList())
    val selectedKeyPair by viewModel.selectedKeyPair.observeAsState()
    val owner by viewModel.owner.observeAsState(TextFieldValue())
    val shouldLogout by viewModel.shouldLogout.observeAsState(false)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    LaunchedEffect(shouldLogout) {
        if (shouldLogout) onLogout()
    }

    if (keyPairs.isNotEmpty() && selectedKeyPair != null) {
        GenerateCertificateBottomSheet(
            sheetState = sheetState,
            onDismissRequest = onNavigateBack,
            keyPairs = keyPairs,
            selectedKeyPair = selectedKeyPair!!,
            owner = owner,
            onKeyPairSelected = viewModel::onKeyPairSelected,
            onOwnerChanged = viewModel::onOwnerChanged,
            onGenerationButtonClicked = viewModel::generateGostCertificate
        )
    }

    ConnectTokenDialog(viewModel)
    ProgressIndicatorDialog(viewModel)
    SuccessDialog(
        viewModel = viewModel,
        onDismissOrConfirm = {
            scope.launch {
                sheetState.hide()
                if (!sheetState.isVisible) {
                    onNavigateBack()
                }
            }
        }
    )
    ErrorDialog(viewModel)
}

@Composable
fun GenerateCertificateBottomSheet(
    sheetState: SheetState,
    onDismissRequest: () -> Unit,
    keyPairs: List<CkaID>,
    selectedKeyPair: CkaID,
    owner: TextFieldValue,
    onKeyPairSelected: (CkaID) -> Unit,
    onOwnerChanged: (TextFieldValue) -> Unit,
    onGenerationButtonClicked: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { bottomSheetWindowInsets() },
        dragHandle = { BottomSheetDragHandle(sheetState = sheetState) },
        shape = bottomSheetCornerShape(sheetState = sheetState),
    ) {
        val buttonEnabled = owner.text.isNotEmpty()

        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val hideKeyboardAction =
            getHideKeyboardAction(focusManager = focusManager, keyboardController = keyboardController)

        BottomSheetTitle(stringResource(id = R.string.test_certificate_title))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .weight(weight = 1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KeyPairSelectionDropdownMenu(
                keyPairs = keyPairs,
                selectedKeyPair = selectedKeyPair,
                onItemClick = onKeyPairSelected
            )

            Spacer(Modifier.height(16.dp))

            OwnerTextField(value = owner, onValueChange = onOwnerChanged, hideKeyboardAction = hideKeyboardAction)

            Spacer(Modifier.height(24.dp))

            CertificateAttributesList()
        }

        StickyPrimaryButtonBox(
            text = stringResource(R.string.generate),
            offset = { IntOffset(x = 0, y = -sheetState.requireOffset().toInt()) },
            buttonEnabled = buttonEnabled,
            onClick = {
                hideKeyboardAction()
                onGenerationButtonClicked()
            }
        )
    }
}

@Composable
private fun KeyPairSelectionDropdownMenu(
    keyPairs: List<CkaID>,
    selectedKeyPair: CkaID,
    onItemClick: (keyPair: CkaID) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = menuExpanded,
        onExpandedChange = { menuExpanded = !menuExpanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = convertToDefaultString(selectedKeyPair),
            onValueChange = { /* Nothing to do */ },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            readOnly = true,
            label = { Text(stringResource(id = R.string.select_key_pair)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menuExpanded) },
            singleLine = true,
            shape = RoundedCornerShape(size = 12.dp),
        )

        ExposedDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainer),
            matchTextFieldWidth = false,
            shape = RoundedCornerShape(size = 12.dp)
        ) {
            keyPairs.forEach { keyPair ->
                DropdownMenuItem(
                    text = { Text(text = convertToDefaultString(keyPair), style = MaterialTheme.typography.bodyLarge) },
                    onClick = {
                        onItemClick(keyPair)
                        menuExpanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
private fun OwnerTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    hideKeyboardAction: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var isInitialFocusRequested by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (isInitialFocusRequested) return@LaunchedEffect

        focusRequester.requestTextInputFocus(keyboardController)
        isInitialFocusRequested = true
        bringIntoViewRequester.bringIntoView()
    }

    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it) },
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .focusRequester(focusRequester),
        label = { Text(text = stringResource(id = R.string.enter_owner)) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { hideKeyboardAction() }),
        singleLine = true,
        shape = RoundedCornerShape(size = 12.dp)
    )
}

@Composable
private fun CertificateAttributesList() {
    val titles = stringArrayResource(id = R.array.certificate_attributes_titles)
    val values = stringArrayResource(id = R.array.certificate_attributes_values)

    TextGroup(items = titles.zip(values).map { TextGroupItem(title = it.first, value = it.second) })
}

@Composable
private fun ConnectTokenDialog(viewModel: GenerateCertificateViewModel) {
    val showDialog by viewModel.connectTokenDelegate.showConnectTokenDialog.observeAsState(false)

    if (showDialog) {
        ConnectTokenDialog(onDismissRequest = { viewModel.connectTokenDelegate.onDismissConnectTokenDialog() })
    }
}

@Composable
private fun ProgressIndicatorDialog(viewModel: GenerateCertificateViewModel) {
    val showProgress by viewModel.showProgress.observeAsState(false)

    if (showProgress) {
        ProgressIndicatorDialog()
    }
}

@Composable
private fun SuccessDialog(viewModel: GenerateCertificateViewModel, onDismissOrConfirm: () -> Unit) {
    val dialogState by viewModel.successDialogState.observeAsState(DialogState())

    if (dialogState.showDialog) {
        SimpleAlertDialog(
            text = stringResource(id = dialogState.data.text!!),
            onDismissOrConfirm = {
                viewModel.dismissSuccessDialog()
                onDismissOrConfirm()
            }
        )
    }
}

@Composable
private fun ErrorDialog(viewModel: GenerateCertificateViewModel) {
    val dialogState by viewModel.errorDialogState.observeAsState(DialogState())

    if (dialogState.showDialog) {
        ErrorAlertDialog(
            title = stringResource(id = dialogState.errorDialogData.title),
            text = stringResource(id = dialogState.errorDialogData.text!!),
            onDismissOrConfirm = { viewModel.dismissErrorDialog() }
        )
    }
}

@PreviewLightDark
@Composable
private fun GenerateCertificateBottomSheetPreview() {
    RutokenTechTheme {
        val keyPairs = listOf(CkaID(), CkaID(), CkaID(), CkaID(), CkaID())
        GenerateCertificateBottomSheet(
            sheetState = expandedSheetState(),
            onDismissRequest = {},
            keyPairs = keyPairs,
            selectedKeyPair = keyPairs.first(),
            owner = TextFieldValue(),
            onKeyPairSelected = {},
            onOwnerChanged = {},
            onGenerationButtonClicked = {}
        )
    }
}
