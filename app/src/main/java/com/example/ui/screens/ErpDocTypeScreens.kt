package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CustomerEntity
import com.example.data.local.OrderWithDetails
import com.example.data.remote.ErpDeliveryNoteDto
import com.example.data.remote.ErpNextConfig
import com.example.data.remote.ErpSalesInvoiceDto
import com.example.data.repository.CustomerSearchCandidate
import com.example.ui.components.ErpSetupBanner
import com.example.ui.components.verticalScrollbar
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BurntRust
import com.example.ui.theme.CardBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusCancelledBg
import com.example.ui.theme.StatusCancelledCrimson
import com.example.ui.theme.StatusConfirmedBg
import com.example.ui.theme.StatusConfirmedEmerald
import com.example.ui.theme.StatusPendingAmber
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.WarmApricotWash
import com.example.ui.viewmodel.DocTypeDirectoryState
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocTypeTopBar(
    title: String,
    doctypeSubtitle: String,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = doctypeSubtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        actions = {
            IconButton(
                onClick = onRefresh,
                enabled = !isLoading,
                modifier = Modifier.testTag("doctype_refresh_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_sync_now)
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
private fun DocTypeSearchRow(
    query: String,
    placeholder: String,
    isLoading: Boolean,
    onQueryChange: (String) -> Unit,
    onSearchErp: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .testTag(testTag),
            placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = {
                        onQueryChange("")
                        if (ErpNextConfig.isConfigured) onSearchErp()
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearchErp() }),
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )
        if (ErpNextConfig.isConfigured) {
            Button(
                onClick = onSearchErp,
                enabled = !isLoading,
                modifier = Modifier.height(54.dp),
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
                Text("Search")
            }
        }
    }
}

@Composable
fun SalesInvoicesScreen(
    state: DocTypeDirectoryState<ErpSalesInvoiceDto>,
    cachedOrders: List<OrderWithDetails>,
    onSearchQueryChange: (String) -> Unit,
    onLoadInvoices: (String) -> Unit,
    onOpenSyncTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedStatus by remember { mutableStateOf("All") }
    val statusOptions = listOf("All", "Paid", "Partly Paid", "Unpaid", "Overdue", "Draft")

    LaunchedEffect(Unit) {
        if (ErpNextConfig.isConfigured && !state.hasLoadedOnce && !state.isLoading) {
            onLoadInvoices(state.searchQuery)
        }
    }

    val effectiveList = remember(state.items, cachedOrders) {
        if (state.items.isNotEmpty()) {
            state.items
        } else {
            cachedOrders.flatMap { orderDetails ->
                orderDetails.invoices.map { inv ->
                    ErpSalesInvoiceDto(
                        name = inv.erpInvoiceName,
                        customer = orderDetails.order.erpCustomerName,
                        customerName = orderDetails.order.customerName,
                        postingDate = inv.postingDate,
                        dueDate = inv.dueDate,
                        status = inv.status,
                        grandTotal = inv.grandTotal,
                        outstandingAmount = inv.outstandingAmount,
                        currency = inv.currency
                    )
                }
            }.distinctBy { it.name }
        }
    }

    val filtered = remember(effectiveList, state.searchQuery, selectedStatus) {
        val q = state.searchQuery.trim().lowercase()
        effectiveList.filter { inv ->
            val statusOk = selectedStatus == "All" ||
                (inv.status?.equals(selectedStatus, ignoreCase = true) == true)
            val queryOk = q.isEmpty() ||
                inv.name.lowercase().contains(q) ||
                (inv.customerName?.lowercase()?.contains(q) == true) ||
                (inv.customer?.lowercase()?.contains(q) == true) ||
                (inv.status?.lowercase()?.contains(q) == true)
            statusOk && queryOk
        }
    }

    val totalBilled = effectiveList.sumOf { it.grandTotal ?: 0.0 }
    val totalOutstanding = effectiveList.sumOf { it.outstandingAmount ?: 0.0 }
    val currency = effectiveList.firstOrNull()?.currency?.takeIf { it.isNotBlank() } ?: "INR"

    Column(modifier = modifier.fillMaxSize()) {
        DocTypeTopBar(
            title = stringResource(R.string.menu_sales_invoice),
            doctypeSubtitle = "ERPNext DocType · Sales Invoice",
            isLoading = state.isLoading,
            onRefresh = { onLoadInvoices(state.searchQuery) }
        )

        val invoicesListState = rememberLazyListState()

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = invoicesListState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScrollbar(invoicesListState),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = BurntRust,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DirectoryMetricCell(
                                label = "Invoices",
                                value = "${effectiveList.size}",
                                valueColor = PureWhite,
                                modifier = Modifier.weight(0.8f)
                            )
                            DirectoryMetricCell(
                                label = "Total Billed",
                                value = Formatters.formatCurrency(totalBilled, currency),
                                valueColor = StatusConfirmedBg,
                                modifier = Modifier.weight(1.1f)
                            )
                            DirectoryMetricCell(
                                label = "Outstanding",
                                value = Formatters.formatCurrency(totalOutstanding, currency),
                                valueColor = StatusPendingBg,
                                modifier = Modifier.weight(1.1f)
                            )
                        }
                    }
                }

                if (!ErpNextConfig.isConfigured) {
                    item { ErpSetupBanner(onOpenSyncTab = onOpenSyncTab) }
                }

                item {
                    DocTypeSearchRow(
                        query = state.searchQuery,
                        placeholder = "Search invoice ID, customer name, status",
                        isLoading = state.isLoading,
                        onQueryChange = onSearchQueryChange,
                        onSearchErp = { onLoadInvoices(state.searchQuery) },
                        testTag = "sales_invoice_search_input"
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(statusOptions) { st ->
                            val isSelected = selectedStatus == st
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedStatus = st },
                                label = { Text(st) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = PureWhite,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedContainerColor = WarmApricotWash,
                                    selectedLabelColor = BlazeOrange
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = CardBorder,
                                    selectedBorderColor = BlazeOrange,
                                    borderWidth = 1.dp,
                                    selectedBorderWidth = 1.5.dp
                                )
                            )
                        }
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    item {
                        ErrorBannerCard(message = state.errorMessage)
                    }
                }

                if (filtered.isEmpty() && !state.isLoading) {
                    item {
                        EmptyDocTypeCard(
                            icon = Icons.Filled.Description,
                            title = "No Sales Invoices Found",
                            body = if (ErpNextConfig.isConfigured) {
                                "Tap refresh or adjust your search to fetch Sales Invoice records from Frappe ERPNext."
                            } else {
                                "Configure Frappe ERPNext credentials in AI Studio Secrets to browse live Sales Invoices."
                            },
                            onRefresh = if (ErpNextConfig.isConfigured) ({ onLoadInvoices(state.searchQuery) }) else null
                        )
                    }
                } else {
                    items(filtered, key = { it.name }) { inv ->
                        val invStatus = inv.status?.ifBlank { "Submitted" } ?: "Submitted"
                        val outstanding = inv.outstandingAmount ?: 0.0
                        val isPaid = invStatus.equals("Paid", ignoreCase = true) || Formatters.isNearlyZero(outstanding)
                        val isOverdue = invStatus.equals("Overdue", ignoreCase = true)
                        val invCurrency = inv.currency?.takeIf { it.isNotBlank() } ?: currency

                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("doctype_invoice_${inv.name}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = inv.name,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = inv.customerName?.takeIf { it.isNotBlank() }
                                                ?: inv.customer?.takeIf { it.isNotBlank() }
                                                ?: "ERPNext Customer",
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = when {
                                            isPaid -> StatusConfirmedBg
                                            isOverdue -> StatusCancelledBg
                                            else -> StatusPendingBg
                                        }
                                    ) {
                                        Text(
                                            text = invStatus,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                isPaid -> StatusConfirmedEmerald
                                                isOverdue -> StatusCancelledCrimson
                                                else -> StatusPendingAmber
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
                                            inv.postingDate?.takeIf { it.isNotBlank() }?.let { "Posted: $it" },
                                            inv.dueDate?.takeIf { it.isNotBlank() }?.let { "Due: $it" }
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = Formatters.formatCurrency(inv.grandTotal ?: 0.0, invCurrency),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                        if (outstanding > 0.01) {
                                            Text(
                                                text = "Due: ${Formatters.formatCurrency(outstanding, invCurrency)}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = StatusPendingAmber
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomersScreen(
    state: DocTypeDirectoryState<CustomerSearchCandidate>,
    localCustomers: List<CustomerEntity>,
    onSearchQueryChange: (String) -> Unit,
    onLoadCustomers: (String) -> Unit,
    onBookOrderForCustomer: (CustomerSearchCandidate) -> Unit,
    onOpenSyncTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        if (ErpNextConfig.isConfigured && !state.hasLoadedOnce && !state.isLoading) {
            onLoadCustomers(state.searchQuery)
        }
    }

    val effectiveList = remember(state.items, localCustomers) {
        if (state.items.isNotEmpty()) {
            state.items
        } else {
            localCustomers.map { c ->
                CustomerSearchCandidate(
                    erpCustomerName = c.erpCustomerName,
                    fullName = c.fullName,
                    phoneNumber = c.phoneNumber,
                    mobileNumber = c.phoneNumber,
                    email = c.email,
                    contactName = null,
                    customerGroup = null,
                    territory = null,
                    primaryAddressName = c.erpAddressName,
                    addressSummary = listOf(c.addressLine1, c.city, c.state).filter { it.isNotBlank() }.joinToString(", "),
                    fromErpNext = !c.erpCustomerName.isNullOrBlank()
                )
            }
        }
    }

    val filtered = remember(effectiveList, state.searchQuery) {
        val q = state.searchQuery.trim().lowercase()
        val qDigits = Formatters.digitsOnly(q)
        if (q.isEmpty()) {
            effectiveList
        } else {
            effectiveList.filter { cust ->
                val phoneDigits = Formatters.digitsOnly(cust.phoneNumber)
                val mobileDigits = Formatters.digitsOnly(cust.mobileNumber)
                val digitMatch = qDigits.length >= 3 && (phoneDigits.contains(qDigits) || mobileDigits.contains(qDigits))
                digitMatch ||
                    cust.fullName.lowercase().contains(q) ||
                    (cust.erpCustomerName?.lowercase()?.contains(q) == true) ||
                    cust.phoneNumber.lowercase().contains(q) ||
                    cust.mobileNumber.lowercase().contains(q) ||
                    (cust.contactName?.lowercase()?.contains(q) == true) ||
                    (cust.email?.lowercase()?.contains(q) == true)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        DocTypeTopBar(
            title = stringResource(R.string.menu_customer),
            doctypeSubtitle = "ERPNext DocType · Customer & Contacts",
            isLoading = state.isLoading,
            onRefresh = { onLoadCustomers(state.searchQuery) }
        )

        val customersListState = rememberLazyListState()

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = customersListState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScrollbar(customersListState),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!ErpNextConfig.isConfigured) {
                    item { ErpSetupBanner(onOpenSyncTab = onOpenSyncTab) }
                }

                item {
                    DocTypeSearchRow(
                        query = state.searchQuery,
                        placeholder = "Search customer name, mobile, or phone",
                        isLoading = state.isLoading,
                        onQueryChange = onSearchQueryChange,
                        onSearchErp = { onLoadCustomers(state.searchQuery) },
                        testTag = "customer_directory_search_input"
                    )
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    item { ErrorBannerCard(message = state.errorMessage) }
                }

                if (filtered.isEmpty() && !state.isLoading) {
                    item {
                        EmptyDocTypeCard(
                            icon = Icons.Filled.Person,
                            title = "No Customers Found",
                            body = if (ErpNextConfig.isConfigured) {
                                "Search by customer name, mobile number, or phone number — or tap refresh to load Customers from ERPNext."
                            } else {
                                "Configure Frappe ERPNext credentials in AI Studio Secrets to browse ERPNext Customers."
                            },
                            onRefresh = if (ErpNextConfig.isConfigured) ({ onLoadCustomers(state.searchQuery) }) else null
                        )
                    }
                } else {
                    itemsIndexed(
                        filtered,
                        key = { index, customer ->
                            "cust_${index}_${customer.erpCustomerName ?: customer.fullName}_${customer.mobileNumber}"
                        }
                    ) { _, customer ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("doctype_customer_${customer.erpCustomerName ?: customer.fullName}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(40.dp)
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
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val subtitle = listOfNotNull(
                                                customer.erpCustomerName?.takeIf { it != customer.fullName },
                                                customer.customerGroup?.takeIf { it.isNotBlank() },
                                                customer.territory?.takeIf { it.isNotBlank() }
                                            ).joinToString(" · ")
                                            if (subtitle.isNotBlank()) {
                                                Text(
                                                    text = subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onBookOrderForCustomer(customer) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AddShoppingCart,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Order", style = MaterialTheme.typography.labelMedium)
                                    }
                                }

                                val displayPhone = listOf(customer.mobileNumber, customer.phoneNumber)
                                    .filter { it.isNotBlank() }
                                    .distinct()
                                    .joinToString(" · ")
                                if (displayPhone.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Phone,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = displayPhone,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                    }
                                }
                                if (!customer.email.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Email,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = customer.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (customer.addressSummary.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = customer.addressSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeliveryNotesScreen(
    state: DocTypeDirectoryState<ErpDeliveryNoteDto>,
    cachedOrders: List<OrderWithDetails>,
    isPreparingSharePdf: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onLoadDeliveryNotes: (String) -> Unit,
    onShareDeliveryNotePdf: (ErpDeliveryNoteDto) -> Unit,
    onOpenSyncTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedStatus by remember { mutableStateOf("All") }
    val statusOptions = listOf("All", "Completed", "To Bill", "Draft", "Return Issued")

    LaunchedEffect(Unit) {
        if (ErpNextConfig.isConfigured && !state.hasLoadedOnce && !state.isLoading) {
            onLoadDeliveryNotes(state.searchQuery)
        }
    }

    val effectiveList = remember(state.items, cachedOrders) {
        if (state.items.isNotEmpty()) {
            state.items
        } else {
            cachedOrders.flatMap { orderDetails ->
                orderDetails.deliveryNotes.map { dn ->
                    ErpDeliveryNoteDto(
                        name = dn.erpDeliveryNoteName,
                        customer = orderDetails.order.erpCustomerName,
                        customerName = orderDetails.order.customerName,
                        postingDate = dn.postingDate,
                        status = dn.status,
                        totalQty = dn.totalQty,
                        grandTotal = dn.grandTotal,
                        currency = dn.currency,
                        transporterName = dn.transporterName,
                        lrNo = dn.trackingNumber,
                        lrDate = dn.dispatchDate
                    )
                }
            }.distinctBy { it.name }
        }
    }

    val filtered = remember(effectiveList, state.searchQuery, selectedStatus) {
        val q = state.searchQuery.trim().lowercase()
        effectiveList.filter { dn ->
            val statusOk = selectedStatus == "All" ||
                (dn.status?.equals(selectedStatus, ignoreCase = true) == true)
            val queryOk = q.isEmpty() ||
                dn.name.lowercase().contains(q) ||
                (dn.customerName?.lowercase()?.contains(q) == true) ||
                (dn.customer?.lowercase()?.contains(q) == true) ||
                (dn.transporterName?.lowercase()?.contains(q) == true) ||
                (dn.lrNo?.lowercase()?.contains(q) == true)
            statusOk && queryOk
        }
    }

    val totalQty = effectiveList.sumOf { it.totalQty ?: 0.0 }
    val totalValue = effectiveList.sumOf { it.grandTotal ?: 0.0 }
    val currency = effectiveList.firstOrNull()?.currency?.takeIf { it.isNotBlank() } ?: "INR"

    Column(modifier = modifier.fillMaxSize()) {
        DocTypeTopBar(
            title = stringResource(R.string.menu_delivery_notes),
            doctypeSubtitle = "ERPNext DocType · Delivery Note",
            isLoading = state.isLoading,
            onRefresh = { onLoadDeliveryNotes(state.searchQuery) }
        )

        val deliveryNotesListState = rememberLazyListState()

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = deliveryNotesListState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScrollbar(deliveryNotesListState),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = BurntRust,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DirectoryMetricCell(
                                label = "Notes",
                                value = "${effectiveList.size}",
                                valueColor = PureWhite,
                                modifier = Modifier.weight(0.8f)
                            )
                            DirectoryMetricCell(
                                label = "Dispatched Qty",
                                value = if (totalQty % 1.0 == 0.0) "${totalQty.toInt()}" else "$totalQty",
                                valueColor = StatusConfirmedBg,
                                modifier = Modifier.weight(1f)
                            )
                            DirectoryMetricCell(
                                label = "Total Value",
                                value = Formatters.formatCurrency(totalValue, currency),
                                valueColor = StatusPendingBg,
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                    }
                }

                if (!ErpNextConfig.isConfigured) {
                    item { ErpSetupBanner(onOpenSyncTab = onOpenSyncTab) }
                }

                item {
                    DocTypeSearchRow(
                        query = state.searchQuery,
                        placeholder = "Search DN ID, customer, carrier, LR #",
                        isLoading = state.isLoading,
                        onQueryChange = onSearchQueryChange,
                        onSearchErp = { onLoadDeliveryNotes(state.searchQuery) },
                        testTag = "delivery_note_search_input"
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(statusOptions) { st ->
                            val isSelected = selectedStatus == st
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedStatus = st },
                                label = { Text(st) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = PureWhite,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedContainerColor = WarmApricotWash,
                                    selectedLabelColor = BlazeOrange
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = CardBorder,
                                    selectedBorderColor = BlazeOrange,
                                    borderWidth = 1.dp,
                                    selectedBorderWidth = 1.5.dp
                                )
                            )
                        }
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    item { ErrorBannerCard(message = state.errorMessage) }
                }

                if (filtered.isEmpty() && !state.isLoading) {
                    item {
                        EmptyDocTypeCard(
                            icon = Icons.Filled.LocalShipping,
                            title = "No Delivery Notes Found",
                            body = if (ErpNextConfig.isConfigured) {
                                "Tap refresh or adjust your search to fetch Delivery Note records from Frappe ERPNext."
                            } else {
                                "Configure Frappe ERPNext credentials in AI Studio Secrets to browse live Delivery Notes."
                            },
                            onRefresh = if (ErpNextConfig.isConfigured) ({ onLoadDeliveryNotes(state.searchQuery) }) else null
                        )
                    }
                } else {
                    items(filtered, key = { it.name }) { note ->
                        val dnStatus = note.status?.ifBlank { "Submitted" } ?: "Submitted"
                        val isComplete = dnStatus.equals("Completed", ignoreCase = true)
                        val dnCurrency = note.currency?.takeIf { it.isNotBlank() } ?: currency

                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("doctype_dn_${note.name}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = note.name,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = note.customerName?.takeIf { it.isNotBlank() }
                                                ?: note.customer?.takeIf { it.isNotBlank() }
                                                ?: "ERPNext Customer",
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isComplete) {
                                            StatusConfirmedBg
                                        } else {
                                            StatusPendingBg
                                        }
                                    ) {
                                        Text(
                                            text = dnStatus,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isComplete) {
                                                StatusConfirmedEmerald
                                            } else {
                                                StatusPendingAmber
                                            },
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val qtyVal = note.totalQty ?: 0.0
                                    val qtyLabel = if (qtyVal % 1.0 == 0.0) "${qtyVal.toInt()}" else "$qtyVal"
                                    Text(
                                        text = listOfNotNull(
                                            note.postingDate?.takeIf { it.isNotBlank() }?.let { "Posted: $it" },
                                            if (qtyVal > 0.0) "Qty: $qtyLabel" else null
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = Formatters.formatCurrency(note.grandTotal ?: 0.0, dnCurrency),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                                    )
                                }

                                if (!note.transporterName.isNullOrBlank() || !note.lrNo.isNullOrBlank()) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = listOfNotNull(
                                                note.transporterName?.takeIf { it.isNotBlank() }?.let { "Carrier: $it" },
                                                note.lrNo?.takeIf { it.isNotBlank() }?.let { "LR/Track: $it" },
                                                note.lrDate?.takeIf { it.isNotBlank() }?.let { "Date: $it" }
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = { onShareDeliveryNotePdf(note) },
                                    enabled = !isPreparingSharePdf,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("doctype_dn_share_${note.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = stringResource(R.string.cd_share_whatsapp),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share PDF on WhatsApp")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoryMetricCell(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = PureWhite.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.12f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = PureWhite.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ErrorBannerCard(message: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun EmptyDocTypeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    onRefresh: (() -> Unit)?
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onRefresh != null) {
                OutlinedButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Fetch From ERPNext")
                }
            }
        }
    }
}
