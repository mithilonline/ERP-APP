package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DeliveryOption
import com.example.data.local.OrderStatus
import com.example.data.local.OrderWithDetails
import com.example.data.local.ProjectEntity
import com.example.data.remote.ErpNextConfig
import com.example.ui.components.ErpSetupBanner
import com.example.ui.components.LivePulseDot
import com.example.ui.components.PartPaymentProgressBar
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.SyncStatusChip
import com.example.ui.components.resolveProjectDisplayName
import com.example.ui.components.verticalScrollbar
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BurntRust
import com.example.ui.theme.CardBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrimarySlateInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryCharcoalInk
import com.example.ui.theme.StatusConfirmedBg
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.WarmApricotWash
import com.example.ui.viewmodel.OrderFilter
import com.example.util.Formatters

@Composable
fun OrdersDashboardScreen(
    eventFilteredOrders: List<OrderWithDetails>,
    filteredOrders: List<OrderWithDetails>,
    projects: List<ProjectEntity>,
    selectedEventProjects: Set<String>,
    selectedFilter: OrderFilter,
    searchQuery: String,
    isOnline: Boolean,
    isSyncing: Boolean,
    remoteTotalCount: Int? = null,
    onFilterSelected: (OrderFilter) -> Unit,
    onSearchChanged: (String) -> Unit,
    onOrderClick: (Long) -> Unit,
    onSyncNow: () -> Unit,
    onOpenSyncTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeScopeLabel = when (selectedEventProjects.size) {
        0 -> "All Events"
        1 -> resolveProjectDisplayName(selectedEventProjects.first(), projects)
        else -> "${selectedEventProjects.size} Selected Events"
    }
    val syncedOrderCount = eventFilteredOrders.size
    val authoritativeTotalCount = maxOf(syncedOrderCount, remoteTotalCount ?: 0)
    val hasMoreOnServer = remoteTotalCount != null && remoteTotalCount > syncedOrderCount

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OrdersPageBanner(
                    scopeLabel = activeScopeLabel,
                    orderCount = authoritativeTotalCount,
                    isOnline = isOnline,
                    isSyncing = isSyncing,
                    onSyncNow = onSyncNow
                )
            }

            if (isSyncing) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = WarmApricotWash,
                        border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Syncing Sales Orders for $activeScopeLabel…",
                                style = MaterialTheme.typography.labelMedium,
                                color = BurntRust
                            )
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = BlazeOrange,
                                trackColor = PureWhite
                            )
                        }
                    }
                }
            }

            if (!ErpNextConfig.isConfigured) {
                item {
                    ErpSetupBanner(onOpenSyncTab = onOpenSyncTab)
                }
            }

            item {
                CompactSingleLineSearchBar(
                    query = searchQuery,
                    placeholder = "Search customer, mobile, project, or ID",
                    onQueryChange = onSearchChanged,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                val pendingDeliveryCount = remember(eventFilteredOrders) {
                    eventFilteredOrders.count { it.order.isPendingDelivery }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(OrderFilter.entries) { filter ->
                        val isSelected = filter == selectedFilter
                        val chipLabel = if (filter == OrderFilter.PENDING_DELIVERY && pendingDeliveryCount > 0) {
                            "${filter.label} ($pendingDeliveryCount)"
                        } else {
                            filter.label
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { onFilterSelected(filter) },
                            leadingIcon = if (filter == OrderFilter.PENDING_DELIVERY) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.LocalShipping,
                                        contentDescription = null,
                                        tint = if (isSelected) BlazeOrange else SecondaryCharcoalInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                null
                            },
                            label = {
                                Text(
                                    text = chipLabel,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = PureWhite,
                                labelColor = SecondaryCharcoalInk,
                                selectedContainerColor = WarmApricotWash,
                                selectedLabelColor = BurntRust
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = CardBorder,
                                selectedBorderColor = BlazeOrange,
                                borderWidth = 1.dp,
                                selectedBorderWidth = 1.5.dp
                            ),
                            modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            item {
                val isSubsetFiltered =
                    selectedFilter != OrderFilter.ALL || searchQuery.isNotBlank()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp)
                        .testTag("total_sales_orders_count"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isSubsetFiltered ->
                                "Showing ${filteredOrders.size} of $authoritativeTotalCount Sales Orders"
                            hasMoreOnServer ->
                                "Total Sales Orders ($syncedOrderCount synced on device)"
                            else ->
                                "Total Sales Orders"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = SecondaryCharcoalInk
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = WarmApricotWash,
                        border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "$authoritativeTotalCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = BurntRust,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // When no sales orders match the active event/filter, keep the list cleanly blank
            if (filteredOrders.isNotEmpty()) {
                items(filteredOrders, key = { it.order.localId }) { details ->
                    SalesOrderSummaryCard(
                        details = details,
                        projectLabel = resolveProjectDisplayName(details.order.project, projects),
                        onClick = { onOrderClick(details.order.localId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactSingleLineSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PureWhite,
        border = BorderStroke(
            width = if (isFocused) 1.5.dp else 1.dp,
            color = if (isFocused) BlazeOrange else CardBorder
        ),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = if (query.isNotBlank()) 2.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = if (isFocused) BlazeOrange else SecondaryCharcoalInk,
                modifier = Modifier.size(19.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryCharcoalInk.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    maxLines = 1,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = PrimarySlateInk),
                    cursorBrush = SolidColor(BlazeOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag("orders_search_input")
                )
            }
            if (query.isNotBlank()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear search",
                        tint = SecondaryCharcoalInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OrdersPageBanner(
    scopeLabel: String,
    orderCount: Int,
    isOnline: Boolean,
    isSyncing: Boolean,
    onSyncNow: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium),
        color = BlazeOrange,
        shadowElevation = 1.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_order_hero_1797048638525),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .align(Alignment.CenterEnd),
                alpha = 0.22f
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                BurntRust.copy(alpha = 0.96f),
                                BlazeOrange.copy(alpha = 0.90f),
                                BlazeOrange.copy(alpha = 0.82f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LivePulseDot(
                            color = if (ErpNextConfig.isConfigured && isOnline) StatusConfirmedBg else StatusPendingBg
                        )
                        Text(
                            text = when {
                                !ErpNextConfig.isConfigured -> "OFFLINE QUEUE · ${scopeLabel.uppercase()}"
                                !isOnline -> "OFFLINE · ${scopeLabel.uppercase()}"
                                else -> "ERPNEXT LIVE · ${scopeLabel.uppercase()}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Sales Orders",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PureWhite.copy(alpha = 0.20f)
                        ) {
                            Text(
                                text = "$orderCount",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite.copy(alpha = 0.18f)
                ) {
                    IconButton(
                        onClick = onSyncNow,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hero_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Sync,
                            contentDescription = stringResource(R.string.cd_sync_now),
                            tint = PureWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesOrderSummaryCard(
    details: OrderWithDetails,
    projectLabel: String,
    onClick: () -> Unit
) {
    val order = details.order
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("order_card_${order.localId}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.displayOrderCode,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = BurntRust
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = order.customerName,
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimarySlateInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PaymentStatusPill(statusName = order.paymentStatus)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (order.customerPhone.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = null,
                            tint = SecondaryCharcoalInk,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = order.customerPhone,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = SecondaryCharcoalInk
                        )
                    }
                }
                val locationSummary = order.city.ifBlank { order.addressLine1 }
                if (locationSummary.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = SecondaryCharcoalInk,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = locationSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryCharcoalInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val deliveryOpt = runCatching { DeliveryOption.valueOf(order.deliveryOption) }
                .getOrDefault(DeliveryOption.STANDARD_COURIER)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (projectLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = WarmApricotWash,
                        border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Event,
                                contentDescription = null,
                                tint = BlazeOrange,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = projectLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = BurntRust,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = null,
                            tint = BlazeOrange,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = deliveryOpt.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryCharcoalInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (details.deliveryNotes.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = WarmApricotWash,
                        border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "${details.deliveryNotes.size} DN",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = BurntRust,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (details.invoices.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = StatusConfirmedBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${details.invoices.size} Inv",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = PrimarySlateInk
                            )
                        }
                    }
                }
            }

            PartPaymentProgressBar(
                paidAmount = order.paidAmount,
                grandTotal = order.grandTotal,
                currency = order.currency
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SyncStatusChip(syncStatusName = order.syncStatus)
                    val statusLabel = runCatching { OrderStatus.valueOf(order.orderStatus).label }
                        .getOrDefault(order.orderStatus)
                    Text(
                        text = "· $statusLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryCharcoalInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val totalQty = details.items.sumOf { it.quantity }
                val dateQtyLabel = if (totalQty > 0) {
                    "$totalQty qty · ${Formatters.formatShortDate(order.createdAt)}"
                } else {
                    Formatters.formatShortDate(order.createdAt)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dateQtyLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = SecondaryCharcoalInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = Formatters.formatCurrency(order.grandTotal, order.currency),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = PrimarySlateInk,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
