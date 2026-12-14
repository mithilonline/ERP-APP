package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CatalogItemEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.DeliveryOption
import com.example.data.local.DiscountType
import com.example.data.local.PaymentGateway
import com.example.data.local.ProjectEntity
import com.example.data.remote.ErpAddressDto
import com.example.data.repository.CustomerSearchCandidate
import com.example.data.repository.DraftLineItem
import com.example.data.repository.PaymentPlanType
import com.example.ui.components.BookingStepHeader
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.ProjectDropdownField
import com.example.ui.components.SectionLabel
import com.example.ui.components.verticalScrollbar
import com.example.ui.theme.AmberOchre
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.BookingWizardState
import com.example.ui.viewmodel.UpiSettingsState
import com.example.util.Formatters
import com.example.util.UpiQrHelper

@Composable
fun BookOrderScreen(
    wizard: BookingWizardState,
    projects: List<ProjectEntity>,
    activeEventProject: String?,
    isLoadingProjects: Boolean,
    catalogItems: List<CatalogItemEntity>,
    recentCustomers: List<CustomerEntity>,
    isSyncingCatalog: Boolean,
    upiSettings: UpiSettingsState,
    onSaveUpiSettings: (String, String) -> String?,
    onShowMessage: (String) -> Unit,
    onSelectBookingProject: (String?) -> Unit,
    onRefreshProjects: () -> Unit,
    onCountryCodeChange: (String) -> Unit,
    onLookupQueryChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onSelectRecentCustomer: (CustomerEntity) -> Unit,
    onSelectSearchCandidate: (CustomerSearchCandidate) -> Unit,
    onLookupPhone: () -> Unit,
    onApplySavedAddress: (ErpAddressDto) -> Unit,
    onAddressFieldChange: (
        customerName: String?,
        customerEmail: String?,
        line1: String?,
        line2: String?,
        city: String?,
        state: String?,
        postalCode: String?,
        country: String?,
        deliveryDate: String?,
        notes: String?
    ) -> Unit,
    onSelectDeliveryOption: (DeliveryOption) -> Unit,
    onGoToStep: (Int) -> Unit,
    onCatalogSearchChange: (String) -> Unit,
    onSyncCatalog: () -> Unit,
    onIncrementCatalogItem: (CatalogItemEntity) -> Unit,
    onAdjustItemQuantity: (String, Int) -> Unit,
    onUpdateItemRate: (itemCode: String, rawRate: String) -> Unit,
    onDiscountTypeChange: (DiscountType) -> Unit,
    onSelectDiscountPercent: (Double) -> Unit,
    onDiscountInputChange: (String) -> Unit,
    onTaxRateChange: (Double) -> Unit,
    onPaymentPlanChange: (PaymentPlanType) -> Unit,
    onApplyPartPercent: (Double) -> Unit,
    onPartPaymentInputChange: (String) -> Unit,
    onSelectGateway: (PaymentGateway) -> Unit,
    onGatewayRefChange: (String) -> Unit,
    onMarkSettledChange: (Boolean) -> Unit,
    onConfirmAndPay: () -> Unit,
    onOpenPastOrder: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = wizard.step > 0) {
        onGoToStep(wizard.step - 1)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Book Sales Order",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (wizard.step > 0) {
                            TextButton(
                                onClick = { onGoToStep(wizard.step - 1) },
                                modifier = Modifier.testTag("wizard_back_step")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Back")
                            }
                        }
                    }
                    BookingStepHeader(
                        currentStep = wizard.step,
                        onStepClick = onGoToStep
                    )
                }
            }

            if (wizard.validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = wizard.validationError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            AnimatedContent(
                targetState = wizard.step,
                modifier = Modifier.weight(1f),
                label = "booking_wizard_step"
            ) { step ->
                when (step) {
                    0 -> PhoneLookupStep(
                        wizard = wizard,
                        recentCustomers = recentCustomers,
                        onCountryCodeChange = onCountryCodeChange,
                        onLookupQueryChange = onLookupQueryChange,
                        onSelectRecentCustomer = onSelectRecentCustomer,
                        onSelectSearchCandidate = onSelectSearchCandidate,
                        onLookupPhone = onLookupPhone
                    )
                    1 -> AddressDetailsStep(
                        wizard = wizard,
                        projects = projects,
                        activeEventProject = activeEventProject,
                        isLoadingProjects = isLoadingProjects,
                        onSelectBookingProject = onSelectBookingProject,
                        onRefreshProjects = onRefreshProjects,
                        onPhoneChange = onPhoneChange,
                        onApplySavedAddress = onApplySavedAddress,
                        onAddressFieldChange = onAddressFieldChange,
                        onSelectDeliveryOption = onSelectDeliveryOption,
                        onOpenPastOrder = onOpenPastOrder,
                        onContinue = { onGoToStep(2) }
                    )
                    2 -> ItemsSelectionStep(
                        wizard = wizard,
                        catalogItems = catalogItems,
                        isSyncingCatalog = isSyncingCatalog,
                        onCatalogSearchChange = onCatalogSearchChange,
                        onSyncCatalog = onSyncCatalog,
                        onIncrementCatalogItem = onIncrementCatalogItem,
                        onAdjustItemQuantity = onAdjustItemQuantity,
                        onUpdateItemRate = onUpdateItemRate,
                        onDiscountTypeChange = onDiscountTypeChange,
                        onSelectDiscountPercent = onSelectDiscountPercent,
                        onDiscountInputChange = onDiscountInputChange,
                        onContinue = { onGoToStep(3) }
                    )
                    else -> ConfirmAndPaymentStep(
                        wizard = wizard,
                        projects = projects,
                        activeEventProject = activeEventProject,
                        isLoadingProjects = isLoadingProjects,
                        upiSettings = upiSettings,
                        onSaveUpiSettings = onSaveUpiSettings,
                        onShowMessage = onShowMessage,
                        onSelectBookingProject = onSelectBookingProject,
                        onRefreshProjects = onRefreshProjects,
                        onDiscountTypeChange = onDiscountTypeChange,
                        onSelectDiscountPercent = onSelectDiscountPercent,
                        onDiscountInputChange = onDiscountInputChange,
                        onTaxRateChange = onTaxRateChange,
                        onPaymentPlanChange = onPaymentPlanChange,
                        onApplyPartPercent = onApplyPartPercent,
                        onPartPaymentInputChange = onPartPaymentInputChange,
                        onSelectGateway = onSelectGateway,
                        onGatewayRefChange = onGatewayRefChange,
                        onMarkSettledChange = onMarkSettledChange,
                        onConfirmAndPay = onConfirmAndPay
                    )
                }
            }
        }
    }
}

