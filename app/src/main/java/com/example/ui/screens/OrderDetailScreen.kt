package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DeliveryNoteEntity
import com.example.data.local.DeliveryOption
import com.example.data.local.OrderStatus
import com.example.data.local.OrderWithDetails
import com.example.data.local.PaymentGateway
import com.example.data.local.PaymentStatus
import com.example.data.local.PaymentTransactionEntity
import com.example.data.local.PaymentTxStatus
import com.example.data.local.ProjectEntity
import com.example.data.local.SalesInvoiceEntity
import com.example.data.local.SyncStatus
import com.example.data.remote.ErpNextConfig
import com.example.ui.components.LivePulseDot
import com.example.ui.components.PartPaymentProgressBar
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.SectionLabel
import com.example.ui.components.SyncStatusChip
import com.example.ui.components.resolveProjectDisplayName
import com.example.ui.components.verticalScrollbar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberOchre
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BurntRust
import com.example.ui.theme.CardBorder
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ForestInk
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrimarySlateInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryCharcoalInk
import com.example.ui.theme.StatusConfirmedBg
import com.example.ui.theme.StatusConfirmedEmerald
import com.example.ui.theme.WarmApricotWash
import com.example.ui.viewmodel.UpiSettingsState
import com.example.ui.viewmodel.WarehouseSelectionState
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    orderLocalId: Long,
    details: OrderWithDetails?,
    projects: List<ProjectEntity>,
    isRefreshing: Boolean,
    warehouseState: WarehouseSelectionState,
    upiSettings: UpiSettingsState,
    isPreparingSharePdf: Boolean,
    onSaveUpiSettings: (String, String) -> String?,
    onShowMessage: (String) -> Unit,
    onStartRealTimeTracking: (Long) -> Unit,
    onStopRealTimeTracking: () -> Unit,
    onBack: () -> Unit,
    onRefreshStatus: () -> Unit,
    onSyncOrder: () -> Unit,
    onLoadEnabledWarehouses: () -> Unit,
    onDeliverOrder: (sourceWarehouse: String, transporter: String, lrNo: String, onDelivered: () -> Unit) -> Unit,
    onShareSalesOrderPdf: () -> Unit,
    onShareDeliveryNotePdf: (DeliveryNoteEntity) -> Unit,
    onCollectInstallment: (amount: Double, gateway: PaymentGateway, ref: String, settledNow: Boolean) -> Unit,
    onConfirmAwaitingTx: (txId: Long, ref: String) -> Unit,
    onOpenCheckoutUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    DisposableEffect(orderLocalId) {
        onStartRealTimeTracking(orderLocalId)
        onDispose { onStopRealTimeTracking() }
    }

    var showPaymentSheet by remember { mutableStateOf(false) }
    var showUpiQrSheet by remember { mutableStateOf(false) }
    var showDeliverSheet by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var txToConfirm by remember { mutableStateOf<PaymentTransactionEntity?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = details?.order?.displayOrderCode ?: "Order Details",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                    if (details != null) {
                        Text(
                            text = details.order.customerName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("order_detail_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = onRefreshStatus,
                    enabled = !isRefreshing,
                    modifier = Modifier.testTag("order_detail_refresh")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_status)
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        if (details == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return
        }

        val order = details.order
        val isPaid = order.paymentStatus == PaymentStatus.PAID.name

        val detailListState = rememberLazyListState()

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = detailListState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScrollbar(detailListState),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Real-Time Payment Tracking Hero Card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = ForestInk,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LivePulseDot(
                                        color = if (isPaid) EmeraldBright else AmberGold
                                    )
                                    Text(
                                        text = when {
                                            isPaid -> "PAYMENT SETTLED"
                                            ErpNextConfig.isConfigured && order.erpOrderName != null ->
                                                "LIVE ERPNEXT TRACKING (12s)"
                                            else -> "TRACKING READY · SYNC PENDING"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isPaid) EmeraldBright else AmberGold
                                    )
                                }
                                PaymentStatusPill(statusName = order.paymentStatus)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = "Order Total",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PureWhite.copy(alpha = 0.72f)
                                    )
                                    Text(
                                        text = Formatters.formatCurrency(order.grandTotal, order.currency),
                                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = PureWhite
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Balance Due",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PureWhite.copy(alpha = 0.72f)
                                    )
                                    Text(
                                        text = Formatters.formatCurrency(order.pendingAmount, order.currency),
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (isPaid) EmeraldBright else AmberGold
                                    )
                                }
                            }

                            PartPaymentProgressBar(
                                paidAmount = order.paidAmount,
                                grandTotal = order.grandTotal,
                                currency = order.currency
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SyncStatusChip(syncStatusName = order.syncStatus)
                                Text(
                                    text = "Checked: ${Formatters.formatDateTime(order.lastPaymentCheckedAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite.copy(alpha = 0.7f)
                                )
                            }

                            if (!order.syncError.isNullOrBlank()) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = order.syncError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Primary Actions (Pay, Deliver, Share on WhatsApp, Sync)
                item {
                    val isCancelled = order.orderStatus == OrderStatus.CANCELLED.name
                    val isFullyDelivered = order.perDelivered >= 99.9
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!isPaid && order.pendingAmount > 0.0) {
                                Button(
                                    onClick = { showPaymentSheet = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("collect_balance_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Payments,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pay Balance", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (!isCancelled) {
                                Button(
                                    onClick = {
                                        onLoadEnabledWarehouses()
                                        showDeliverSheet = true
                                    },
                                    enabled = !isFullyDelivered && !warehouseState.isSubmitting,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isFullyDelivered) {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.secondary
                                        },
                                        contentColor = if (isFullyDelivered) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSecondary
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("deliver_order_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalShipping,
                                        contentDescription = stringResource(R.string.cd_deliver_order),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isFullyDelivered) "Delivered" else "Deliver",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (!isPaid && order.pendingAmount > 0.0) {
                            OutlinedButton(
                                onClick = { showUpiQrSheet = true },
                                border = BorderStroke(1.5.dp, BlazeOrange),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = WarmApricotWash,
                                    contentColor = BurntRust
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("order_upi_qr_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = stringResource(R.string.cd_upi_qr),
                                    tint = BlazeOrange,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Receive via UPI QR (${Formatters.formatCurrency(order.pendingAmount, order.currency)})",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showShareSheet = true },
                                enabled = !isPreparingSharePdf,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = StatusConfirmedBg,
                                    contentColor = StatusConfirmedEmerald
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("share_whatsapp_button")
                            ) {
                                if (isPreparingSharePdf) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Preparing PDF…")
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = stringResource(R.string.cd_share_whatsapp),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share on WhatsApp", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (order.syncStatus != SyncStatus.SYNCED.name) {
                                OutlinedButton(
                                    onClick = onSyncOrder,
                                    enabled = !isRefreshing,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("sync_order_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudSync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sync ERPNext", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                // Payment Timeline
                item {
                    SectionLabel("Payment History (${details.payments.size})")
                }

                if (details.payments.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = "No payments recorded yet. Tap 'Pay Balance / Part' above to initiate a full or partial payment through an integrated gateway.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(details.payments, key = { "payment_${it.id}" }) { tx ->
                        PaymentTimelineCard(
                            tx = tx,
                            currency = order.currency,
                            onOpenCheckout = onOpenCheckoutUrl,
                            onMarkCaptured = { txToConfirm = tx }
                        )
                    }
                }

                // Customer & Delivery Details
                item {
                    val deliveryOpt = runCatching { DeliveryOption.valueOf(order.deliveryOption) }
                        .getOrDefault(DeliveryOption.STANDARD_COURIER)
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionLabel("Customer & Delivery")
                            Text(
                                text = order.customerName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (order.customerPhone.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Phone,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = order.customerPhone,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                    )
                                }
                            }
                            if (order.formattedAddress.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = order.formattedAddress,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (!order.project.isNullOrBlank()) {
                                val projectDisplay = resolveProjectDisplayName(order.project, projects)
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = WarmApricotWash,
                                    border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("order_detail_project_card")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Event,
                                            contentDescription = null,
                                            tint = BlazeOrange,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Event / Project: $projectDisplay",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = BurntRust
                                            )
                                            if (!projectDisplay.equals(order.project, ignoreCase = true)) {
                                                Text(
                                                    text = "ERPNext Project ID: ${order.project}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("order_delivery_option_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalShipping,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Delivery Option: ${deliveryOpt.displayName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "${deliveryOpt.subtitle} · Target: ${order.deliveryDate}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FulfillmentMetricChip(
                                    label = "Delivered",
                                    percent = order.perDelivered,
                                    modifier = Modifier.weight(1f)
                                )
                                FulfillmentMetricChip(
                                    label = "Billed",
                                    percent = order.perBilled,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Associated Delivery Notes Section
                item {
                    SectionLabel("Delivery Notes (${details.deliveryNotes.size})")
                }

                if (details.deliveryNotes.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.testTag("empty_delivery_notes_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalShipping,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "No Delivery Notes linked to this Sales Order in ERPNext yet. Refresh once stock is dispatched.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(details.deliveryNotes, key = { "dn_${it.id}_${it.erpDeliveryNoteName}" }) { note ->
                        DeliveryNoteCard(
                            note = note,
                            isPreparingPdf = isPreparingSharePdf,
                            onShareWhatsApp = { onShareDeliveryNotePdf(note) }
                        )
                    }
                }

                // Associated Sales Invoices Section
                item {
                    SectionLabel("Sales Invoices (${details.invoices.size})")
                }

                if (details.invoices.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.testTag("empty_sales_invoices_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "No Sales Invoices linked to this Sales Order in ERPNext yet. Refresh once billing is generated.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(details.invoices, key = { "inv_${it.id}_${it.erpInvoiceName}" }) { invoice ->
                        SalesInvoiceCard(invoice = invoice)
                    }
                }

                // Items Breakdown
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionLabel("Ordered Items (${details.items.size})")
                            if (details.items.isEmpty()) {
                                Text(
                                    text = if (isRefreshing) {
                                        "Loading line items from Frappe ERPNext…"
                                    } else {
                                        "Tap the refresh icon above to fetch line items for this ERPNext Sales Order."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                details.items.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.itemName,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "${item.itemCode} · ${item.quantity} ${item.uom} × ${Formatters.formatCurrency(item.rate, order.currency)}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = Formatters.formatCurrency(item.amount, order.currency),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Subtotal", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    Formatters.formatCurrency(order.subtotal, order.currency),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                )
                            }
                            if (order.discountAmount > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val discLabel = if (order.discountPercent > 0.0) {
                                        val pctText = if (order.discountPercent % 1.0 == 0.0) {
                                            "${order.discountPercent.toInt()}%"
                                        } else {
                                            String.format(java.util.Locale.US, "%.1f%%", order.discountPercent)
                                        }
                                        "Discount ($pctText)"
                                    } else {
                                        "Discount"
                                    }
                                    Text(
                                        text = discLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = EmeraldPrimary
                                    )
                                    Text(
                                        text = "-${Formatters.formatCurrency(order.discountAmount, order.currency)}",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                            if (order.taxAmount > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Tax (${order.taxRatePercent.toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        Formatters.formatCurrency(order.taxAmount, order.currency),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Grand Total", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    Formatters.formatCurrency(order.grandTotal, order.currency),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showPaymentSheet) {
            CollectInstallmentBottomSheet(
                pendingBalance = order.pendingAmount,
                currency = order.currency,
                onDismiss = { showPaymentSheet = false },
                onSubmit = { amount, gateway, ref, settled ->
                    showPaymentSheet = false
                    onCollectInstallment(amount, gateway, ref, settled)
                }
            )
        }

        if (showUpiQrSheet) {
            OrderUpiQrBottomSheet(
                orderCode = order.displayOrderCode,
                customerName = order.customerName,
                customerPhone = order.customerPhone,
                pendingBalance = order.pendingAmount,
                currency = order.currency,
                upiSettings = upiSettings,
                onSaveUpiSettings = onSaveUpiSettings,
                onRecordUpiPayment = { amount, utrRef ->
                    showUpiQrSheet = false
                    onCollectInstallment(amount, PaymentGateway.UPI_INSTANT, utrRef, true)
                },
                onShowMessage = onShowMessage,
                onDismiss = { showUpiQrSheet = false }
            )
        }

        if (showDeliverSheet) {
            DeliverOrderBottomSheet(
                orderCode = order.displayOrderCode,
                warehouseState = warehouseState,
                onRefreshWarehouses = onLoadEnabledWarehouses,
                onDismiss = { if (!warehouseState.isSubmitting) showDeliverSheet = false },
                onConfirmDeliver = { warehouse, transporter, lrNo ->
                    onDeliverOrder(warehouse, transporter, lrNo) {
                        showDeliverSheet = false
                    }
                }
            )
        }

        if (showShareSheet) {
            ShareWhatsAppPdfBottomSheet(
                details = details,
                isPreparingPdf = isPreparingSharePdf,
                onDismiss = { showShareSheet = false },
                onShareSalesOrder = {
                    showShareSheet = false
                    onShareSalesOrderPdf()
                },
                onShareDeliveryNote = { dn ->
                    showShareSheet = false
                    onShareDeliveryNotePdf(dn)
                }
            )
        }

        txToConfirm?.let { tx ->
            var refInput by remember(tx.id) { mutableStateOf(tx.gatewayReference) }
            AlertDialog(
                onDismissRequest = { txToConfirm = null },
                title = { Text("Confirm Payment Receipt") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Confirm ${Formatters.formatCurrency(tx.amount, order.currency)} via ${tx.gatewayName} and sync the Payment Entry to Frappe ERPNext.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedTextField(
                            value = refInput,
                            onValueChange = { refInput = it },
                            label = { Text("Gateway Transaction Reference") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val id = tx.id
                            txToConfirm = null
                            onConfirmAwaitingTx(id, refInput)
                        }
                    ) {
                        Text("Confirm & Sync")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { txToConfirm = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeliverOrderBottomSheet(
    orderCode: String,
    warehouseState: WarehouseSelectionState,
    onRefreshWarehouses: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmDeliver: (sourceWarehouse: String, transporter: String, lrNo: String) -> Unit
) {
    var selectedWarehouse by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var transporterInput by remember { mutableStateOf("") }
    var lrNoInput by remember { mutableStateOf("") }

    LaunchedEffect(warehouseState.warehouses) {
        if (selectedWarehouse.isBlank() && warehouseState.warehouses.isNotEmpty()) {
            selectedWarehouse = warehouseState.warehouses.first().name
        }
    }

    val filteredWarehouses = remember(warehouseState.warehouses, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) warehouseState.warehouses else warehouseState.warehouses.filter { wh ->
            wh.name.lowercase().contains(q) ||
                (wh.warehouseName?.lowercase()?.contains(q) == true) ||
                (wh.company?.lowercase()?.contains(q) == true)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val orderedWarehouses = remember(filteredWarehouses, selectedWarehouse) {
        if (selectedWarehouse.isBlank()) {
            filteredWarehouses
        } else {
            val (selected, others) = filteredWarehouses.partition { it.name == selectedWarehouse }
            selected + others
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Deliver Sales Order",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PrimarySlateInk
                    )
                    Text(
                        text = "Pick an enabled warehouse and tap Select & Deliver for $orderCode",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryCharcoalInk
                    )
                }
                TextButton(
                    onClick = onRefreshWarehouses,
                    enabled = !warehouseState.isLoading && !warehouseState.isSubmitting
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = BlazeOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reload", color = BlazeOrange)
                }
            }

            val warehouseHeader = if (!warehouseState.isLoading && warehouseState.warehouses.isNotEmpty()) {
                "Select Source Warehouse (${warehouseState.warehouses.size} Enabled)"
            } else {
                "Select Source Warehouse (Enabled)"
            }
            SectionLabel(warehouseHeader)

            if (warehouseState.warehouses.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search ${warehouseState.warehouses.size} enabled warehouses") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (warehouseState.isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = BlazeOrange
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Loading all enabled warehouses from ERPNext…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryCharcoalInk
                    )
                }
            } else if (!warehouseState.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = warehouseState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else if (orderedWarehouses.isEmpty()) {
                Text(
                    text = if (warehouseState.warehouses.isEmpty()) {
                        "No enabled warehouses loaded. Tap Reload above."
                    } else {
                        "No warehouses match \"$searchQuery\"."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryCharcoalInk,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                val warehouseListState = rememberLazyListState()
                LazyColumn(
                    state = warehouseListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 260.dp)
                        .verticalScrollbar(warehouseListState),
                    contentPadding = PaddingValues(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(orderedWarehouses, key = { it.name }) { wh ->
                        val isSelected = selectedWarehouse == wh.name
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedWarehouse = wh.name }
                                .testTag("warehouse_option_${wh.name}"),
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSelected) WarmApricotWash else PureWhite,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) BlazeOrange else CardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedWarehouse = wh.name }
                                )
                                Icon(
                                    imageVector = Icons.Filled.Warehouse,
                                    contentDescription = null,
                                    tint = if (isSelected) BlazeOrange else SecondaryCharcoalInk,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = wh.warehouseName?.takeIf { it.isNotBlank() } ?: wh.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PrimarySlateInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            wh.name,
                                            wh.warehouseType?.takeIf { it.isNotBlank() }
                                        ).distinct().joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = SecondaryCharcoalInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = transporterInput,
                    onValueChange = { transporterInput = it },
                    label = { Text("Transporter (opt)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lrNoInput,
                    onValueChange = { lrNoInput = it },
                    label = { Text("LR / Track (opt)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = CardBorder)

            // Pinned action bar — always visible to confirm warehouse selection and create Delivery Note
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !warehouseState.isSubmitting,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier
                        .weight(0.85f)
                        .height(50.dp)
                        .testTag("cancel_deliver_button")
                ) {
                    Text("Cancel", color = PrimarySlateInk)
                }
                Button(
                    onClick = { onConfirmDeliver(selectedWarehouse, transporterInput, lrNoInput) },
                    enabled = selectedWarehouse.isNotBlank() && !warehouseState.isSubmitting && !warehouseState.isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BlazeOrange,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier
                        .weight(1.65f)
                        .height(50.dp)
                        .testTag("confirm_deliver_button")
                ) {
                    if (warehouseState.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = PureWhite
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delivering…", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Select & Deliver", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareWhatsAppPdfBottomSheet(
    details: OrderWithDetails,
    isPreparingPdf: Boolean,
    onDismiss: () -> Unit,
    onShareSalesOrder: () -> Unit,
    onShareDeliveryNote: (DeliveryNoteEntity) -> Unit
) {
    val order = details.order
    ModalBottomSheet(onDismissRequest = onDismiss) {
        val shareSheetScrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScrollbar(shareSheetScrollState)
                .verticalScroll(shareSheetScrollState)
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Share PDF on WhatsApp",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Select a Sales Order or Delivery Note PDF to export and share via WhatsApp.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Sales Order PDF option
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !isPreparingPdf, onClick = onShareSalesOrder)
                    .testTag("share_so_pdf_option"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sales Order PDF",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${order.displayOrderCode} · ${Formatters.formatCurrency(order.grandTotal, order.currency)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = stringResource(R.string.cd_share_whatsapp),
                        tint = EmeraldPrimary
                    )
                }
            }

            SectionLabel("Delivery Note PDFs (${details.deliveryNotes.size})")

            if (details.deliveryNotes.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No Delivery Notes linked yet. Tap Deliver on this Sales Order to create a Delivery Note and share its PDF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                details.deliveryNotes.forEach { note ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isPreparingPdf) { onShareDeliveryNote(note) }
                            .testTag("share_dn_pdf_option_${note.erpDeliveryNoteName}"),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Delivery Note PDF",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${note.erpDeliveryNoteName} · ${note.status}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = stringResource(R.string.cd_share_whatsapp),
                                tint = EmeraldPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentTimelineCard(
    tx: PaymentTransactionEntity,
    currency: String,
    onOpenCheckout: (String) -> Unit,
    onMarkCaptured: () -> Unit
) {
    val txStatus = runCatching { PaymentTxStatus.valueOf(tx.status) }.getOrDefault(PaymentTxStatus.INITIATED)
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = Formatters.formatCurrency(tx.amount, currency),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (txStatus == PaymentTxStatus.CAPTURED) EmeraldPrimary else AmberOchre
                    )
                    Text(
                        text = "${tx.gatewayName} · ${if (tx.isPartPayment) "Part Payment" else "Settlement"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (txStatus == PaymentTxStatus.CAPTURED) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    }
                ) {
                    Text(
                        text = txStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (txStatus == PaymentTxStatus.CAPTURED) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Ref: ${tx.gatewayReference}" +
                    (tx.erpPaymentEntryName?.let { " · ERPNext: $it" } ?: "") +
                    (tx.erpPaymentRequestName?.let { " · Req: $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SyncStatusChip(syncStatusName = tx.syncStatus)
                Text(
                    text = Formatters.formatDateTime(tx.updatedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (txStatus == PaymentTxStatus.INITIATED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!tx.gatewayCheckoutUrl.isNullOrBlank()) {
                        Button(
                            onClick = { onOpenCheckout(tx.gatewayCheckoutUrl) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = stringResource(R.string.cd_open_gateway),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Checkout")
                        }
                    }
                    OutlinedButton(
                        onClick = onMarkCaptured,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Confirm Paid")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollectInstallmentBottomSheet(
    pendingBalance: Double,
    currency: String,
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, gateway: PaymentGateway, ref: String, settledNow: Boolean) -> Unit
) {
    var amountText by remember {
        mutableStateOf(String.format(java.util.Locale.US, "%.2f", pendingBalance))
    }
    var selectedGateway by remember { mutableStateOf(PaymentGateway.RAZORPAY) }
    var refText by remember { mutableStateOf("") }
    var markSettled by remember { mutableStateOf(true) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        val paymentSheetScrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScrollbar(paymentSheetScrollState)
                .verticalScroll(paymentSheetScrollState)
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Collect Balance or Part Payment",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Remaining balance: ${Formatters.formatCurrency(pendingBalance, currency)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0.5 to "50% Bal", 1.0 to "Full Bal").forEach { (factor, label) ->
                    OutlinedButton(
                        onClick = {
                            amountText = String.format(
                                java.util.Locale.US,
                                "%.2f",
                                Formatters.roundMoney(pendingBalance * factor)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label)
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Payment Amount ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_payment_amount")
            )

            PaymentGateway.entries.forEach { gateway ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedGateway = gateway }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedGateway == gateway,
                        onClick = { selectedGateway = gateway }
                    )
                    Text(text = gateway.displayName, style = MaterialTheme.typography.bodyLarge)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Record as settled now", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = markSettled, onCheckedChange = { markSettled = it })
            }

            if (markSettled) {
                OutlinedTextField(
                    value = refText,
                    onValueChange = { refText = it },
                    label = { Text("Gateway Reference ID (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    onSubmit(amt, selectedGateway, refText, markSettled)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sheet_submit_payment")
            ) {
                Text("Process Payment")
            }
        }
    }
}

@Composable
private fun FulfillmentMetricChip(
    label: String,
    percent: Double,
    modifier: Modifier = Modifier
) {
    val pctInt = percent.toInt().coerceIn(0, 100)
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$pctInt%",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (pctInt >= 100) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DeliveryNoteCard(
    note: DeliveryNoteEntity,
    isPreparingPdf: Boolean,
    onShareWhatsApp: () -> Unit
) {
    val isComplete = note.status.equals("Completed", ignoreCase = true)
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("delivery_note_card_${note.erpDeliveryNoteName}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = note.erpDeliveryNoteName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isComplete) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = note.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isComplete) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = buildString {
                        if (note.postingDate.isNotBlank()) append("Posted: ${note.postingDate}")
                        if (note.totalQty > 0.0) {
                            if (isNotEmpty()) append(" · ")
                            val qtyStr = if (note.totalQty % 1.0 == 0.0) {
                                note.totalQty.toInt().toString()
                            } else {
                                note.totalQty.toString()
                            }
                            append("Qty: $qtyStr")
                        }
                    }.ifBlank { "Delivery Note" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = Formatters.formatCurrency(note.grandTotal, note.currency),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (note.transporterName.isNotBlank() || note.trackingNumber.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = listOfNotNull(
                            note.transporterName.takeIf { it.isNotBlank() }?.let { "Carrier: $it" },
                            note.trackingNumber.takeIf { it.isNotBlank() }?.let { "LR/Track: $it" },
                            note.dispatchDate.takeIf { it.isNotBlank() }?.let { "Dispatched: $it" }
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = onShareWhatsApp,
                enabled = !isPreparingPdf,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("share_dn_whatsapp_${note.erpDeliveryNoteName}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = stringResource(R.string.cd_share_whatsapp),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share Delivery Note PDF on WhatsApp")
            }
        }
    }
}

@Composable
private fun SalesInvoiceCard(invoice: SalesInvoiceEntity) {
    val isPaid = invoice.status.equals("Paid", ignoreCase = true) ||
        Formatters.isNearlyZero(invoice.outstandingAmount)
    val isOverdue = invoice.status.equals("Overdue", ignoreCase = true)

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sales_invoice_card_${invoice.erpInvoiceName}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = invoice.erpInvoiceName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        isPaid -> MaterialTheme.colorScheme.primaryContainer
                        isOverdue -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.tertiaryContainer
                    }
                ) {
                    Text(
                        text = invoice.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isPaid -> MaterialTheme.colorScheme.onPrimaryContainer
                            isOverdue -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onTertiaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = listOfNotNull(
                        invoice.postingDate.takeIf { it.isNotBlank() }?.let { "Date: $it" },
                        invoice.dueDate.takeIf { it.isNotBlank() }?.let { "Due: $it" }
                    ).joinToString(" · ").ifBlank { "Sales Invoice" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatCurrency(invoice.grandTotal, invoice.currency),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (invoice.outstandingAmount > 0.01) {
                        Text(
                            text = "Due: ${Formatters.formatCurrency(invoice.outstandingAmount, invoice.currency)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = AmberOchre
                        )
                    }
                }
            }
        }
    }
}
