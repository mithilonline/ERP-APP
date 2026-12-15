package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.local.SyncStatus
import com.example.data.remote.ErpNextConfig
import com.example.ui.components.EventProjectTopBar
import com.example.ui.components.LivePulseDot
import com.example.ui.components.verticalScrollbar
import com.example.ui.screens.BookOrderScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DeliveryNotesScreen
import com.example.ui.screens.ErpSyncScreen
import com.example.ui.screens.FrappeLoginScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.screens.OrdersDashboardScreen
import com.example.ui.screens.ReceiveUpiQrScreen
import com.example.ui.screens.SalesInvoicesScreen
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BurntRust
import com.example.ui.theme.CardBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrimarySlateInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryCharcoalInk
import com.example.ui.theme.StatusConfirmedBg
import com.example.ui.theme.StatusCancelledBg
import com.example.ui.theme.StatusCancelledCrimson
import com.example.ui.theme.StatusPendingAmber
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.WarmApricotWash
import com.example.ui.viewmodel.OrderViewModel
import com.example.ui.viewmodel.UiEvent
import com.example.util.PdfShareHelper
import kotlinx.coroutines.launch

private object AppRoutes {
    const val ORDERS = "orders"
    const val SALES_INVOICES = "sales_invoices"
    const val CUSTOMERS = "customers"
    const val DELIVERY_NOTES = "delivery_notes"
    const val BOOK = "book_order"
    const val UPI_QR = "upi_qr"
    const val SYNC = "erp_sync"
    const val ORDER_DETAIL = "order_detail/{orderId}"
    fun orderDetail(orderId: Long) = "order_detail/$orderId"
}

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private data class SideMenuDocTypeItem(
    val route: String,
    val labelRes: Int,
    val erpDocType: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopLevelDestinations = listOf(
    TopLevelDestination(
        route = AppRoutes.ORDERS,
        labelRes = R.string.nav_orders,
        selectedIcon = Icons.Filled.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong
    ),
    TopLevelDestination(
        route = AppRoutes.BOOK,
        labelRes = R.string.nav_book,
        selectedIcon = Icons.Filled.AddShoppingCart,
        unselectedIcon = Icons.Outlined.AddShoppingCart
    ),
    TopLevelDestination(
        route = AppRoutes.SYNC,
        labelRes = R.string.nav_sync,
        selectedIcon = Icons.Filled.CloudSync,
        unselectedIcon = Icons.Outlined.CloudSync
    )
)

private val SideMenuDocTypes = listOf(
    SideMenuDocTypeItem(
        route = AppRoutes.ORDERS,
        labelRes = R.string.menu_sales_order,
        erpDocType = "Sales Order",
        selectedIcon = Icons.Filled.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong
    ),
    SideMenuDocTypeItem(
        route = AppRoutes.SALES_INVOICES,
        labelRes = R.string.menu_sales_invoice,
        erpDocType = "Sales Invoice",
        selectedIcon = Icons.Filled.Description,
        unselectedIcon = Icons.Outlined.Description
    ),
    SideMenuDocTypeItem(
        route = AppRoutes.CUSTOMERS,
        labelRes = R.string.menu_customer,
        erpDocType = "Customer",
        selectedIcon = Icons.Filled.People,
        unselectedIcon = Icons.Outlined.People
    ),
    SideMenuDocTypeItem(
        route = AppRoutes.DELIVERY_NOTES,
        labelRes = R.string.menu_delivery_notes,
        erpDocType = "Delivery Note",
        selectedIcon = Icons.Filled.LocalShipping,
        unselectedIcon = Icons.Outlined.LocalShipping
    )
)

@Composable
fun OrderPulseApp(
    viewModel: OrderViewModel = viewModel()
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    if (!authState.isAuthenticated) {
        FrappeLoginScreen(
            authState = authState,
            isOnline = isOnline,
            onSiteUrlChange = viewModel::updateLoginSiteUrl,
            onUsernameChange = viewModel::updateLoginUsername,
            onPasswordChange = viewModel::updateLoginPassword,
            onLoginSubmit = viewModel::loginWithFrappe
        )
        return
    }

    var showLogoutDialog by remember { mutableStateOf(false) }

    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val eventFilteredOrders by viewModel.eventFilteredOrders.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val selectedEventProjects by viewModel.selectedEventProjects.collectAsStateWithLifecycle()
    val projectListState by viewModel.projectListState.collectAsStateWithLifecycle()
    val filteredOrders by viewModel.filteredOrders.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val wizard by viewModel.wizard.collectAsStateWithLifecycle()
    val catalogItems by viewModel.catalogItems.collectAsStateWithLifecycle()
    val recentCustomers by viewModel.recentCustomers.collectAsStateWithLifecycle()
    val syncPanel by viewModel.syncPanel.collectAsStateWithLifecycle()
    val remoteOrderTotalCount by viewModel.remoteOrderTotalCount.collectAsStateWithLifecycle()
    val syncLogs by viewModel.syncLogs.collectAsStateWithLifecycle()
    val isRefreshingOrder by viewModel.isRefreshingOrder.collectAsStateWithLifecycle()
    val warehouseState by viewModel.warehouseState.collectAsStateWithLifecycle()
    val upiSettings by viewModel.upiSettings.collectAsStateWithLifecycle()
    val isPreparingSharePdf by viewModel.isPreparingSharePdf.collectAsStateWithLifecycle()
    val salesInvoicesState by viewModel.salesInvoicesState.collectAsStateWithLifecycle()
    val deliveryNotesState by viewModel.deliveryNotesState.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()

    val queuedCount = remember(allOrders) {
        allOrders.count { it.order.syncStatus != SyncStatus.SYNCED.name }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val topLevelAndDrawerRoutes = remember {
        setOf(
            AppRoutes.ORDERS,
            AppRoutes.SALES_INVOICES,
            AppRoutes.CUSTOMERS,
            AppRoutes.DELIVERY_NOTES,
            AppRoutes.BOOK,
            AppRoutes.UPI_QR,
            AppRoutes.SYNC
        )
    }
    val showTopLevelNav = currentRoute in topLevelAndDrawerRoutes

    val navigateToRoute: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(AppRoutes.ORDERS) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val openSideMenu: () -> Unit = {
        coroutineScope.launch { drawerState.open() }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.OpenCheckoutUrl -> openSafeHttpsCheckout(context, event.url, snackbarHostState)
                is UiEvent.OrderBooked -> {
                    navController.navigate(AppRoutes.orderDetail(event.orderLocalId)) {
                        popUpTo(AppRoutes.ORDERS) { inclusive = false }
                    }
                }
                UiEvent.NavigateToBooking -> {
                    navigateToRoute(AppRoutes.BOOK)
                }
                is UiEvent.SharePdfOnWhatsApp -> {
                    val launched = PdfShareHelper.sharePdfOnWhatsApp(
                        context = context,
                        pdfFile = event.pdfFile,
                        caption = event.caption,
                        customerPhone = event.customerPhone
                    )
                    if (!launched) {
                        snackbarHostState.showSnackbar("No app available on this device to share PDF.")
                    }
                }
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = showTopLevelNav,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.widthIn(max = 310.dp),
                drawerContainerColor = PureWhite
            ) {
                // Branded Orange & White ERPNext Side Menu Header
                Surface(
                    color = BlazeOrange,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LivePulseDot(
                                color = if (ErpNextConfig.isConfigured && isOnline) StatusConfirmedBg else StatusPendingBg
                            )
                            Text(
                                text = when {
                                    !ErpNextConfig.isConfigured -> "OFFLINE QUEUE MODE"
                                    !isOnline -> "NO INTERNET · OFFLINE MODE"
                                    else -> ErpNextConfig.displayHost
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = PureWhite.copy(alpha = 0.92f)
                            )
                        }
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite
                        )
                        authState.session?.let { activeUser ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = PureWhite.copy(alpha = 0.16f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AccountCircle,
                                        contentDescription = null,
                                        tint = PureWhite
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeUser.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = activeUser.userId,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = PureWhite.copy(alpha = 0.88f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } ?: Text(
                            text = "Frappe ERPNext DocTypes",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.85f)
                        )
                    }
                }

                val drawerScrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScrollbar(drawerScrollState)
                        .verticalScroll(drawerScrollState)
                ) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "ERPNEXT DOCTYPES",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )

                SideMenuDocTypes.forEach { item ->
                    val selected = currentRoute == item.route
                    NavigationDrawerItem(
                        label = {
                            Column {
                                Text(
                                    text = stringResource(item.labelRes),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "DocType: ${item.erpDocType}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        selected = selected,
                        onClick = {
                            coroutineScope.launch { drawerState.close() }
                            navigateToRoute(item.route)
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = stringResource(item.labelRes)
                            )
                        },
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag("drawer_${item.route}"),
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = WarmApricotWash,
                            selectedIconColor = BlazeOrange,
                            selectedTextColor = BurntRust,
                            unselectedIconColor = SecondaryCharcoalInk,
                            unselectedTextColor = PrimarySlateInk
                        )
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    color = CardBorder
                )

                Text(
                    text = "QUICK ACTIONS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )

                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.nav_book)) },
                    selected = currentRoute == AppRoutes.BOOK,
                    onClick = {
                        coroutineScope.launch { drawerState.close() }
                        viewModel.resetWizard()
                        navigateToRoute(AppRoutes.BOOK)
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentRoute == AppRoutes.BOOK) Icons.Filled.AddShoppingCart else Icons.Outlined.AddShoppingCart,
                            contentDescription = stringResource(R.string.nav_book)
                        )
                    },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("drawer_book_order"),
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = WarmApricotWash,
                        selectedIconColor = BlazeOrange,
                        selectedTextColor = BurntRust,
                        unselectedIconColor = SecondaryCharcoalInk,
                        unselectedTextColor = PrimarySlateInk
                    )
                )

                NavigationDrawerItem(
                    label = {
                        Column {
                            Text(
                                text = stringResource(R.string.menu_upi_qr),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (upiSettings.isConfigured) upiSettings.vpa else "Set VPA & Payment QR",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    selected = currentRoute == AppRoutes.UPI_QR,
                    onClick = {
                        coroutineScope.launch { drawerState.close() }
                        navigateToRoute(AppRoutes.UPI_QR)
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentRoute == AppRoutes.UPI_QR) Icons.Filled.QrCode2 else Icons.Outlined.QrCode2,
                            contentDescription = stringResource(R.string.menu_upi_qr)
                        )
                    },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("drawer_upi_qr"),
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = WarmApricotWash,
                        selectedIconColor = BlazeOrange,
                        selectedTextColor = BurntRust,
                        unselectedIconColor = SecondaryCharcoalInk,
                        unselectedTextColor = PrimarySlateInk
                    )
                )

                NavigationDrawerItem(
                    label = { Text("ERPNext Sync & Logs") },
                    selected = currentRoute == AppRoutes.SYNC,
                    onClick = {
                        coroutineScope.launch { drawerState.close() }
                        navigateToRoute(AppRoutes.SYNC)
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentRoute == AppRoutes.SYNC) Icons.Filled.CloudSync else Icons.Outlined.CloudSync,
                            contentDescription = stringResource(R.string.nav_sync)
                        )
                    },
                    badge = if (queuedCount > 0) {
                        { Badge(containerColor = BurntRust, contentColor = PureWhite) { Text("$queuedCount") } }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("drawer_erp_sync"),
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = WarmApricotWash,
                        selectedIconColor = BlazeOrange,
                        selectedTextColor = BurntRust,
                        unselectedIconColor = SecondaryCharcoalInk,
                        unselectedTextColor = PrimarySlateInk
                    )
                )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = CardBorder
                )

                NavigationDrawerItem(
                    label = {
                        Column {
                            Text(
                                text = stringResource(R.string.logout_button),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            authState.session?.userId?.let { user ->
                                Text(
                                    text = "Switch Frappe user ($user)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryCharcoalInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    selected = false,
                    onClick = {
                        coroutineScope.launch { drawerState.close() }
                        showLogoutDialog = true
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.cd_logout)
                        )
                    },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .padding(bottom = 12.dp)
                        .testTag("drawer_logout_button"),
                    colors = NavigationDrawerItemDefaults.colors(
                        unselectedContainerColor = StatusCancelledBg.copy(alpha = 0.45f),
                        unselectedIconColor = StatusCancelledCrimson,
                        unselectedTextColor = StatusCancelledCrimson
                    )
                )
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail && showTopLevelNav) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToRoute(dest.route) },
                                icon = {
                                    NavTabIcon(
                                        dest = dest,
                                        selected = selected,
                                        queuedCount = queuedCount
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    floatingActionButton = {
                        if (currentRoute == AppRoutes.ORDERS) {
                            ExtendedFloatingActionButton(
                                onClick = {
                                    viewModel.resetWizard()
                                    navigateToRoute(AppRoutes.BOOK)
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = stringResource(R.string.cd_book_new_order)
                                    )
                                },
                                text = { Text("Book Order") },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_book_order")
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavRail && showTopLevelNav) {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                TopLevelDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToRoute(dest.route) },
                                        icon = {
                                            NavTabIcon(
                                                dest = dest,
                                                selected = selected,
                                                queuedCount = queuedCount
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        modifier = Modifier.testTag("nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (showTopLevelNav) {
                            EventProjectTopBar(
                                projects = projects,
                                selectedProjectIds = selectedEventProjects,
                                isLoading = projectListState.isLoading,
                                onOpenMenu = openSideMenu,
                                onApplyFilter = viewModel::applyEventProjectFilter,
                                onRefreshProjects = { viewModel.refreshProjects(silent = false) }
                            )
                        }
                        if (!isOnline) {
                            OfflineStatusBanner(queuedCount = queuedCount)
                        }
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.ORDERS,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            composable(AppRoutes.ORDERS) {
                                OrdersDashboardScreen(
                                    eventFilteredOrders = eventFilteredOrders,
                                    filteredOrders = filteredOrders,
                                    projects = projects,
                                    selectedEventProjects = selectedEventProjects,
                                    selectedFilter = selectedFilter,
                                    searchQuery = searchQuery,
                                    isOnline = isOnline,
                                    isSyncing = syncPanel.isSyncingNow,
                                    remoteTotalCount = remoteOrderTotalCount,
                                    onFilterSelected = viewModel::setOrderFilter,
                                    onSearchChanged = viewModel::setSearchQuery,
                                    onOrderClick = { id ->
                                        navController.navigate(AppRoutes.orderDetail(id))
                                    },
                                    onSyncNow = { viewModel.runFullSync() },
                                    onOpenSyncTab = { navigateToRoute(AppRoutes.SYNC) }
                                )
                            }

                        composable(AppRoutes.SALES_INVOICES) {
                            SalesInvoicesScreen(
                                state = salesInvoicesState,
                                cachedOrders = allOrders,
                                onSearchQueryChange = viewModel::updateSalesInvoiceSearch,
                                onLoadInvoices = viewModel::loadSalesInvoices,
                                onOpenSyncTab = { navigateToRoute(AppRoutes.SYNC) }
                            )
                        }

                        composable(AppRoutes.CUSTOMERS) {
                            CustomersScreen(
                                state = customersState,
                                localCustomers = recentCustomers,
                                onSearchQueryChange = viewModel::updateCustomerDirectorySearch,
                                onLoadCustomers = viewModel::loadCustomers,
                                onBookOrderForCustomer = viewModel::startOrderForCustomer,
                                onOpenSyncTab = { navigateToRoute(AppRoutes.SYNC) }
                            )
                        }

                        composable(AppRoutes.DELIVERY_NOTES) {
                            DeliveryNotesScreen(
                                state = deliveryNotesState,
                                cachedOrders = allOrders,
                                isPreparingSharePdf = isPreparingSharePdf,
                                onSearchQueryChange = viewModel::updateDeliveryNoteSearch,
                                onLoadDeliveryNotes = viewModel::loadDeliveryNotes,
                                onShareDeliveryNotePdf = viewModel::shareErpDeliveryNoteOnWhatsApp,
                                onOpenSyncTab = { navigateToRoute(AppRoutes.SYNC) }
                            )
                        }

                        composable(AppRoutes.BOOK) {
                            BookOrderScreen(
                                wizard = wizard,
                                projects = projects,
                                activeEventProject = selectedEventProjects.lastOrNull(),
                                isLoadingProjects = projectListState.isLoading,
                                catalogItems = catalogItems,
                                recentCustomers = recentCustomers,
                                isSyncingCatalog = syncPanel.isSyncingNow,
                                upiSettings = upiSettings,
                                onSaveUpiSettings = viewModel::saveUpiSettings,
                                onShowMessage = { msg ->
                                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onSelectBookingProject = viewModel::selectBookingProject,
                                onRefreshProjects = { viewModel.refreshProjects(silent = false) },
                                onCountryCodeChange = viewModel::updateCountryCode,
                                onLookupQueryChange = viewModel::updateLookupQuery,
                                onPhoneChange = viewModel::updatePhoneInput,
                                onSelectRecentCustomer = viewModel::selectRecentCustomer,
                                onSelectSearchCandidate = viewModel::selectSearchCandidate,
                                onLookupPhone = viewModel::lookupPhoneAndProceed,
                                onApplySavedAddress = viewModel::applySavedAddress,
                                onAddressFieldChange = { name, email, l1, l2, city, st, zip, country, date, notes ->
                                    viewModel.updateAddressFields(
                                        customerName = name,
                                        customerEmail = email,
                                        addressLine1 = l1,
                                        addressLine2 = l2,
                                        city = city,
                                        state = st,
                                        postalCode = zip,
                                        country = country,
                                        deliveryDate = date,
                                        notes = notes
                                    )
                                },
                                onSelectDeliveryOption = viewModel::selectDeliveryOption,
                                onGoToStep = viewModel::goToStep,
                                onCatalogSearchChange = viewModel::updateCatalogSearch,
                                onSyncCatalog = viewModel::syncCatalogFromErpNext,
                                onIncrementCatalogItem = viewModel::incrementCatalogItem,
                                onAdjustItemQuantity = viewModel::adjustItemQuantity,
                                onUpdateItemRate = viewModel::updateItemRate,
                                onDiscountTypeChange = viewModel::setDiscountType,
                                onSelectDiscountPercent = viewModel::selectDiscountPercent,
                                onDiscountInputChange = viewModel::updateDiscountInput,
                                onTaxRateChange = viewModel::setTaxRate,
                                onPaymentPlanChange = viewModel::setPaymentPlan,
                                onApplyPartPercent = viewModel::applyPartPaymentPercent,
                                onPartPaymentInputChange = viewModel::updatePartPaymentInput,
                                onSelectGateway = viewModel::selectGateway,
                                onGatewayRefChange = viewModel::updateGatewayReference,
                                onMarkSettledChange = viewModel::setMarkSettledNow,
                                onConfirmAndPay = viewModel::submitSalesOrder,
                                onOpenPastOrder = { pastOrderId ->
                                    navController.navigate(AppRoutes.orderDetail(pastOrderId))
                                }
                            )
                        }

                        composable(AppRoutes.UPI_QR) {
                            ReceiveUpiQrScreen(
                                upiSettings = upiSettings,
                                onSaveUpiSettings = viewModel::saveUpiSettings,
                                onShowMessage = { msg ->
                                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        }

                        composable(AppRoutes.SYNC) {
                            ErpSyncScreen(
                                syncState = syncPanel,
                                activeSession = authState.session,
                                upiSettings = upiSettings,
                                isLoggingOut = authState.isLoggingOut,
                                isOnline = isOnline,
                                catalogCount = catalogItems.size,
                                queuedOrderCount = queuedCount,
                                syncLogs = syncLogs,
                                onTestConnection = viewModel::testErpConnection,
                                onRunFullSync = { viewModel.runFullSync() },
                                onSyncCatalog = viewModel::syncCatalogFromErpNext,
                                onOpenUpiQr = { navigateToRoute(AppRoutes.UPI_QR) },
                                onRequestLogout = { showLogoutDialog = true },
                                onClearSyncLogs = viewModel::clearSyncLogs
                            )
                        }

                        composable(
                            route = AppRoutes.ORDER_DETAIL,
                            arguments = listOf(navArgument("orderId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val orderId = backStackEntry.arguments?.getLong("orderId") ?: return@composable
                            val orderFlow = remember(orderId) { viewModel.observeOrder(orderId) }
                            val details by orderFlow.collectAsStateWithLifecycle()

                            OrderDetailScreen(
                                orderLocalId = orderId,
                                details = details,
                                projects = projects,
                                isRefreshing = isRefreshingOrder,
                                warehouseState = warehouseState,
                                upiSettings = upiSettings,
                                isPreparingSharePdf = isPreparingSharePdf,
                                onSaveUpiSettings = viewModel::saveUpiSettings,
                                onShowMessage = { msg ->
                                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onStartRealTimeTracking = viewModel::startRealTimeTracking,
                                onStopRealTimeTracking = viewModel::stopRealTimeTracking,
                                onBack = { navController.popBackStack() },
                                onRefreshStatus = { viewModel.refreshSingleOrderStatus(orderId) },
                                onSyncOrder = { viewModel.syncSingleOrder(orderId) },
                                onLoadEnabledWarehouses = viewModel::loadEnabledWarehouses,
                                onDeliverOrder = { sourceWarehouse, transporter, lrNo, onDelivered ->
                                    viewModel.deliverSalesOrder(
                                        orderLocalId = orderId,
                                        sourceWarehouse = sourceWarehouse,
                                        transporterName = transporter,
                                        lrNo = lrNo,
                                        onDelivered = onDelivered
                                    )
                                },
                                onShareSalesOrderPdf = { viewModel.shareSalesOrderPdfOnWhatsApp(orderId) },
                                onShareDeliveryNotePdf = { dn -> viewModel.shareDeliveryNotePdfOnWhatsApp(orderId, dn) },
                                onCollectInstallment = { amount, gateway, ref, settledNow ->
                                    viewModel.collectInstallmentPayment(
                                        orderLocalId = orderId,
                                        amount = amount,
                                        gateway = gateway,
                                        referenceNo = ref,
                                        markSettledNow = settledNow
                                    )
                                },
                                onConfirmAwaitingTx = { txId, ref ->
                                    viewModel.confirmAwaitingPayment(orderId, txId, ref)
                                },
                                onOpenCheckoutUrl = { url ->
                                    if (ErpNextConfig.isValidHttpsUrl(url)) {
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                            context.startActivity(intent)
                                        }
                                    }
                                }
                            )
                        }
                    }
                    }
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = PureWhite,
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = StatusCancelledCrimson
                )
            },
            title = {
                Text(
                    text = "Log Out of Frappe?",
                    color = PrimarySlateInk
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val accountLabel = authState.session?.let { "${it.displayName} (${it.userId})" } ?: "current user"
                    Text(
                        text = "You are signed in as $accountLabel. Logging out ends your Frappe session and clears cached orders on this device so another user can sign in cleanly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryCharcoalInk
                    )
                    if (queuedCount > 0) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = StatusPendingBg
                        ) {
                            Text(
                                text = "Warning: You have $queuedCount unsynced offline order(s) that have not been pushed to ERPNext yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusPendingAmber,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logoutFromFrappe()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusCancelledCrimson,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier.testTag("confirm_logout_button")
                ) {
                    Text(stringResource(R.string.logout_button))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier.testTag("cancel_logout_button")
                ) {
                    Text("Cancel", color = SecondaryCharcoalInk)
                }
            }
        )
    }
}

@Composable
private fun OfflineStatusBanner(
    queuedCount: Int
) {
    Surface(
        color = StatusPendingBg,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offline_status_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WifiOff,
                contentDescription = "No internet connection",
                tint = StatusPendingAmber
            )
            Text(
                text = if (queuedCount > 0) {
                    "Offline — showing cached data. $queuedCount queued order(s) will auto-sync when online."
                } else {
                    "No internet connection — showing cached data. New orders queue locally and auto-sync online."
                },
                style = MaterialTheme.typography.labelSmall,
                color = StatusPendingAmber,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NavTabIcon(
    dest: TopLevelDestination,
    selected: Boolean,
    queuedCount: Int
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest.route == AppRoutes.SYNC && queuedCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text("$queuedCount") }
            }
        ) {
            Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
    }
}

private suspend fun openSafeHttpsCheckout(
    context: Context,
    url: String,
    snackbarHostState: SnackbarHostState
) {
    if (!ErpNextConfig.isValidHttpsUrl(url)) {
        snackbarHostState.showSnackbar("Blocked invalid non-HTTPS checkout link.")
        return
    }
    val launched = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }.isSuccess
    if (!launched) {
        snackbarHostState.showSnackbar("Unable to open secure payment checkout browser.")
    }
}
