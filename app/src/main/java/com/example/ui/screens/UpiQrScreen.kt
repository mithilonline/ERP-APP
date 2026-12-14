package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.SectionLabel
import com.example.ui.components.verticalScrollbar
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BurntRust
import com.example.ui.theme.CardBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrimarySlateInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryCharcoalInk
import com.example.ui.theme.StatusCancelledBg
import com.example.ui.theme.StatusCancelledCrimson
import com.example.ui.theme.StatusConfirmedBg
import com.example.ui.theme.StatusConfirmedEmerald
import com.example.ui.theme.WarmApricotWash
import com.example.ui.viewmodel.UpiSettingsState
import com.example.util.Formatters
import com.example.util.UpiQrHelper
import java.util.Locale

/**
 * Dedicated UPI Payment QR Receiver screen accessible from the Side Menu and ERPNext tab.
 * Lets the user save/change their UPI VPA, enter any optional amount and note, display a
 * crisp scannable UPI QR code, copy the VPA, or share a branded QR payment card on WhatsApp.
 */
@Composable
fun ReceiveUpiQrScreen(
    upiSettings: UpiSettingsState,
    onSaveUpiSettings: (vpa: String, payeeName: String) -> String?,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var amountInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var isEditingVpa by remember(upiSettings.isConfigured) {
        mutableStateOf(!upiSettings.isConfigured)
    }

    val parsedAmount = amountInput.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
    val listState = rememberLazyListState()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScrollbar(listState),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = BlazeOrange,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PureWhite.copy(alpha = 0.20f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Receive UPI Payments",
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite
                            )
                            Text(
                                text = "Generate an instant UPI QR linked directly to your VPA for event counter payments.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.90f)
                            )
                        }
                    }
                }
            }

            // VPA Configuration Card
            item {
                UpiVpaSetupCard(
                    upiSettings = upiSettings,
                    expanded = isEditingVpa,
                    onToggleExpanded = { isEditingVpa = it },
                    onSaveUpiSettings = { vpa, payee ->
                        val err = onSaveUpiSettings(vpa, payee)
                        if (err == null) {
                            isEditingVpa = false
                        }
                        err
                    }
                )
            }

            // Optional Amount & Note Inputs
            if (upiSettings.isConfigured) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionLabel("Payment Details (Optional)")
                            OutlinedTextField(
                                value = amountInput,
                                onValueChange = { input ->
                                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                        amountInput = input
                                    }
                                },
                                label = { Text("Amount in INR (leave blank for open QR)") },
                                placeholder = { Text("e.g. 2500.00") },
                                prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upi_qr_amount_input")
                            )
                            OutlinedTextField(
                                value = noteInput,
                                onValueChange = { noteInput = it.take(80) },
                                label = { Text("Payment Note / Reference (optional)") },
                                placeholder = { Text("e.g. Event Stall Order or Invoice #") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upi_qr_note_input")
                            )
                        }
                    }
                }

                // Live Scannable UPI QR Code Card
                item {
                    UpiQrPaymentCard(
                        upiSettings = upiSettings,
                        amount = parsedAmount,
                        note = noteInput.trim().ifBlank { null },
                        transactionRef = null,
                        onSaveUpiSettings = onSaveUpiSettings,
                        onShareQr = {
                            val ok = UpiQrHelper.shareUpiQrCard(
                                context = context,
                                vpa = upiSettings.vpa,
                                payeeName = upiSettings.effectivePayeeName,
                                amount = parsedAmount,
                                note = noteInput.trim().ifBlank { null }
                            )
                            if (!ok) {
                                onShowMessage("Unable to open share sheet for UPI QR.")
                            }
                        },
                        onCopiedVpa = { onShowMessage("Copied UPI VPA: ${upiSettings.vpa}") }
                    )
                }
            }
        }
    }
}

/**
 * Collapsible VPA setup/edit card so the user can enter or switch their receiving UPI VPA
 * in seconds from anywhere in the app.
 */
