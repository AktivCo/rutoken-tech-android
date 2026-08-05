/*
 * Copyright (c) 2024, Aktiv-Soft JSC.
 * See the LICENSE file at the top-level directory of this distribution.
 * All Rights Reserved.
 */

package ru.rutoken.tech.ui.bank.payments

import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.rutoken.tech.R
import ru.rutoken.tech.ui.bank.payments.UserActionType.SIGN
import ru.rutoken.tech.ui.components.AppIcons
import ru.rutoken.tech.ui.components.RutokenTechLargeTopAppBar
import ru.rutoken.tech.ui.components.RutokenTechTopAppBarAction
import ru.rutoken.tech.ui.components.SegmentedButtonRow
import ru.rutoken.tech.ui.theme.RutokenTechTheme
import ru.rutoken.tech.ui.utils.figmaPadding
import ru.rutoken.tech.utils.toDateString
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
fun PaymentsScreen(
    viewModel: PaymentsViewModel,
    onNavigateBack: () -> Unit,
    onPaymentClicked: (Payment) -> Unit,
    isOutgoingPaymentsSelected: Boolean = true,
) {
    val payments by viewModel.payments.observeAsState(listOf())

    PaymentsScreen(
        payments = payments,
        onNavigateBack = onNavigateBack,
        onResetPaymentsClicked = viewModel::onResetPaymentsClicked,
        onPaymentClicked = onPaymentClicked,
        isOutgoingPaymentsSelected = isOutgoingPaymentsSelected
    )
}

@Composable
private fun PaymentsScreen(
    payments: List<Payment>,
    onNavigateBack: () -> Unit,
    onResetPaymentsClicked: () -> Unit,
    onPaymentClicked: (Payment) -> Unit,
    isOutgoingPaymentsSelected: Boolean = true,
) {
    val incomingPayments = payments.filter { !it.isOutgoing() }
    val outgoingPayments = payments.filter { it.isOutgoing() }
    var showOutgoingPayments by rememberSaveable { mutableStateOf(isOutgoingPaymentsSelected) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            RutokenTechLargeTopAppBar(
                titleText = stringResource(id = R.string.payments_title),
                navigationIcon = { AppIcons.Back() },
                onNavigationIconClick = onNavigateBack,
                actions = listOf(
                    RutokenTechTopAppBarAction(
                        actionContent = { AppIcons.ResetData() },
                        onActionClick = onResetPaymentsClicked
                    )
                ),
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = innerPadding.calculateTopPadding())
                .consumeWindowInsets(innerPadding)
        ) {
            SegmentedButtonRow(
                onLeftSectionClicked = {
                    showOutgoingPayments = true
                    scope.launch { scrollState.scrollTo(0) }
                },
                onRightSectionClicked = {
                    showOutgoingPayments = false
                    scope.launch { scrollState.scrollTo(0) }
                },
                isLeftSectionSelected = showOutgoingPayments,
                leftSectionText = stringResource(R.string.outgoing_payments),
                rightSectionText = stringResource(R.string.incoming_payments)
            )
            Spacer(Modifier.height(12.dp))
            PaymentsGroup(
                payments = if (showOutgoingPayments) outgoingPayments else incomingPayments,
                scrollState = scrollState,
                onPaymentClicked = onPaymentClicked,
                listBottomPadding = innerPadding.calculateBottomPadding()
            )
        }
    }
}

@Composable
private fun PaymentsGroup(
    payments: List<Payment>,
    scrollState: ScrollState,
    onPaymentClicked: (Payment) -> Unit,
    listBottomPadding: Dp,
) {
    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        Column(modifier = Modifier.verticalScroll(scrollState)) {
            val archivedPayments = payments.filter { it.isArchived() }
            val activePayments = payments.filter { !it.isArchived() }

            if (activePayments.isNotEmpty())
                PaymentsGroup(payments = activePayments, forArchive = false, onPaymentClicked = onPaymentClicked)

            if (archivedPayments.isNotEmpty()) {
                if (activePayments.isNotEmpty())
                    Spacer(Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.archive),
                    modifier = Modifier.figmaPadding(10.dp, 4.dp, 10.dp, 16.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleLarge,
                )
                PaymentsGroup(payments = archivedPayments, forArchive = true, onPaymentClicked = onPaymentClicked)
            }
            Spacer(Modifier.height(listBottomPadding))
        }
    }
}

@Composable
private fun PaymentsGroup(payments: List<Payment>, forArchive: Boolean, onPaymentClicked: (Payment) -> Unit) {
    // We need to show payments for sign first
    val (paymentsToSign, otherPayments) = remember(payments) {
        payments.partition { it.userActionType == SIGN }.run {
            val paymentsToSign = first.sortedByDescending { it.date }.groupBy { it.date }
            val otherPayments = second.sortedByDescending { it.date }.groupBy { it.date }
            paymentsToSign to otherPayments
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PaymentsGroup(paymentsMap = paymentsToSign, forArchive = forArchive, onPaymentClicked = onPaymentClicked)
        PaymentsGroup(paymentsMap = otherPayments, forArchive = forArchive, onPaymentClicked = onPaymentClicked)
    }
}

@Composable
private fun PaymentsGroup(
    paymentsMap: Map<LocalDate, List<Payment>>,
    forArchive: Boolean,
    onPaymentClicked: (Payment) -> Unit,
) {
    if (paymentsMap.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        paymentsMap.keys.forEach { date ->
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = date.toDateString(),
                    modifier = Modifier.figmaPadding(8.dp, 16.dp, 0.dp, 16.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.titleSmall,
                )
                paymentsMap[date]!!.forEach { payment ->
                    PaymentCard(
                        payment = payment,
                        icon = { payment.Icon(forArchive) },
                        onClick = { onPaymentClicked(payment) })
                }
            }
        }
    }
}

@Composable
private fun PaymentCard(payment: Payment, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = payment.amount,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = payment.title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = payment.organization,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
@PreviewLightDark
private fun PaymentsScreenPreview() {
    RutokenTechTheme {
        val payment1 = Payment(
            title = "Платежное поручение №121",
            date = LocalDate.now(),
            amount = "14 500 ₽",
            organization = "ОАО Нефтегаз",
            userActionType = UserActionType.SIGN
        )
        val payment2 = Payment(
            title = "Инкассовое поручение №122",
            date = LocalDate.of(2023, 12, 10),
            amount = "4 500 ₽",
            organization = "ОАО Нефтегаз",
            userActionType = UserActionType.ENCRYPT,
            actionTime = LocalDateTime.now()
        )

        PaymentsScreen(
            payments = listOf(payment1, payment2, payment2, payment1),
            onNavigateBack = {},
            onResetPaymentsClicked = {},
            onPaymentClicked = {}
        )
    }
}