@Composable
private fun PhoneLookupStep(
    wizard: BookingWizardState,
    recentCustomers: List<CustomerEntity>,
    onCountryCodeChange: (String) -> Unit,
    onLookupQueryChange: (String) -> Unit,
    onSelectRecentCustomer: (CustomerEntity) -> Unit,
    onSelectSearchCandidate: (CustomerSearchCandidate) -> Unit,
    onLookupPhone: () -> Unit
) {
    val countryCodes = listOf("+91", "+1", "+44", "+971", "+65")
    val isNumericQuery = remember(wizard.lookupQuery) {
        wizard.lookupQuery.isNotBlank() && Formatters.isLikelyPhoneQuery(wizard.lookupQuery)
    }

    val step1ListState = rememberLazyListState()

    LazyColumn(
        state = step1ListState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollbar(step1ListState),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionLabel("Step 1 · Find Customer")
                    Text(
                        text = "Search by phone number, mobile number, or customer name to pull matching Frappe ERPNext Contacts, Customer profiles, addresses, and past sales orders.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(countryCodes) { code ->
                            FilterChip(
                                selected = wizard.countryCode == code,
                                onClick = { onCountryCodeChange(code) },
                                label = {
                                    Text(
                                        text = code,
                                        fontFamily = JetBrainsMonoFontFamily
                                    )
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = wizard.lookupQuery,
                        onValueChange = onLookupQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("booking_phone_input"),
                        label = { Text("Phone, Mobile Number, or Customer Name") },
                        placeholder = { Text("e.g., 9876543210 or Acme Trading") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                        },
                        prefix = {
                            if (isNumericQuery && !wizard.lookupQuery.trim().startsWith("+")) {
                                Text(
                                    text = "${wizard.countryCode} ",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )

                    Button(
                        onClick = onLookupPhone,
                        enabled = !wizard.isLookingUpPhone,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("lookup_phone_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        if (wizard.isLookingUpPhone) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Searching ERPNext…")
                        } else {
                            Text("Search Customer & Continue")
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (wizard.searchCandidates.isNotEmpty()) {
            item {
                SectionLabel("Matching Customers (${wizard.searchCandidates.size})")
            }
            itemsIndexed(
                wizard.searchCandidates,
                key = { index, candidate ->
                    "candidate_${index}_${candidate.erpCustomerName ?: candidate.fullName}_${candidate.mobileNumber}"
                }
            ) { _, candidate ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectSearchCandidate(candidate) }
                        .testTag("search_candidate_${candidate.erpCustomerName ?: candidate.fullName}"),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = candidate.fullName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val phoneText = listOf(candidate.mobileNumber, candidate.phoneNumber)
                                .filter { it.isNotBlank() }
                                .distinct()
                                .joinToString(" · ")
                            if (phoneText.isNotBlank()) {
                                Text(
                                    text = phoneText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            val meta = listOfNotNull(
                                candidate.contactName?.let { "Contact: $it" },
                                candidate.territory?.takeIf { it.isNotBlank() }
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (recentCustomers.isNotEmpty()) {
            item {
                SectionLabel("Recent Customers on This Device")
            }
            itemsIndexed(
                recentCustomers.take(5),
                key = { index, customer -> "recent_${index}_${customer.phoneNumber}" }
            ) { _, customer ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectRecentCustomer(customer) },
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = customer.fullName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = customer.phoneNumber,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = customer.city,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddressDetailsStep(
    wizard: BookingWizardState,
    projects: List<ProjectEntity>,
    activeEventProject: String?,
    isLoadingProjects: Boolean,
    onSelectBookingProject: (String?) -> Unit,
    onRefreshProjects: () -> Unit,
    onPhoneChange: (String) -> Unit,
    onApplySavedAddress: (ErpAddressDto) -> Unit,
    onAddressFieldChange: (
        String?, String?, String?, String?, String?, String?, String?, String?, String?, String?
    ) -> Unit,
    onSelectDeliveryOption: (DeliveryOption) -> Unit,
    onOpenPastOrder: (Long) -> Unit,
    onContinue: () -> Unit
) {
    val step2ListState = rememberLazyListState()

    LazyColumn(
        state = step2ListState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollbar(step2ListState),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!wizard.phoneLookupMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = wizard.phoneLookupMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        if (wizard.pastOrders.isNotEmpty()) {
            item {
                SectionLabel("Previous Sales Orders (${wizard.pastOrders.size})")
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(wizard.pastOrders, key = { it.order.localId }) { past ->
                        val pastOrder = past.order
                        Card(
                            modifier = Modifier
                                .width(230.dp)
                                .clickable { onOpenPastOrder(pastOrder.localId) }
                                .testTag("past_order_card_${pastOrder.localId}"),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = pastOrder.displayOrderCode,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Text(
                                    text = Formatters.formatCurrency(pastOrder.grandTotal, pastOrder.currency),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = Formatters.formatShortDate(pastOrder.createdAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    PaymentStatusPill(statusName = pastOrder.paymentStatus)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (wizard.savedAddresses.isNotEmpty()) {
            item {
                SectionLabel("Saved ERPNext Addresses")
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(wizard.savedAddresses) { addr ->
                        FilterChip(
                            selected = wizard.erpAddressName == addr.name,
                            onClick = { onApplySavedAddress(addr) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = listOfNotNull(addr.addressLine1, addr.city).joinToString(", ").ifBlank { addr.name },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionLabel("Customer & Delivery Address")
                    ProjectDropdownField(
                        selectedProjectId = wizard.project,
                        activeTopEventId = activeEventProject,
                        projects = projects,
                        isLoading = isLoadingProjects,
                        onSelectProject = onSelectBookingProject,
                        onRefreshProjects = onRefreshProjects,
                        fieldTestTag = "booking_step2_project_dropdown"
                    )
                    OutlinedTextField(
                        value = wizard.customerName,
                        onValueChange = { onAddressFieldChange(it, null, null, null, null, null, null, null, null, null) },
                        label = { Text("Customer / Company Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_name_input")
                    )
                    OutlinedTextField(
                        value = wizard.phoneInput,
                        onValueChange = onPhoneChange,
                        label = { Text("Phone / Mobile Number *") },
                        leadingIcon = { Icon(imageVector = Icons.Filled.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_phone_step2_input")
                    )
                    OutlinedTextField(
                        value = wizard.customerEmail,
                        onValueChange = { onAddressFieldChange(null, it, null, null, null, null, null, null, null, null) },
                        label = { Text("Email (for payment receipt, optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = wizard.addressLine1,
                        onValueChange = { onAddressFieldChange(null, null, it, null, null, null, null, null, null, null) },
                        label = { Text("Street Address Line 1 *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_line1_input")
                    )
                    OutlinedTextField(
                        value = wizard.addressLine2,
                        onValueChange = { onAddressFieldChange(null, null, null, it, null, null, null, null, null, null) },
                        label = { Text("Suite / Landmark (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = wizard.postalCode,
                        onValueChange = { raw ->
                            val cleaned = raw.filter { it.isDigit() }.take(6)
                            onAddressFieldChange(null, null, null, null, null, null, cleaned, null, null, null)
                        },
                        label = { Text("PIN Code (auto-fills City, State & Country)") },
                        placeholder = { Text("e.g., 560001") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            if (wizard.isLookingUpPincode) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else if (wizard.pincodeLookupStatus?.startsWith("Auto-filled:") == true) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        supportingText = wizard.pincodeLookupStatus?.let { status ->
                            {
                                Text(
                                    text = status,
                                    color = if (status.startsWith("Auto-filled:")) {
                                        EmeraldPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_pincode_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = wizard.city,
                            onValueChange = { onAddressFieldChange(null, null, null, null, it, null, null, null, null, null) },
                            label = { Text("City *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("address_city_input")
                        )
                        OutlinedTextField(
                            value = wizard.state,
                            onValueChange = { onAddressFieldChange(null, null, null, null, null, it, null, null, null, null) },
                            label = { Text("State") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("address_state_input")
                        )
                    }
                    OutlinedTextField(
                        value = wizard.country,
                        onValueChange = { onAddressFieldChange(null, null, null, null, null, null, null, it, null, null) },
                        label = { Text("Country") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_country_input")
                    )
                    OutlinedTextField(
                        value = wizard.deliveryDate,
                        onValueChange = { onAddressFieldChange(null, null, null, null, null, null, null, null, it, null) },
                        label = { Text("Requested Delivery Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = wizard.notes,
                        onValueChange = { onAddressFieldChange(null, null, null, null, null, null, null, null, null, it) },
                        label = { Text("Delivery Instructions (optional)") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        SectionLabel("Delivery Options")
                    }
                    Text(
                        text = "Choose how this sales order will be fulfilled. Selecting an option updates the suggested delivery date.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DeliveryOption.entries.forEach { option ->
                        val selected = wizard.deliveryOption == option
                        val optionIcon = when (option) {
                            DeliveryOption.STANDARD_COURIER -> Icons.Filled.LocalShipping
                            DeliveryOption.EXPRESS_DELIVERY -> Icons.Filled.Bolt
                            DeliveryOption.SAME_DAY_DISPATCH -> Icons.Filled.FlashOn
                            DeliveryOption.SELF_PICKUP -> Icons.Filled.Storefront
                            DeliveryOption.SCHEDULED_FREIGHT -> Icons.Filled.Event
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectDeliveryOption(option) }
                                .testTag("delivery_option_${option.name.lowercase()}"),
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { onSelectDeliveryOption(option) }
                                )
                                Icon(
                                    imageVector = optionIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = option.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val leadLabel = when (option.defaultLeadDays) {
                                    0 -> "Today"
                                    1 -> "+1d"
                                    else -> "+${option.defaultLeadDays}d"
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ) {
                                    Text(
                                        text = leadLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("continue_to_items_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Continue to Items & Quantities")
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ItemsSelectionStep(
    wizard: BookingWizardState,
    catalogItems: List<CatalogItemEntity>,
    isSyncingCatalog: Boolean,
    onCatalogSearchChange: (String) -> Unit,
    onSyncCatalog: () -> Unit,
    onIncrementCatalogItem: (CatalogItemEntity) -> Unit,
    onAdjustItemQuantity: (String, Int) -> Unit,
    onUpdateItemRate: (itemCode: String, rawRate: String) -> Unit,
    onDiscountTypeChange: (DiscountType) -> Unit,
    onSelectDiscountPercent: (Double) -> Unit,
    onDiscountInputChange: (String) -> Unit,
    onContinue: () -> Unit
) {
    val filteredCatalog = remember(catalogItems, wizard.catalogSearch) {
        val q = wizard.catalogSearch.trim().lowercase()
        if (q.isEmpty()) catalogItems else catalogItems.filter {
            it.itemName.lowercase().contains(q) ||
                it.itemCode.lowercase().contains(q) ||
                it.itemGroup.lowercase().contains(q)
        }
    }

    val step3ListState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = step3ListState,
            modifier = Modifier
                .weight(1f)
                .verticalScrollbar(step3ListState),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (wizard.selectedItems.isNotEmpty()) {
                item {
                    SectionLabel("Selected Order Items (${wizard.selectedItems.sumOf { it.quantity }} units)")
                }
                itemsIndexed(
                    wizard.selectedItems,
                    key = { index, line -> "selected_${index}_${line.itemCode}" }
                ) { _, line ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = line.itemName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${line.itemCode} · UOM: ${line.uom}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onAdjustItemQuantity(line.itemCode, -1) }
                                    ) {
                                        Icon(
                                            imageVector = if (line.quantity == 1) Icons.Filled.DeleteOutline else Icons.Filled.Remove,
                                            contentDescription = stringResource(R.string.cd_remove_item)
                                        )
                                    }
                                    Text(
                                        text = "${line.quantity}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    IconButton(
                                        onClick = { onAdjustItemQuantity(line.itemCode, 1) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = stringResource(R.string.cd_add_item)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = line.rateInput,
                                    onValueChange = { onUpdateItemRate(line.itemCode, it) },
                                    label = { Text("Rate / ${line.uom}") },
                                    prefix = {
                                        Text(
                                            text = "₹",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                    },
                                    placeholder = { Text("0.00") },
                                    isError = line.rate <= 0.0,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .testTag("selected_item_rate_${line.itemCode}")
                                )
                                Column(
                                    modifier = Modifier.weight(0.85f),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = "Line Total",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = Formatters.formatCurrency(line.amount, wizard.currency),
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

                item {
                    OrderDiscountCard(
                        wizard = wizard,
                        onDiscountTypeChange = onDiscountTypeChange,
                        onSelectDiscountPercent = onSelectDiscountPercent,
                        onDiscountInputChange = onDiscountInputChange
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("ERPNext Item Master (${catalogItems.size})")
                    TextButton(
                        onClick = onSyncCatalog,
                        enabled = !isSyncingCatalog,
                        modifier = Modifier.testTag("sync_item_master_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isSyncingCatalog) "Syncing…" else "Pull from ERPNext")
                    }
                }
            }

            if (catalogItems.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = wizard.catalogSearch,
                        onValueChange = onCatalogSearchChange,
                        placeholder = { Text("Search ERPNext Item Master by name, code, or group") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catalog_search_input")
                    )
                }
                itemsIndexed(
                    filteredCatalog,
                    key = { index, item -> "catalog_${index}_${item.itemCode}" }
                ) { _, item ->
                    val selectedLine = wizard.selectedItems.firstOrNull { it.itemCode == item.itemCode }
                    val currentQty = selectedLine?.quantity ?: 0
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = if (currentQty > 0) 1.5.dp else 1.dp,
                            color = if (currentQty > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.itemName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.itemCode} · ${item.itemGroup}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (item.rate > 0.0) {
                                            "Master Rate: ${Formatters.formatCurrency(item.rate, wizard.currency)} / ${item.uom}"
                                        } else {
                                            "Set rate on selection · / ${item.uom}"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (currentQty == 0) {
                                    OutlinedButton(
                                        onClick = { onIncrementCatalogItem(item) },
                                        modifier = Modifier.testTag("catalog_add_${item.itemCode}")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Add")
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onAdjustItemQuantity(item.itemCode, -1) }) {
                                            Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.cd_remove_item))
                                        }
                                        Text(
                                            text = "$currentQty",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                        IconButton(onClick = { onAdjustItemQuantity(item.itemCode, 1) }) {
                                            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add_item))
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = selectedLine != null) {
                                if (selectedLine != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = selectedLine.rateInput,
                                            onValueChange = { onUpdateItemRate(item.itemCode, it) },
                                            label = { Text("Item Rate (₹ / ${item.uom})") },
                                            prefix = {
                                                Text(
                                                    text = "₹",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                                )
                                            },
                                            placeholder = { Text("Enter rate") },
                                            isError = selectedLine.rate <= 0.0,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1.25f)
                                                .testTag("catalog_item_rate_${item.itemCode}")
                                        )
                                        Column(
                                            modifier = Modifier.weight(0.85f),
                                            horizontalAlignment = Alignment.End
                                        ) {
                                            Text(
                                                text = "${selectedLine.quantity} × Rate",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = Formatters.formatCurrency(selectedLine.amount, wizard.currency),
                                                style = MaterialTheme.typography.titleSmall.copy(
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
                }
            } else {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Inventory2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "No ERPNext Item Master Loaded",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Pull your live Item Master from Frappe ERPNext to select items, set custom rates, and apply discounts.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Button(
                                onClick = onSyncCatalog,
                                enabled = !isSyncingCatalog,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pull_item_master_empty_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isSyncingCatalog) "Pulling Item Master…" else "Pull Item Master from ERPNext")
                            }
                        }
                    }
                }
            }
        }

        // Sticky Order Subtotal & Net Total Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${wizard.selectedItems.sumOf { it.quantity }} items selected",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (wizard.discountAmount > 0.0) {
                            Text(
                                text = "· -${Formatters.formatCurrency(wizard.discountAmount, wizard.currency)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = EmeraldPrimary
                            )
                        }
                    }
                    Text(
                        text = Formatters.formatCurrency(wizard.netSubtotal, wizard.currency),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Button(
                    onClick = onContinue,
                    enabled = wizard.selectedItems.isNotEmpty(),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("continue_to_payment_button")
                ) {
                    Text("Review & Pay")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderDiscountCard(
    wizard: BookingWizardState,
    onDiscountTypeChange: (DiscountType) -> Unit,
    onSelectDiscountPercent: (Double) -> Unit,
    onDiscountInputChange: (String) -> Unit
) {
    val presetPercents = listOf(0.0, 5.0, 10.0, 15.0, 20.0, 25.0)
    val exceedsMax = when (wizard.discountType) {
        DiscountType.PERCENTAGE -> wizard.parsedDiscountValue > 100.0
        DiscountType.AMOUNT -> wizard.subtotal > 0.0 && wizard.parsedDiscountValue > wizard.subtotal
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalOffer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    SectionLabel("Order Discount")
                }
                if (wizard.discountAmount > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "-${Formatters.formatCurrency(wizard.discountAmount, wizard.currency)}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = EmeraldPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiscountType.entries.forEach { type ->
                    val selected = wizard.discountType == type
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { onDiscountTypeChange(type) }
                            .testTag(
                                if (type == DiscountType.PERCENTAGE) "discount_mode_percent" else "discount_mode_amount"
                            ),
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            if (wizard.discountType == DiscountType.PERCENTAGE) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(presetPercents) { pct ->
                        val isSelected = if (pct == 0.0) {
                            wizard.discountAmount <= 0.0
                        } else {
                            wizard.effectiveDiscountPercent == pct
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectDiscountPercent(pct) },
                            label = { Text("${pct.toInt()}%") },
                            modifier = Modifier.testTag("discount_pct_${pct.toInt()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = wizard.discountInput,
                    onValueChange = onDiscountInputChange,
                    label = { Text("Custom Discount (%)") },
                    placeholder = { Text("e.g., 7.5") },
                    suffix = {
                        Text(
                            text = "%",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                        )
                    },
                    isError = exceedsMax,
                    supportingText = {
                        val msg = when {
                            exceedsMax -> "Maximum discount is 100% (capped automatically)."
                            wizard.discountAmount > 0.0 -> "Saves ${Formatters.formatCurrency(wizard.discountAmount, wizard.currency)} off ${Formatters.formatCurrency(wizard.subtotal, wizard.currency)}"
                            else -> "Choose a preset % above or enter any custom percentage."
                        }
                        Text(msg)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discount_value_input")
                )
            } else {
                OutlinedTextField(
                    value = wizard.discountInput,
                    onValueChange = onDiscountInputChange,
                    label = { Text("Actual Discount Amount (${wizard.currency})") },
                    placeholder = { Text("e.g., 500") },
                    prefix = {
                        Text(
                            text = "₹",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                        )
                    },
                    isError = exceedsMax,
                    supportingText = {
                        val msg = when {
                            exceedsMax -> "Discount capped at subtotal ${Formatters.formatCurrency(wizard.subtotal, wizard.currency)}."
                            wizard.discountAmount > 0.0 -> "Equivalent to ${DraftLineItem.formatEditableNumber(wizard.effectiveDiscountPercent)}% off subtotal"
                            else -> "Enter the flat discount amount in ${wizard.currency} to deduct from subtotal."
                        }
                        Text(msg)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discount_value_input")
                )
            }
        }
    }
}

@Composable
private fun ConfirmAndPaymentStep(
    wizard: BookingWizardState,
    projects: List<ProjectEntity>,
    activeEventProject: String?,
    isLoadingProjects: Boolean,
    upiSettings: UpiSettingsState,
    onSaveUpiSettings: (String, String) -> String?,
    onShowMessage: (String) -> Unit,
    onSelectBookingProject: (String?) -> Unit,
    onRefreshProjects: () -> Unit,
    onDiscountTypeChange: (DiscountType) -> Unit,
    onSelectDiscountPercent: (Double) -> Unit,
    onDiscountInputChange: (String) -> Unit,
    onTaxRateChange: (Double) -> Unit,
    onPaymentPlanChange: (PaymentPlanType) -> Unit,
    onApplyPartPercent: (Double) -> Unit,
    onPartPaymentInputChange: (String) -> Unit,
    onSelectGateway: (PaymentGateway) -> Unit,
    onGatewayRefChange: (String) -> Unit,
    onMarkSettledChange: (Boolean) -> Unit,
    onConfirmAndPay: () -> Unit
) {
    val step4ListState = rememberLazyListState()

    LazyColumn(
        state = step4ListState,
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollbar(step4ListState),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Order Summary Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionLabel("Order Confirmation Summary")
                    Text(
                        text = "${wizard.customerName} · ${wizard.phoneInput}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = listOf(wizard.addressLine1, wizard.addressLine2, wizard.city, wizard.state, wizard.postalCode)
                            .filter { it.isNotBlank() }
                            .joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ProjectDropdownField(
                        selectedProjectId = wizard.project,
                        activeTopEventId = activeEventProject,
                        projects = projects,
                        isLoading = isLoadingProjects,
                        onSelectProject = onSelectBookingProject,
                        onRefreshProjects = onRefreshProjects,
                        fieldTestTag = "booking_confirm_project_dropdown"
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${wizard.deliveryOption.displayName} · Est. ${wizard.deliveryDate}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    wizard.selectedItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.quantity}× ${item.itemName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@ ${Formatters.formatCurrency(item.rate, wizard.currency)} / ${item.uom}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = Formatters.formatCurrency(item.amount, wizard.currency),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Subtotal",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.formatCurrency(wizard.subtotal, wizard.currency),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                        )
                    }
                    if (wizard.discountAmount > 0.0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val discLabel = if (wizard.discountType == DiscountType.PERCENTAGE) {
                                "Discount (${DraftLineItem.formatEditableNumber(wizard.effectiveDiscountPercent)}%)"
                            } else {
                                "Discount (Flat)"
                            }
                            Text(
                                text = discLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldPrimary
                            )
                            Text(
                                text = "-${Formatters.formatCurrency(wizard.discountAmount, wizard.currency)}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = EmeraldPrimary
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tax:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(0.0, 5.0, 12.0, 18.0).forEach { rate ->
                            FilterChip(
                                selected = wizard.taxRatePercent == rate,
                                onClick = { onTaxRateChange(rate) },
                                label = { Text("${rate.toInt()}%") }
                            )
                        }
                    }
                    if (wizard.taxAmount > 0.0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Tax (${wizard.taxRatePercent.toInt()}%)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatCurrency(wizard.taxAmount, wizard.currency),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Grand Total", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = Formatters.formatCurrency(wizard.grandTotal, wizard.currency),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Order Discount Controls (% or Flat Amount)
        item {
            OrderDiscountCard(
                wizard = wizard,
                onDiscountTypeChange = onDiscountTypeChange,
                onSelectDiscountPercent = onSelectDiscountPercent,
                onDiscountInputChange = onDiscountInputChange
            )
        }

        // Part / Full Payment Plan Selector
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionLabel("Payment Structure (Supports Part Payments)")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentPlanOptionChip(
                            title = "Part Pay",
                            selected = wizard.paymentPlan == PaymentPlanType.PART_PAYMENT,
                            onClick = { onPaymentPlanChange(PaymentPlanType.PART_PAYMENT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("plan_part_payment")
                        )
                        PaymentPlanOptionChip(
                            title = "Full Pay",
                            selected = wizard.paymentPlan == PaymentPlanType.FULL,
                            onClick = { onPaymentPlanChange(PaymentPlanType.FULL) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("plan_full_payment")
                        )
                        PaymentPlanOptionChip(
                            title = "Pay Later",
                            selected = wizard.paymentPlan == PaymentPlanType.PAY_LATER,
                            onClick = { onPaymentPlanChange(PaymentPlanType.PAY_LATER) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("plan_pay_later")
                        )
                    }

                    if (wizard.paymentPlan == PaymentPlanType.PART_PAYMENT) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(25.0, 50.0, 75.0).forEach { pct ->
                                OutlinedButton(
                                    onClick = { onApplyPartPercent(pct) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Text("${pct.toInt()}%")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = wizard.partPaymentInput,
                            onValueChange = onPartPaymentInputChange,
                            label = { Text("Advance / Part Payment Amount (${wizard.currency})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("part_payment_amount_input")
                        )

                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Pay Now", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = Formatters.formatCurrency(wizard.effectivePayNowAmount, wizard.currency),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = EmeraldPrimary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Balance Tracked", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = Formatters.formatCurrency(wizard.remainingBalanceAfterPayNow, wizard.currency),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = AmberOchre
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Integrated Payment Gateway Selection
        if (wizard.paymentPlan != PaymentPlanType.PAY_LATER) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            SectionLabel("Integrated Payment Gateway")
                        }

                        PaymentGateway.entries.forEach { gateway ->
                            val selected = wizard.selectedGateway == gateway
                            val icon = when (gateway) {
                                PaymentGateway.UPI_INSTANT -> Icons.Filled.AccountBalance
                                PaymentGateway.RAZORPAY -> Icons.Filled.Payments
                                else -> Icons.Filled.CreditCard
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectGateway(gateway) }
                                    .testTag("gateway_${gateway.name.lowercase()}"),
                                shape = MaterialTheme.shapes.medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { onSelectGateway(gateway) }
                                    )
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = gateway.displayName,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = gateway.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (wizard.selectedGateway == PaymentGateway.UPI_INSTANT) {
                            val bookingContext = LocalContext.current
                            val bookingNote = listOfNotNull(
                                wizard.customerName.takeIf { it.isNotBlank() },
                                wizard.project?.takeIf { it.isNotBlank() }
                            ).joinToString(" - ").ifBlank { "Order Payment" }
                            UpiQrPaymentCard(
                                upiSettings = upiSettings,
                                amount = wizard.effectivePayNowAmount.takeIf { it > 0.0 },
                                note = bookingNote,
                                transactionRef = null,
                                onSaveUpiSettings = onSaveUpiSettings,
                                onShareQr = {
                                    val ok = UpiQrHelper.shareUpiQrCard(
                                        context = bookingContext,
                                        vpa = upiSettings.vpa,
                                        payeeName = upiSettings.effectivePayeeName,
                                        amount = wizard.effectivePayNowAmount.takeIf { it > 0.0 },
                                        note = bookingNote,
                                        customerPhone = wizard.phoneInput
                                    )
                                    if (!ok) {
                                        onShowMessage("Unable to open share sheet for UPI QR.")
                                    }
                                },
                                onCopiedVpa = { onShowMessage("Copied UPI VPA: ${upiSettings.vpa}") },
                                qrDisplaySize = 196.dp,
                                allowInlineVpaEdit = true
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Record Gateway Reference Immediately",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Enable if payment was already collected via terminal/UPI; otherwise opens ERPNext hosted checkout link.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = wizard.markSettledNow,
                                onCheckedChange = onMarkSettledChange,
                                modifier = Modifier.testTag("mark_settled_switch")
                            )
                        }

                        if (wizard.markSettledNow) {
                            OutlinedTextField(
                                value = wizard.gatewayReferenceInput,
                                onValueChange = onGatewayRefChange,
                                label = { Text("Gateway / UPI Transaction Reference (optional)") },
                                placeholder = { Text("e.g., pay_Qx92K18a or UTR...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onConfirmAndPay,
                enabled = !wizard.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_and_pay_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                if (wizard.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Booking & Syncing to ERPNext…")
                } else {
                    val label = when (wizard.paymentPlan) {
                        PaymentPlanType.PAY_LATER -> "Confirm Sales Order"
                        PaymentPlanType.PART_PAYMENT -> "Confirm & Pay ${Formatters.formatCurrency(wizard.effectivePayNowAmount, wizard.currency)}"
                        PaymentPlanType.FULL -> "Confirm & Pay ${Formatters.formatCurrency(wizard.grandTotal, wizard.currency)}"
                    }
                    Text(label, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun PaymentPlanOptionChip(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