@Composable
fun UpiVpaSetupCard(
    upiSettings: UpiSettingsState,
    expanded: Boolean,
    onToggleExpanded: (Boolean) -> Unit,
    onSaveUpiSettings: (vpa: String, payeeName: String) -> String?,
    modifier: Modifier = Modifier
) {
    var vpaInput by remember(upiSettings.vpa) { mutableStateOf(upiSettings.vpa) }
    var payeeInput by remember(upiSettings.payeeName) { mutableStateOf(upiSettings.payeeName) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(
            width = if (!upiSettings.isConfigured) 1.5.dp else 1.dp,
            color = if (!upiSettings.isConfigured) BlazeOrange else CardBorder
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WarmApricotWash,
                        border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.4f)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = null,
                                tint = BlazeOrange,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (upiSettings.isConfigured) "Receiving UPI VPA" else "Set Your UPI VPA",
                            style = MaterialTheme.typography.titleSmall,
                            color = PrimarySlateInk
                        )
                        Text(
                            text = if (upiSettings.isConfigured) {
                                "${upiSettings.vpa} · ${upiSettings.effectivePayeeName}"
                            } else {
                                "Enter your UPI ID (e.g. business@okaxis) to generate payment QRs"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = if (upiSettings.isConfigured) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily
                            ),
                            color = SecondaryCharcoalInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (upiSettings.isConfigured) {
                    TextButton(
                        onClick = {
                            errorText = null
                            onToggleExpanded(!expanded)
                        },
                        modifier = Modifier.testTag("upi_edit_vpa_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            tint = BlazeOrange,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (expanded) "Hide" else "Change", color = BlazeOrange)
                    }
                }
            }

            AnimatedVisibility(visible = expanded || !upiSettings.isConfigured) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = vpaInput,
                        onValueChange = {
                            vpaInput = it
                            errorText = null
                        },
                        label = { Text("UPI VPA (Virtual Payment Address)") },
                        placeholder = { Text("yourbusiness@okaxis / shop@ybl") },
                        singleLine = true,
                        isError = errorText != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upi_vpa_input")
                    )
                    OutlinedTextField(
                        value = payeeInput,
                        onValueChange = { payeeInput = it.take(50) },
                        label = { Text("Payee / Business Name") },
                        placeholder = { Text("Name shown to customer in UPI app") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upi_payee_name_input")
                    )
                    if (!errorText.isNullOrBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = StatusCancelledBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorText!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusCancelledCrimson,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Button(
                        onClick = {
                            errorText = onSaveUpiSettings(vpaInput, payeeInput)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BlazeOrange,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_upi_vpa_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save VPA & Generate QR", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * Reusable high-contrast scannable UPI QR Code card. Can be embedded inline during
 * Order Booking Step 4, inside the Order UPI QR bottom sheet, or on the standalone UPI screen.
 */
@Composable
fun UpiQrPaymentCard(
    upiSettings: UpiSettingsState,
    amount: Double?,
    note: String?,
    transactionRef: String?,
    onSaveUpiSettings: (vpa: String, payeeName: String) -> String?,
    onShareQr: () -> Unit,
    onCopiedVpa: () -> Unit,
    modifier: Modifier = Modifier,
    qrDisplaySize: Dp = 228.dp,
    allowInlineVpaEdit: Boolean = false
) {
    val clipboard = LocalClipboardManager.current
    var showInlineEdit by remember(upiSettings.isConfigured) {
        mutableStateOf(!upiSettings.isConfigured)
    }

    if (!upiSettings.isConfigured || (allowInlineVpaEdit && showInlineEdit)) {
        UpiVpaSetupCard(
            upiSettings = upiSettings,
            expanded = true,
            onToggleExpanded = { showInlineEdit = it },
            onSaveUpiSettings = { vpa, payee ->
                val err = onSaveUpiSettings(vpa, payee)
                if (err == null) showInlineEdit = false
                err
            },
            modifier = modifier
        )
        return
    }

    val upiUri = remember(upiSettings.vpa, upiSettings.effectivePayeeName, amount, note, transactionRef) {
        UpiQrHelper.buildUpiPaymentUri(
            vpa = upiSettings.vpa,
            payeeName = upiSettings.effectivePayeeName,
            amount = amount,
            note = note,
            transactionRef = transactionRef
        )
    }
    val qrBitmap = remember(upiUri) {
        runCatching { UpiQrHelper.generateQrBitmap(upiUri, sizePx = 680) }.getOrNull()
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.5.dp, BlazeOrange.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("upi_qr_payment_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = WarmApricotWash,
                    border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = BlazeOrange,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "UPI PAYMENT QR",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = BurntRust
                        )
                    }
                }
                if (allowInlineVpaEdit) {
                    TextButton(
                        onClick = { showInlineEdit = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            tint = BlazeOrange,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit VPA", color = BlazeOrange, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Payee & Amount
            Text(
                text = upiSettings.effectivePayeeName,
                style = MaterialTheme.typography.titleMedium,
                color = PrimarySlateInk,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (amount != null && amount > 0.0) {
                    Formatters.formatCurrency(amount, "INR")
                } else {
                    "Open Amount · Customer Enters ₹"
                },
                style = if (amount != null && amount > 0.0) {
                    MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    MaterialTheme.typography.titleSmall
                },
                color = if (amount != null && amount > 0.0) BlazeOrange else SecondaryCharcoalInk,
                textAlign = TextAlign.Center
            )

            // High-Contrast QR Bitmap Container
            if (qrBitmap != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = PureWhite,
                    border = BorderStroke(1.dp, CardBorder),
                    shadowElevation = 1.dp
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_upi_qr),
                        modifier = Modifier
                            .padding(10.dp)
                            .size(qrDisplaySize)
                            .clip(RoundedCornerShape(8.dp))
                            .background(PureWhite)
                            .testTag("upi_qr_bitmap_image")
                    )
                }
            }

            // Tap-to-copy VPA pill
            Surface(
                shape = RoundedCornerShape(50),
                color = WarmApricotWash,
                border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = upiSettings.vpa,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = BurntRust,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(upiSettings.vpa))
                            onCopiedVpa()
                        },
                        modifier = Modifier.testTag("copy_upi_vpa_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_vpa),
                            tint = BlazeOrange,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (!note.isNullOrBlank()) {
                Text(
                    text = "Ref: $note",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = SecondaryCharcoalInk,
                    textAlign = TextAlign.Center
                )
            }

            Text(
                text = "Scan with GPay · PhonePe · Paytm · BHIM · Any UPI App",
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryCharcoalInk,
                textAlign = TextAlign.Center
            )

            FilledTonalButton(
                onClick = onShareQr,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = StatusConfirmedBg,
                    contentColor = StatusConfirmedEmerald
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_upi_qr_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = stringResource(R.string.cd_share_upi_qr),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share UPI QR on WhatsApp", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * Full-height bottom sheet launched from Sales Order Detail to show a dynamic UPI QR code
 * for the order's remaining balance (or custom part payment) and record the payment once received.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderUpiQrBottomSheet(
    orderCode: String,
    customerName: String,
    customerPhone: String,
    pendingBalance: Double,
    currency: String,
    upiSettings: UpiSettingsState,
    onSaveUpiSettings: (vpa: String, payeeName: String) -> String?,
    onRecordUpiPayment: (amount: Double, utrRef: String) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember(pendingBalance) {
        mutableStateOf(String.format(Locale.US, "%.2f", Formatters.roundMoney(pendingBalance)))
    }
    var utrRefText by remember { mutableStateOf("") }
    val parsedAmount = amountText.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
    val paymentNote = "$orderCode - $customerName"

    LaunchedEffect(pendingBalance) {
        if (amountText.isBlank() && pendingBalance > 0.0) {
            amountText = String.format(Locale.US, "%.2f", Formatters.roundMoney(pendingBalance))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScrollbar(scrollState)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = "Receive Payment via UPI QR",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PrimarySlateInk
                )
                Text(
                    text = "$orderCode · Balance: ${Formatters.formatCurrency(pendingBalance, currency)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = SecondaryCharcoalInk
                )
            }

            // Quick amount selector + custom amount field
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0.5 to "50% Bal", 1.0 to "Full Balance").forEach { (factor, label) ->
                    OutlinedButton(
                        onClick = {
                            amountText = String.format(
                                Locale.US,
                                "%.2f",
                                Formatters.roundMoney(pendingBalance * factor)
                            )
                        },
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label, color = PrimarySlateInk)
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        amountText = input
                    }
                },
                label = { Text("Amount to Receive ($currency)") },
                prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_upi_qr_amount_input")
            )

            // Live Scannable QR Card (or inline VPA setup if not yet configured)
            UpiQrPaymentCard(
                upiSettings = upiSettings,
                amount = parsedAmount,
                note = paymentNote,
                transactionRef = orderCode,
                onSaveUpiSettings = onSaveUpiSettings,
                onShareQr = {
                    val ok = UpiQrHelper.shareUpiQrCard(
                        context = context,
                        vpa = upiSettings.vpa,
                        payeeName = upiSettings.effectivePayeeName,
                        amount = parsedAmount,
                        note = paymentNote,
                        transactionRef = orderCode,
                        customerPhone = customerPhone
                    )
                    if (!ok) {
                        onShowMessage("Unable to open share sheet for UPI QR.")
                    }
                },
                onCopiedVpa = { onShowMessage("Copied UPI VPA: ${upiSettings.vpa}") },
                qrDisplaySize = 212.dp,
                allowInlineVpaEdit = true
            )

            if (upiSettings.isConfigured) {
                HorizontalDivider(color = CardBorder)

                OutlinedTextField(
                    value = utrRefText,
                    onValueChange = { utrRefText = it },
                    label = { Text("UPI UTR / Reference ID (optional)") },
                    placeholder = { Text("e.g. 423189045612") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_upi_qr_utr_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .weight(0.8f)
                            .height(50.dp)
                    ) {
                        Text("Close", color = PrimarySlateInk)
                    }
                    Button(
                        onClick = {
                            val amt = parsedAmount ?: return@Button
                            onRecordUpiPayment(amt, utrRefText.trim())
                        },
                        enabled = parsedAmount != null && parsedAmount > 0.0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BlazeOrange,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .weight(1.7f)
                            .height(50.dp)
                            .testTag("order_upi_qr_confirm_paid_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Payment Received", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
