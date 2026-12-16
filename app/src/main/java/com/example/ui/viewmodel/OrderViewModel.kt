package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.CatalogItemEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.DeliveryNoteEntity
import com.example.data.local.DeliveryOption
import com.example.data.local.DiscountType
import com.example.data.local.OrderWithDetails
import com.example.data.local.PaymentGateway
import com.example.data.local.PaymentStatus
import com.example.data.local.ProjectEntity
import com.example.data.local.SyncLogEntity
import com.example.data.local.SyncStatus
import com.example.data.remote.ErpAddressDto
import com.example.data.remote.ErpDeliveryNoteDto
import com.example.data.remote.ErpNextClientFactory
import com.example.data.remote.ErpNextConfig
import com.example.data.remote.ErpSalesInvoiceDto
import com.example.data.remote.ErpWarehouseDto
import com.example.data.remote.FrappeSessionManager
import com.example.data.remote.FrappeUserSession
import com.example.data.remote.PostalLookupService
import com.example.data.repository.CustomerSearchCandidate
import com.example.data.repository.DraftLineItem
import com.example.data.repository.OrderBookingDraft
import com.example.data.repository.OrderRepository
import com.example.data.repository.PaymentPlanType
import com.example.util.Formatters
import com.example.util.NetworkMonitor
import com.example.util.PdfShareHelper
import com.example.util.SessionExpiredException
import com.example.util.UpiQrHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class OrderFilter(val label: String) {
    ALL("All"),
    PENDING_DELIVERY("Pending Delivery"),
    PART_PAID("Part Paid"),
    AWAITING("Awaiting Pay"),
    PAID("Fully Paid"),
    UNPAID("Unpaid"),
    QUEUED("Sync Queue")
}

data class BookingWizardState(
    val step: Int = 0, // 0=Customer Search, 1=Address & Delivery, 2=Items, 3=Confirm & Pay
    val countryCode: String = "+91",
    val lookupQuery: String = "",
    val phoneInput: String = "",
    val isLookingUpPhone: Boolean = false,
    val phoneLookupMessage: String? = null,
    val searchCandidates: List<CustomerSearchCandidate> = emptyList(),
    val customerName: String = "",
    val customerEmail: String = "",
    val erpCustomerName: String? = null,
    val erpAddressName: String? = null,
    val matchedContactName: String? = null,
    val savedAddresses: List<ErpAddressDto> = emptyList(),
    val pastOrders: List<OrderWithDetails> = emptyList(),
    val addressLine1: String = "",
    val addressLine2: String = "",
    val city: String = "",
    val state: String = "",
    val postalCode: String = "",
    val isLookingUpPincode: Boolean = false,
    val pincodeLookupStatus: String? = null,
    val country: String = "India",
    val deliveryOption: DeliveryOption = DeliveryOption.STANDARD_COURIER,
    val deliveryDate: String = Formatters.defaultDeliveryIsoDate(DeliveryOption.STANDARD_COURIER.defaultLeadDays),
    val project: String? = null,
    val notes: String = "",
    val catalogSearch: String = "",
    val selectedItems: List<DraftLineItem> = emptyList(),
    val discountType: DiscountType = DiscountType.PERCENTAGE,
    val discountInput: String = "",
    val taxRatePercent: Double = 0.0,
    val currency: String = "INR",
    val paymentPlan: PaymentPlanType = PaymentPlanType.PART_PAYMENT,
    val partPaymentInput: String = "",
    val selectedGateway: PaymentGateway = PaymentGateway.RAZORPAY,
    val gatewayReferenceInput: String = "",
    val markSettledNow: Boolean = false,
    val isSubmitting: Boolean = false,
    val validationError: String? = null
) {
    val subtotal: Double
        get() = Formatters.roundMoney(selectedItems.sumOf { it.amount })

    val parsedDiscountValue: Double
        get() = (discountInput.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)

    val discountAmount: Double
        get() = when (discountType) {
            DiscountType.PERCENTAGE -> Formatters.roundMoney(
                subtotal * (parsedDiscountValue.coerceIn(0.0, 100.0) / 100.0)
            )
            DiscountType.AMOUNT -> Formatters.roundMoney(
                parsedDiscountValue.coerceIn(0.0, subtotal)
            )
        }

    val effectiveDiscountPercent: Double
        get() = when (discountType) {
            DiscountType.PERCENTAGE -> Formatters.roundMoney(parsedDiscountValue.coerceIn(0.0, 100.0))
            DiscountType.AMOUNT -> if (subtotal > 0.0) {
                Formatters.roundMoney((discountAmount / subtotal) * 100.0)
            } else {
                0.0
            }
        }

    val netSubtotal: Double
        get() = Formatters.roundMoney((subtotal - discountAmount).coerceAtLeast(0.0))

    val taxAmount: Double
        get() = Formatters.roundMoney(netSubtotal * (taxRatePercent / 100.0))

    val grandTotal: Double
        get() = Formatters.roundMoney(netSubtotal + taxAmount)

    val effectivePayNowAmount: Double
        get() = when (paymentPlan) {
            PaymentPlanType.FULL -> grandTotal
            PaymentPlanType.PAY_LATER -> 0.0
            PaymentPlanType.PART_PAYMENT -> Formatters.roundMoney(
                (partPaymentInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, grandTotal)
            )
        }

    val remainingBalanceAfterPayNow: Double
        get() = Formatters.roundMoney((grandTotal - effectivePayNowAmount).coerceAtLeast(0.0))
}

data class SyncPanelState(
    val isConfigured: Boolean = ErpNextConfig.isConfigured,
    val displayHost: String = ErpNextConfig.displayHost,
    val companyName: String = ErpNextConfig.company,
    val isTestingConnection: Boolean = false,
    val isSyncingNow: Boolean = false,
    val connectedUser: String? = null,
    val statusMessage: String? = null,
    val isLastActionError: Boolean = false
)

data class DocTypeDirectoryState<T>(
    val items: List<T> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val hasLoadedOnce: Boolean = false
)

data class WarehouseSelectionState(
    val warehouses: List<ErpWarehouseDto> = emptyList(),
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

data class UpiSettingsState(
    val vpa: String = "",
    val payeeName: String = ""
) {
    val isConfigured: Boolean
        get() = UpiQrHelper.isValidVpa(vpa)

    val effectivePayeeName: String
        get() = UpiQrHelper.sanitizePayeeName(payeeName)
}

data class ProjectListState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class AuthUiState(
    val session: FrappeUserSession? = null,
    val siteUrlInput: String = "",
    val usernameInput: String = "",
    val passwordInput: String = "",
    val isLoggingIn: Boolean = false,
    val isLoggingOut: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
) {
    val isAuthenticated: Boolean
        get() = session != null
}

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data class OpenCheckoutUrl(val url: String) : UiEvent
    data class OrderBooked(val orderLocalId: Long) : UiEvent
    data object NavigateToBooking : UiEvent
    data class SharePdfOnWhatsApp(
        val pdfFile: File,
        val caption: String,
        val customerPhone: String?
    ) : UiEvent
}

class OrderViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager: FrappeSessionManager = FrappeSessionManager(application)

    private val networkMonitor: NetworkMonitor by lazy {
        NetworkMonitor(application)
    }

    val isOnline: StateFlow<Boolean>
        get() = networkMonitor.isOnline

    private val repository: OrderRepository by lazy {
        val db = AppDatabase.getInstance(application)
        val api = ErpNextClientFactory.createService()
        OrderRepository(
            dao = db.orderDao(),
            api = api,
            sessionManager = sessionManager,
            isOnline = { networkMonitor.isCurrentlyOnline() }
        )
    }

    private val prefs by lazy {
        application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val postalLookupService: PostalLookupService by lazy {
        PostalLookupService(isOnline = { networkMonitor.isCurrentlyOnline() })
    }
    private var pincodeLookupJob: Job? = null

    private val _authState = MutableStateFlow(
        AuthUiState(
            session = sessionManager.session.value,
            siteUrlInput = sessionManager.getLastSiteUrl(),
            usernameInput = sessionManager.session.value?.userId.orEmpty()
        )
    )
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _selectedFilter = MutableStateFlow(OrderFilter.ALL)
    val selectedFilter: StateFlow<OrderFilter> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedEventProjects = MutableStateFlow<Set<String>>(loadSavedEventProjects())
    val selectedEventProjects: StateFlow<Set<String>> = _selectedEventProjects.asStateFlow()

    private val _projectListState = MutableStateFlow(ProjectListState())
    val projectListState: StateFlow<ProjectListState> = _projectListState.asStateFlow()

    private val _wizard = MutableStateFlow(
        BookingWizardState(project = _selectedEventProjects.value.lastOrNull())
    )
    val wizard: StateFlow<BookingWizardState> = _wizard.asStateFlow()

    private val _syncPanel = MutableStateFlow(
        SyncPanelState(
            isConfigured = ErpNextConfig.isConfigured,
            displayHost = ErpNextConfig.displayHost,
            companyName = ErpNextConfig.company,
            connectedUser = sessionManager.session.value?.userId
        )
    )
    val syncPanel: StateFlow<SyncPanelState> = _syncPanel.asStateFlow()

    private val _remoteOrderTotalCount = MutableStateFlow<Int?>(null)
    val remoteOrderTotalCount: StateFlow<Int?> = _remoteOrderTotalCount.asStateFlow()

    private val _isRefreshingOrder = MutableStateFlow(false)
    val isRefreshingOrder: StateFlow<Boolean> = _isRefreshingOrder.asStateFlow()

    private val _warehouseState = MutableStateFlow(WarehouseSelectionState())
    val warehouseState: StateFlow<WarehouseSelectionState> = _warehouseState.asStateFlow()

    private val _upiSettings = MutableStateFlow(loadSavedUpiSettings())
    val upiSettings: StateFlow<UpiSettingsState> = _upiSettings.asStateFlow()

    private val _isPreparingSharePdf = MutableStateFlow(false)
    val isPreparingSharePdf: StateFlow<Boolean> = _isPreparingSharePdf.asStateFlow()

    private val _salesInvoicesState = MutableStateFlow(DocTypeDirectoryState<ErpSalesInvoiceDto>())
    val salesInvoicesState: StateFlow<DocTypeDirectoryState<ErpSalesInvoiceDto>> = _salesInvoicesState.asStateFlow()

    private val _deliveryNotesState = MutableStateFlow(DocTypeDirectoryState<ErpDeliveryNoteDto>())
    val deliveryNotesState: StateFlow<DocTypeDirectoryState<ErpDeliveryNoteDto>> = _deliveryNotesState.asStateFlow()

    private val _customersState = MutableStateFlow(DocTypeDirectoryState<CustomerSearchCandidate>())
    val customersState: StateFlow<DocTypeDirectoryState<CustomerSearchCandidate>> = _customersState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val allOrders: StateFlow<List<OrderWithDetails>> = repository.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val projects: StateFlow<List<ProjectEntity>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val eventFilteredOrders: StateFlow<List<OrderWithDetails>> = combine(
        allOrders,
        projects,
        selectedEventProjects
    ) { orders, projectList, selectedEvents ->
        if (selectedEvents.isEmpty()) {
            orders
        } else {
            val allowedTokens = buildSet {
                selectedEvents.forEach { id ->
                    add(id.trim().lowercase())
                    projectList.firstOrNull { it.name.equals(id, ignoreCase = true) }?.let { proj ->
                        if (proj.projectName.isNotBlank()) add(proj.projectName.trim().lowercase())
                    }
                }
            }
            orders.filter { item ->
                val proj = item.order.project?.trim()?.lowercase()
                !proj.isNullOrBlank() && proj in allowedTokens
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredOrders: StateFlow<List<OrderWithDetails>> = combine(
        eventFilteredOrders,
        projects,
        selectedFilter,
        searchQuery
    ) { orders, projectList, filter, query ->
        val projectDisplayById = projectList.associate { it.name to it.displayLabel.lowercase() }
        val trimmed = query.trim().lowercase()
        val queryDigits = Formatters.digitsOnly(trimmed)
        orders.filter { item ->
            val matchesFilter = when (filter) {
                OrderFilter.ALL -> true
                OrderFilter.PENDING_DELIVERY -> item.order.isPendingDelivery
                OrderFilter.PART_PAID -> item.order.paymentStatus == PaymentStatus.PARTIALLY_PAID.name
                OrderFilter.AWAITING -> item.order.paymentStatus == PaymentStatus.AWAITING_GATEWAY.name
                OrderFilter.PAID -> item.order.paymentStatus == PaymentStatus.PAID.name
                OrderFilter.UNPAID -> item.order.paymentStatus == PaymentStatus.UNPAID.name
                OrderFilter.QUEUED -> item.order.syncStatus != SyncStatus.SYNCED.name
            }
            val phoneDigits = Formatters.digitsOnly(item.order.customerPhone)
            val matchesDigits = queryDigits.length >= 3 && phoneDigits.contains(queryDigits)
            val projectId = item.order.project.orEmpty()
            val projectDisplay = projectDisplayById[projectId].orEmpty()
            val matchesQuery = trimmed.isEmpty() ||
                matchesDigits ||
                item.order.displayOrderCode.lowercase().contains(trimmed) ||
                item.order.customerName.lowercase().contains(trimmed) ||
                (item.order.erpCustomerName?.lowercase()?.contains(trimmed) == true) ||
                item.order.customerPhone.lowercase().contains(trimmed) ||
                item.order.city.lowercase().contains(trimmed) ||
                projectId.lowercase().contains(trimmed) ||
                projectDisplay.contains(trimmed) ||
                item.invoices.any { it.erpInvoiceName.lowercase().contains(trimmed) } ||
                item.deliveryNotes.any { it.erpDeliveryNoteName.lowercase().contains(trimmed) }
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val catalogItems: StateFlow<List<CatalogItemEntity>> = repository.catalogItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val syncLogs: StateFlow<List<SyncLogEntity>> = repository.syncLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentCustomers: StateFlow<List<CustomerEntity>> = repository.recentCustomers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var realTimePollerJob: Job? = null
    private var projectOrderSyncJob: Job? = null
    private var activeSyncProjectFilters: Set<String>? = null

    init {
        if (_authState.value.isAuthenticated && networkMonitor.isCurrentlyOnline()) {
            verifySessionAndBootstrap()
        }
        observeReconnectForAutoSync()
    }

    private fun verifySessionAndBootstrap() {
        viewModelScope.launch {
            val verifyRes = repository.verifyActiveSession()
            val err = verifyRes.exceptionOrNull()
            if (err is SessionExpiredException) {
                logoutFromFrappe(reasonMessage = err.message ?: "Your Frappe session expired. Please sign in again.")
                return@launch
            }
            verifyRes.onSuccess { user ->
                _syncPanel.update {
                    it.copy(
                        isConfigured = ErpNextConfig.isConfigured,
                        displayHost = ErpNextConfig.displayHost,
                        companyName = ErpNextConfig.company,
                        connectedUser = user
                    )
                }
            }
            refreshProjects(silent = true)
            pullHistoricalSalesOrders(
                projectFilters = _selectedEventProjects.value,
                silent = true
            )
        }
    }

    private fun observeReconnectForAutoSync() {
        viewModelScope.launch {
            var previouslyOnline = networkMonitor.isOnline.value
            networkMonitor.isOnline.collect { online ->
                if (online && !previouslyOnline && _authState.value.isAuthenticated && ErpNextConfig.isConfigured) {
                    val hasQueued = allOrders.value.any { it.order.syncStatus != SyncStatus.SYNCED.name }
                    refreshProjects(silent = true)
                    if (hasQueued) {
                        _events.emit(UiEvent.ShowMessage("Back online — syncing queued orders to ERPNext…"))
                        runFullSync(silent = false)
                    } else {
                        pullHistoricalSalesOrders(
                            projectFilters = _selectedEventProjects.value,
                            silent = true
                        )
                    }
                }
                previouslyOnline = online
            }
        }
    }

    // --- Frappe Authentication (Multi-User Login / Logout) ---

    fun updateLoginSiteUrl(url: String) {
        _authState.update { it.copy(siteUrlInput = url, errorMessage = null, infoMessage = null) }
    }

    fun updateLoginUsername(username: String) {
        _authState.update { it.copy(usernameInput = username, errorMessage = null, infoMessage = null) }
    }

    fun updateLoginPassword(password: String) {
        _authState.update { it.copy(passwordInput = password, errorMessage = null, infoMessage = null) }
    }

    fun loginWithFrappe() {
        val current = _authState.value
        if (current.isLoggingIn) return
        viewModelScope.launch {
            _authState.update { it.copy(isLoggingIn = true, errorMessage = null, infoMessage = null) }
            val result = repository.loginWithFrappe(
                rawSiteUrl = current.siteUrlInput,
                rawUsername = current.usernameInput,
                password = current.passwordInput
            )
            result.onSuccess { newSession ->
                _authState.update {
                    it.copy(
                        session = newSession,
                        siteUrlInput = newSession.siteUrl,
                        usernameInput = newSession.userId,
                        passwordInput = "", // Clear password from memory immediately
                        isLoggingIn = false,
                        errorMessage = null,
                        infoMessage = null
                    )
                }
                _syncPanel.update {
                    SyncPanelState(
                        isConfigured = ErpNextConfig.isConfigured,
                        displayHost = ErpNextConfig.displayHost,
                        companyName = ErpNextConfig.company,
                        connectedUser = newSession.userId,
                        statusMessage = "Signed in as ${newSession.displayName}",
                        isLastActionError = false
                    )
                }
                // Bootstrap events, Sales Orders, and Item Master for the signed-in user
                refreshProjects(silent = true)
                pullHistoricalSalesOrders(
                    projectFilters = _selectedEventProjects.value,
                    silent = true,
                    force = true
                )
                viewModelScope.launch {
                    runCatching { repository.syncCatalogItems() }
                }
                _events.emit(UiEvent.ShowMessage("Welcome, ${newSession.displayName}!"))
            }.onFailure { err ->
                _authState.update {
                    it.copy(
                        isLoggingIn = false,
                        errorMessage = err.message ?: "Unable to sign in with Frappe."
                    )
                }
            }
        }
    }

    fun logoutFromFrappe(reasonMessage: String? = null) {
        if (_authState.value.isLoggingOut) return
        viewModelScope.launch {
            _authState.update { it.copy(isLoggingOut = true) }
            stopRealTimeTracking()
            projectOrderSyncJob?.cancel()
            activeSyncProjectFilters = null
            pincodeLookupJob?.cancel()

            repository.logoutFromFrappe()

            // Clear user-specific UI state and filter preferences for clean multi-user switching
            persistSelectedEvents(emptySet())
            _selectedEventProjects.value = emptySet()
            _selectedFilter.value = OrderFilter.ALL
            _searchQuery.value = ""
            _remoteOrderTotalCount.value = null
            _wizard.value = BookingWizardState(project = null)
            _projectListState.value = ProjectListState()
            _warehouseState.value = WarehouseSelectionState()
            _salesInvoicesState.value = DocTypeDirectoryState()
            _deliveryNotesState.value = DocTypeDirectoryState()
            _customersState.value = DocTypeDirectoryState()
            _syncPanel.value = SyncPanelState(
                isConfigured = ErpNextConfig.isConfigured,
                displayHost = ErpNextConfig.displayHost,
                companyName = ErpNextConfig.company,
                connectedUser = null
            )

            _authState.value = AuthUiState(
                session = null,
                siteUrlInput = sessionManager.getLastSiteUrl(),
                usernameInput = "",
                passwordInput = "",
                isLoggingIn = false,
                isLoggingOut = false,
                errorMessage = null,
                infoMessage = reasonMessage ?: "Signed out of Frappe ERPNext."
            )
        }
    }

    private fun loadSavedEventProjects(): Set<String> {
        val savedSet = prefs.getStringSet(KEY_SELECTED_EVENT_PROJECTS, null)
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.toCollection(LinkedHashSet())
        if (savedSet != null) return savedSet
        val legacySingle = prefs.getString(KEY_ACTIVE_EVENT_PROJECT, null)?.trim()?.takeIf { it.isNotBlank() }
        return if (legacySingle != null) linkedSetOf(legacySingle) else emptySet()
    }

    private fun persistSelectedEvents(selected: Set<String>) {
        prefs.edit().apply {
            if (selected.isEmpty()) {
                remove(KEY_SELECTED_EVENT_PROJECTS)
                remove(KEY_ACTIVE_EVENT_PROJECT)
            } else {
                putStringSet(KEY_SELECTED_EVENT_PROJECTS, LinkedHashSet(selected))
                putString(KEY_ACTIVE_EVENT_PROJECT, selected.last())
            }
        }.apply()
    }

    fun refreshProjects(silent: Boolean = false) {
        viewModelScope.launch {
            _projectListState.update { it.copy(isLoading = true, errorMessage = null) }
            val res = repository.syncProjects()
            res.onSuccess { list ->
                _projectListState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = if (list.isEmpty()) "No projects found in ERPNext." else null
                    )
                }
                if (!silent) {
                    _events.emit(UiEvent.ShowMessage("Loaded ${list.size} event project(s) from ERPNext."))
                }
            }.onFailure { err ->
                val msg = err.message ?: "Unable to load ERPNext Projects."
                _projectListState.update { it.copy(isLoading = false, errorMessage = msg) }
                if (!silent) {
                    _events.emit(UiEvent.ShowMessage(msg))
                }
            }
        }
    }

    fun applyEventProjectFilter(selectedProjects: Set<String>) {
        val cleaned = selectedProjects
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toCollection(LinkedHashSet())
        _selectedEventProjects.value = cleaned
        _remoteOrderTotalCount.value = null
        persistSelectedEvents(cleaned)
        // Pre-fill active booking wizard project when an event filter is chosen
        _wizard.update { it.copy(project = cleaned.lastOrNull(), validationError = null) }

        // Sync Sales Orders for the selected project(s) from ERPNext by default when online
        if (ErpNextConfig.isConfigured) {
            if (networkMonitor.isCurrentlyOnline()) {
                pullHistoricalSalesOrders(projectFilters = cleaned, silent = false, force = true)
            } else {
                viewModelScope.launch {
                    _events.emit(UiEvent.ShowMessage("Offline — showing cached Sales Orders for selected event(s)."))
                }
            }
        }
    }

    fun selectAllEvents() {
        applyEventProjectFilter(emptySet())
    }

    fun selectBookingProject(projectName: String?) {
        val cleaned = projectName?.trim()?.ifBlank { null }
        _wizard.update { it.copy(project = cleaned, validationError = null) }
    }

    fun observeOrder(localId: Long): StateFlow<OrderWithDetails?> =
        repository.observeOrder(localId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun pullHistoricalSalesOrders(
        projectFilters: Set<String> = _selectedEventProjects.value,
        silent: Boolean = false,
        force: Boolean = false
    ) {
        val normalizedFilters = projectFilters.toSet()
        if (!force && projectOrderSyncJob?.isActive == true && activeSyncProjectFilters == normalizedFilters) {
            return
        }
        projectOrderSyncJob?.cancel()
        activeSyncProjectFilters = normalizedFilters
        projectOrderSyncJob = viewModelScope.launch {
            _syncPanel.update { it.copy(isSyncingNow = true) }
            try {
                val res = repository.pullSalesOrdersFromErpNext(projectFilters = normalizedFilters)
                res.onSuccess { pull ->
                    val count = pull.syncedCount
                    if (_selectedEventProjects.value == normalizedFilters) {
                        _remoteOrderTotalCount.value = pull.serverTotalCount
                    }
                    val totalNote = pull.serverTotalCount?.takeIf { it > count }?.let { " of $it" }.orEmpty()
                    val msg = when (normalizedFilters.size) {
                        0 -> "Synced $count$totalNote Sales Order(s) across all events."
                        1 -> "Synced $count$totalNote Sales Order(s) for ${normalizedFilters.first()}."
                        else -> "Synced $count$totalNote Sales Order(s) across ${normalizedFilters.size} selected projects."
                    }
                    _syncPanel.update {
                        it.copy(
                            isSyncingNow = false,
                            statusMessage = msg,
                            isLastActionError = false
                        )
                    }
                    if (!silent) {
                        _events.emit(UiEvent.ShowMessage(msg))
                    }
                }.onFailure { err ->
                    val msg = err.message ?: "Unable to fetch ERPNext Sales Orders."
                    _syncPanel.update {
                        it.copy(
                            isSyncingNow = false,
                            statusMessage = if (silent) it.statusMessage else msg,
                            isLastActionError = !silent
                        )
                    }
                    if (!silent) {
                        _events.emit(UiEvent.ShowMessage(msg))
                    }
                }
            } finally {
                if (activeSyncProjectFilters == normalizedFilters) {
                    activeSyncProjectFilters = null
                }
            }
        }
    }

    fun setOrderFilter(filter: OrderFilter) {
        _selectedFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- Booking Wizard Actions ---

    fun resetWizard() {
        _wizard.value = BookingWizardState(project = _selectedEventProjects.value.lastOrNull())
    }

    fun updateCountryCode(code: String) {
        _wizard.update { it.copy(countryCode = code, validationError = null) }
    }

    fun updateLookupQuery(query: String) {
        _wizard.update {
            it.copy(
                lookupQuery = query,
                validationError = null
            )
        }
    }

    fun updatePhoneInput(phone: String) {
        _wizard.update { it.copy(phoneInput = phone, validationError = null) }
    }

    fun selectRecentCustomer(customer: CustomerEntity) {
        _wizard.update {
            it.copy(
                lookupQuery = customer.fullName.ifBlank { customer.phoneNumber },
                phoneInput = customer.phoneNumber,
                customerName = customer.fullName,
                customerEmail = customer.email.orEmpty(),
                erpCustomerName = customer.erpCustomerName,
                erpAddressName = customer.erpAddressName,
                addressLine1 = customer.addressLine1,
                addressLine2 = customer.addressLine2,
                city = customer.city,
                state = customer.state,
                postalCode = customer.postalCode,
                country = customer.country.ifBlank { "India" },
                phoneLookupMessage = "Selected saved customer: ${customer.fullName}",
                searchCandidates = emptyList(),
                validationError = null
            )
        }
    }

    fun lookupPhoneAndProceed() {
        val state = _wizard.value
        val rawQuery = state.lookupQuery.trim()
        if (rawQuery.length < 2) {
            _wizard.update {
                it.copy(validationError = "Enter a phone number, mobile number, or customer name (at least 2 characters).")
            }
            return
        }
        val isPhone = Formatters.isLikelyPhoneQuery(rawQuery)
        if (isPhone && !Formatters.isValidPhoneDigits(rawQuery)) {
            _wizard.update {
                it.copy(validationError = "Enter a valid phone/mobile number (7 to 15 digits) or type a customer name.")
            }
            return
        }

        viewModelScope.launch {
            _wizard.update {
                it.copy(
                    isLookingUpPhone = true,
                    validationError = null,
                    searchCandidates = emptyList()
                )
            }
            val result = repository.lookupCustomerByQuery(rawQuery, state.countryCode)
            if (result.candidates.isNotEmpty() && result.customer == null) {
                _wizard.update { current ->
                    current.copy(
                        isLookingUpPhone = false,
                        phoneLookupMessage = result.message,
                        searchCandidates = result.candidates
                    )
                }
                return@launch
            }

            val customer = result.customer
            val resolvedPhone = result.normalizedPhone.ifBlank {
                if (isPhone) Formatters.sanitizePhone(state.countryCode, rawQuery) else state.phoneInput
            }
            val resolvedName = customer?.fullName?.ifBlank { null }
                ?: if (!isPhone && state.customerName.isBlank()) rawQuery else state.customerName

            _wizard.update { current ->
                current.copy(
                    phoneInput = resolvedPhone,
                    isLookingUpPhone = false,
                    phoneLookupMessage = result.message,
                    searchCandidates = emptyList(),
                    customerName = resolvedName,
                    customerEmail = customer?.email ?: current.customerEmail,
                    erpCustomerName = customer?.erpCustomerName,
                    erpAddressName = customer?.erpAddressName,
                    matchedContactName = result.matchedContactName,
                    savedAddresses = result.erpAddresses,
                    pastOrders = result.pastOrders,
                    addressLine1 = customer?.addressLine1?.ifBlank { current.addressLine1 } ?: current.addressLine1,
                    addressLine2 = customer?.addressLine2?.ifBlank { current.addressLine2 } ?: current.addressLine2,
                    city = customer?.city?.ifBlank { current.city } ?: current.city,
                    state = customer?.state?.ifBlank { current.state } ?: current.state,
                    postalCode = customer?.postalCode?.ifBlank { current.postalCode } ?: current.postalCode,
                    country = customer?.country?.ifBlank { current.country } ?: current.country,
                    step = 1
                )
            }
        }
    }

    fun selectSearchCandidate(candidate: CustomerSearchCandidate) {
        viewModelScope.launch {
            _wizard.update { it.copy(isLookingUpPhone = true, validationError = null) }
            val result = repository.hydrateCustomerCandidate(candidate)
            val customer = result.customer
            _wizard.update { current ->
                current.copy(
                    lookupQuery = candidate.fullName,
                    phoneInput = result.normalizedPhone.ifBlank { candidate.mobileNumber.ifBlank { candidate.phoneNumber } },
                    isLookingUpPhone = false,
                    phoneLookupMessage = result.message,
                    searchCandidates = emptyList(),
                    customerName = customer?.fullName ?: candidate.fullName,
                    customerEmail = customer?.email ?: candidate.email.orEmpty(),
                    erpCustomerName = customer?.erpCustomerName ?: candidate.erpCustomerName,
                    erpAddressName = customer?.erpAddressName ?: candidate.primaryAddressName,
                    matchedContactName = result.matchedContactName ?: candidate.contactName,
                    savedAddresses = result.erpAddresses,
                    pastOrders = result.pastOrders,
                    addressLine1 = customer?.addressLine1?.ifBlank { candidate.addressSummary } ?: candidate.addressSummary,
                    addressLine2 = customer?.addressLine2.orEmpty(),
                    city = customer?.city.orEmpty(),
                    state = customer?.state.orEmpty(),
                    postalCode = customer?.postalCode.orEmpty(),
                    country = customer?.country?.ifBlank { "India" } ?: "India",
                    step = 1
                )
            }
        }
    }

    fun startOrderForCustomer(candidate: CustomerSearchCandidate) {
        _wizard.value = BookingWizardState(
            lookupQuery = candidate.fullName,
            phoneInput = candidate.mobileNumber.ifBlank { candidate.phoneNumber },
            customerName = candidate.fullName,
            customerEmail = candidate.email.orEmpty(),
            erpCustomerName = candidate.erpCustomerName,
            erpAddressName = candidate.primaryAddressName,
            project = _selectedEventProjects.value.lastOrNull(),
            isLookingUpPhone = true
        )
        viewModelScope.launch {
            _events.emit(UiEvent.NavigateToBooking)
            val result = repository.hydrateCustomerCandidate(candidate)
            val customer = result.customer
            _wizard.update { current ->
                current.copy(
                    phoneInput = result.normalizedPhone.ifBlank { current.phoneInput },
                    isLookingUpPhone = false,
                    phoneLookupMessage = result.message,
                    customerName = customer?.fullName ?: current.customerName,
                    customerEmail = customer?.email ?: current.customerEmail,
                    erpCustomerName = customer?.erpCustomerName ?: current.erpCustomerName,
                    erpAddressName = customer?.erpAddressName ?: current.erpAddressName,
                    matchedContactName = result.matchedContactName ?: candidate.contactName,
                    savedAddresses = result.erpAddresses,
                    pastOrders = result.pastOrders,
                    addressLine1 = customer?.addressLine1?.ifBlank { candidate.addressSummary } ?: candidate.addressSummary,
                    addressLine2 = customer?.addressLine2.orEmpty(),
                    city = customer?.city.orEmpty(),
                    state = customer?.state.orEmpty(),
                    postalCode = customer?.postalCode.orEmpty(),
                    country = customer?.country?.ifBlank { "India" } ?: "India",
                    step = 1
                )
            }
        }
    }

    fun applySavedAddress(address: ErpAddressDto) {
        _wizard.update {
            it.copy(
                erpAddressName = address.name,
                addressLine1 = address.addressLine1.orEmpty(),
                addressLine2 = address.addressLine2.orEmpty(),
                city = address.city.orEmpty(),
                state = address.state.orEmpty(),
                postalCode = address.pincode.orEmpty(),
                country = address.country?.ifBlank { "India" } ?: "India",
                pincodeLookupStatus = null,
                validationError = null
            )
        }
    }

    fun updateAddressFields(
        customerName: String? = null,
        customerEmail: String? = null,
        addressLine1: String? = null,
        addressLine2: String? = null,
        city: String? = null,
        state: String? = null,
        postalCode: String? = null,
        country: String? = null,
        deliveryDate: String? = null,
        notes: String? = null
    ) {
        _wizard.update { cur ->
            val addressChanged = addressLine1 != null || city != null || postalCode != null
            cur.copy(
                customerName = customerName ?: cur.customerName,
                customerEmail = customerEmail ?: cur.customerEmail,
                addressLine1 = addressLine1 ?: cur.addressLine1,
                addressLine2 = addressLine2 ?: cur.addressLine2,
                city = city ?: cur.city,
                state = state ?: cur.state,
                postalCode = postalCode ?: cur.postalCode,
                country = country ?: cur.country,
                deliveryDate = deliveryDate ?: cur.deliveryDate,
                notes = notes ?: cur.notes,
                erpAddressName = if (addressChanged) null else cur.erpAddressName,
                pincodeLookupStatus = if (postalCode != null) null else cur.pincodeLookupStatus,
                validationError = null
            )
        }

        if (postalCode != null) {
            val digits = postalCode.filter { it.isDigit() }
            pincodeLookupJob?.cancel()
            if (digits.length == 6) {
                triggerPincodeLookup(digits)
            } else {
                _wizard.update { it.copy(isLookingUpPincode = false) }
            }
        }
    }

    private fun triggerPincodeLookup(pincodeDigits: String) {
        pincodeLookupJob = viewModelScope.launch {
            _wizard.update { it.copy(isLookingUpPincode = true, pincodeLookupStatus = null) }
            val result = postalLookupService.lookupByPincode(pincodeDigits)
            result.onSuccess { info ->
                _wizard.update { cur ->
                    // Guard against stale response if user edited PIN code while request was in flight
                    if (cur.postalCode.filter { it.isDigit() } != pincodeDigits) {
                        cur.copy(isLookingUpPincode = false)
                    } else {
                        val filledSummary = listOf(info.city, info.state, info.country)
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                        cur.copy(
                            city = info.city.ifBlank { cur.city },
                            state = info.state.ifBlank { cur.state },
                            country = info.country.ifBlank { "India" },
                            isLookingUpPincode = false,
                            pincodeLookupStatus = "Auto-filled: $filledSummary"
                        )
                    }
                }
            }.onFailure { err ->
                _wizard.update { cur ->
                    if (cur.postalCode.filter { it.isDigit() } != pincodeDigits) {
                        cur.copy(isLookingUpPincode = false)
                    } else {
                        cur.copy(
                            isLookingUpPincode = false,
                            pincodeLookupStatus = err.message ?: "PIN code lookup unavailable; enter city & state manually."
                        )
                    }
                }
            }
        }
    }

    fun selectDeliveryOption(option: DeliveryOption) {
        _wizard.update {
            it.copy(
                deliveryOption = option,
                deliveryDate = Formatters.defaultDeliveryIsoDate(option.defaultLeadDays),
                validationError = null
            )
        }
    }

    fun goToStep(targetStep: Int) {
        val current = _wizard.value
        if (targetStep < current.step) {
            _wizard.update { it.copy(step = targetStep, validationError = null) }
            return
        }
        when (current.step) {
            0 -> lookupPhoneAndProceed()
            1 -> {
                if (current.customerName.trim().length < 2) {
                    _wizard.update { it.copy(validationError = "Customer name is required.") }
                    return
                }
                if (!Formatters.isValidPhoneDigits(current.phoneInput)) {
                    _wizard.update { it.copy(validationError = "Enter a valid phone or mobile number (7 to 15 digits).") }
                    return
                }
                if (current.addressLine1.trim().isBlank() || current.city.trim().isBlank()) {
                    _wizard.update { it.copy(validationError = "Street address and city are required.") }
                    return
                }
                _wizard.update { it.copy(step = 2, validationError = null) }
            }
            2 -> {
                if (current.selectedItems.isEmpty()) {
                    _wizard.update { it.copy(validationError = "Select at least one item from the Item Master before continuing.") }
                    return
                }
                val zeroRateItem = current.selectedItems.firstOrNull { it.rate <= 0.0 }
                if (zeroRateItem != null) {
                    _wizard.update {
                        it.copy(validationError = "Enter a valid rate (> ₹0) for ${zeroRateItem.itemName} before continuing.")
                    }
                    return
                }
                val defaultHalf = Formatters.roundMoney(current.grandTotal * 0.5)
                val partText = if (current.partPaymentInput.isBlank() && defaultHalf > 0.0) {
                    String.format(java.util.Locale.US, "%.2f", defaultHalf)
                } else {
                    val existingPart = current.partPaymentInput.toDoubleOrNull()
                    if (existingPart != null && existingPart >= current.grandTotal && defaultHalf > 0.0) {
                        String.format(java.util.Locale.US, "%.2f", defaultHalf)
                    } else {
                        current.partPaymentInput
                    }
                }
                _wizard.update {
                    it.copy(
                        step = 3,
                        partPaymentInput = partText,
                        validationError = null
                    )
                }
            }
        }
    }

    fun updateCatalogSearch(query: String) {
        _wizard.update { it.copy(catalogSearch = query) }
    }

    fun incrementCatalogItem(item: CatalogItemEntity) {
        _wizard.update { cur ->
            val existingIndex = cur.selectedItems.indexOfFirst { it.itemCode == item.itemCode }
            val updated = cur.selectedItems.toMutableList()
            if (existingIndex >= 0) {
                val existing = updated[existingIndex]
                updated[existingIndex] = existing.copy(quantity = existing.quantity + 1)
            } else {
                updated.add(
                    DraftLineItem(
                        itemCode = item.itemCode,
                        itemName = item.itemName,
                        uom = item.uom,
                        quantity = 1,
                        rate = item.rate
                    )
                )
            }
            cur.copy(selectedItems = updated, validationError = null)
        }
    }

    fun adjustItemQuantity(itemCode: String, delta: Int) {
        _wizard.update { cur ->
            val updated = cur.selectedItems.mapNotNull { item ->
                if (item.itemCode != itemCode) {
                    item
                } else {
                    val nextQty = item.quantity + delta
                    if (nextQty <= 0) null else item.copy(quantity = nextQty)
                }
            }
            cur.copy(selectedItems = updated, validationError = null)
        }
    }

    fun updateItemRate(itemCode: String, rawRateInput: String) {
        val sanitized = sanitizeDecimalInput(rawRateInput)
        val parsedRate = sanitized.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        _wizard.update { cur ->
            val updated = cur.selectedItems.map { item ->
                if (item.itemCode == itemCode) {
                    item.copy(
                        rate = Formatters.roundMoney(parsedRate),
                        rateInput = sanitized
                    )
                } else {
                    item
                }
            }
            cur.copy(selectedItems = updated, validationError = null)
        }
    }

    fun setDiscountType(type: DiscountType) {
        _wizard.update { cur ->
            if (cur.discountType == type) return@update cur
            val convertedInput = when (type) {
                DiscountType.PERCENTAGE -> {
                    val pct = cur.effectiveDiscountPercent
                    if (pct > 0.0) DraftLineItem.formatEditableNumber(pct) else ""
                }
                DiscountType.AMOUNT -> {
                    val amt = cur.discountAmount
                    if (amt > 0.0) DraftLineItem.formatEditableNumber(amt) else ""
                }
            }
            val next = cur.copy(
                discountType = type,
                discountInput = convertedInput,
                validationError = null
            )
            syncPartPaymentIfNeeded(next)
        }
    }

    fun selectDiscountPercent(percent: Double) {
        _wizard.update { cur ->
            val clamped = percent.coerceIn(0.0, 100.0)
            val next = cur.copy(
                discountType = DiscountType.PERCENTAGE,
                discountInput = if (clamped <= 0.0) "" else DraftLineItem.formatEditableNumber(clamped),
                validationError = null
            )
            syncPartPaymentIfNeeded(next)
        }
    }

    fun updateDiscountInput(rawInput: String) {
        val sanitized = sanitizeDecimalInput(rawInput)
        _wizard.update { cur ->
            val next = cur.copy(discountInput = sanitized, validationError = null)
            syncPartPaymentIfNeeded(next)
        }
    }

    private fun syncPartPaymentIfNeeded(state: BookingWizardState): BookingWizardState {
        if (state.step == 3 && state.paymentPlan == PaymentPlanType.PART_PAYMENT) {
            val currentPart = state.partPaymentInput.toDoubleOrNull() ?: 0.0
            if (currentPart <= 0.0 || currentPart >= state.grandTotal) {
                val half = Formatters.roundMoney(state.grandTotal * 0.5)
                return state.copy(
                    partPaymentInput = if (half > 0.0) String.format(java.util.Locale.US, "%.2f", half) else ""
                )
            }
        }
        return state
    }

    private fun sanitizeDecimalInput(raw: String): String {
        val sb = StringBuilder()
        var dotSeen = false
        for (ch in raw) {
            when {
                ch.isDigit() -> sb.append(ch)
                ch == '.' && !dotSeen -> {
                    dotSeen = true
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    fun setTaxRate(ratePercent: Double) {
        _wizard.update { cur ->
            val next = cur.copy(taxRatePercent = ratePercent)
            if (cur.paymentPlan == PaymentPlanType.PART_PAYMENT) {
                val half = Formatters.roundMoney(next.grandTotal * 0.5)
                next.copy(partPaymentInput = String.format(java.util.Locale.US, "%.2f", half))
            } else {
                next
            }
        }
    }

    fun setPaymentPlan(plan: PaymentPlanType) {
        _wizard.update { cur ->
            val nextPart = if (plan == PaymentPlanType.PART_PAYMENT && cur.partPaymentInput.isBlank()) {
                String.format(java.util.Locale.US, "%.2f", Formatters.roundMoney(cur.grandTotal * 0.5))
            } else {
                cur.partPaymentInput
            }
            cur.copy(
                paymentPlan = plan,
                partPaymentInput = nextPart,
                validationError = null
            )
        }
    }

    fun applyPartPaymentPercent(percent: Double) {
        _wizard.update { cur ->
            val amount = Formatters.roundMoney(cur.grandTotal * (percent / 100.0))
            cur.copy(
                paymentPlan = PaymentPlanType.PART_PAYMENT,
                partPaymentInput = String.format(java.util.Locale.US, "%.2f", amount),
                validationError = null
            )
        }
    }

    fun updatePartPaymentInput(value: String) {
        _wizard.update { it.copy(partPaymentInput = value, validationError = null) }
    }

    fun selectGateway(gateway: PaymentGateway) {
        _wizard.update {
            it.copy(
                selectedGateway = gateway,
                markSettledNow = gateway == PaymentGateway.UPI_INSTANT,
                validationError = null
            )
        }
    }

    fun updateGatewayReference(ref: String) {
        _wizard.update { it.copy(gatewayReferenceInput = ref) }
    }

    fun setMarkSettledNow(settled: Boolean) {
        _wizard.update { it.copy(markSettledNow = settled) }
    }

    fun submitSalesOrder() {
        val state = _wizard.value
        if (state.selectedItems.isEmpty()) {
            _wizard.update { it.copy(validationError = "Add at least one item before confirming.") }
            return
        }
        if (state.paymentPlan == PaymentPlanType.PART_PAYMENT) {
            val partAmt = state.partPaymentInput.toDoubleOrNull()
            if (partAmt == null || partAmt <= 0.0 || partAmt >= state.grandTotal) {
                _wizard.update {
                    it.copy(validationError = "Part payment must be greater than ₹0 and less than the order total.")
                }
                return
            }
        }

        viewModelScope.launch {
            _wizard.update { it.copy(isSubmitting = true, validationError = null) }
            val result = repository.bookSalesOrder(
                OrderBookingDraft(
                    customerPhone = Formatters.sanitizePhone(state.countryCode, state.phoneInput),
                    customerName = state.customerName,
                    customerEmail = state.customerEmail,
                    erpCustomerName = state.erpCustomerName,
                    erpAddressName = state.erpAddressName,
                    addressLine1 = state.addressLine1,
                    addressLine2 = state.addressLine2,
                    city = state.city,
                    state = state.state,
                    postalCode = state.postalCode,
                    country = state.country,
                    deliveryDate = state.deliveryDate,
                    deliveryOption = state.deliveryOption,
                    project = state.project,
                    notes = state.notes,
                    items = state.selectedItems,
                    discountType = state.discountType,
                    discountPercent = state.effectiveDiscountPercent,
                    discountAmount = state.discountAmount,
                    taxRatePercent = state.taxRatePercent,
                    currency = state.currency,
                    paymentPlan = state.paymentPlan,
                    paymentAmount = state.effectivePayNowAmount,
                    gateway = state.selectedGateway,
                    gatewayReference = state.gatewayReferenceInput,
                    markReferenceSettledNow = state.markSettledNow
                )
            )
            _wizard.update { BookingWizardState(project = _selectedEventProjects.value.lastOrNull()) }
            _events.emit(UiEvent.ShowMessage(result.message))
            if (!result.checkoutUrl.isNullOrBlank()) {
                _events.emit(UiEvent.OpenCheckoutUrl(result.checkoutUrl))
            }
            _events.emit(UiEvent.OrderBooked(result.orderLocalId))
        }
    }

    // --- Real-Time Payment Tracking & Follow-up Payments ---

    fun startRealTimeTracking(orderLocalId: Long) {
        realTimePollerJob?.cancel()
        realTimePollerJob = viewModelScope.launch {
            if (ErpNextConfig.isConfigured && networkMonitor.isCurrentlyOnline()) {
                refreshSingleOrderStatus(orderLocalId, silent = true)
            }
            while (isActive) {
                delay(12_000L)
                if (ErpNextConfig.isConfigured && networkMonitor.isCurrentlyOnline()) {
                    refreshSingleOrderStatus(orderLocalId, silent = true)
                }
            }
        }
    }

    fun stopRealTimeTracking() {
        realTimePollerJob?.cancel()
        realTimePollerJob = null
    }

    fun refreshSingleOrderStatus(orderLocalId: Long, silent: Boolean = false) {
        viewModelScope.launch {
            _isRefreshingOrder.value = true
            val res = repository.refreshOrderPaymentStatus(orderLocalId)
            _isRefreshingOrder.value = false
            if (!silent) {
                res.onSuccess { updated ->
                    _events.emit(
                        UiEvent.ShowMessage(
                            "Live status updated: ${PaymentStatus.valueOf(updated.paymentStatus).label}"
                        )
                    )
                }.onFailure { err ->
                    _events.emit(UiEvent.ShowMessage(err.message ?: "Unable to refresh status."))
                }
            }
        }
    }

    fun syncSingleOrder(orderLocalId: Long) {
        viewModelScope.launch {
            _isRefreshingOrder.value = true
            val res = repository.syncOrderToErpNext(orderLocalId)
            _isRefreshingOrder.value = false
            _events.emit(UiEvent.ShowMessage(res.message))
            if (!res.checkoutUrl.isNullOrBlank()) {
                _events.emit(UiEvent.OpenCheckoutUrl(res.checkoutUrl))
            }
        }
    }

    fun collectInstallmentPayment(
        orderLocalId: Long,
        amount: Double,
        gateway: PaymentGateway,
        referenceNo: String,
        markSettledNow: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.addInstallmentPayment(
                orderLocalId = orderLocalId,
                amount = amount,
                gateway = gateway,
                gatewayReference = referenceNo,
                markSettledNow = markSettledNow
            )
            _events.emit(UiEvent.ShowMessage(res.message))
            if (!res.checkoutUrl.isNullOrBlank()) {
                _events.emit(UiEvent.OpenCheckoutUrl(res.checkoutUrl))
            }
        }
    }

    fun confirmAwaitingPayment(orderLocalId: Long, txId: Long, referenceNo: String) {
        viewModelScope.launch {
            val res = repository.markTransactionCaptured(orderLocalId, txId, referenceNo)
            _events.emit(UiEvent.ShowMessage(res.message))
        }
    }

    // --- ERPNext Sync Panel Actions ---

    fun testErpConnection() {
        viewModelScope.launch {
            _syncPanel.update { it.copy(isTestingConnection = true, statusMessage = null) }
            val result = repository.testErpConnection()
            result.onSuccess { user ->
                _syncPanel.update {
                    it.copy(
                        isTestingConnection = false,
                        isConfigured = ErpNextConfig.isConfigured,
                        displayHost = ErpNextConfig.displayHost,
                        companyName = ErpNextConfig.company,
                        connectedUser = user,
                        statusMessage = "Connected to ${ErpNextConfig.displayHost} as $user",
                        isLastActionError = false
                    )
                }
            }.onFailure { err ->
                if (err is SessionExpiredException) {
                    logoutFromFrappe(err.message ?: "Your Frappe session expired. Please sign in again.")
                    return@onFailure
                }
                _syncPanel.update {
                    it.copy(
                        isTestingConnection = false,
                        statusMessage = err.message ?: "Connection failed.",
                        isLastActionError = true
                    )
                }
            }
        }
    }

    fun syncCatalogFromErpNext() {
        viewModelScope.launch {
            _syncPanel.update { it.copy(isSyncingNow = true, statusMessage = null) }
            val res = repository.syncCatalogItems()
            res.onSuccess { count ->
                _syncPanel.update {
                    it.copy(
                        isSyncingNow = false,
                        statusMessage = "Synced $count items from ERPNext Item Master.",
                        isLastActionError = false
                    )
                }
                _events.emit(UiEvent.ShowMessage("Synced $count catalog items from ERPNext."))
            }.onFailure { err ->
                val msg = err.message ?: "Catalog sync failed."
                _syncPanel.update {
                    it.copy(isSyncingNow = false, statusMessage = msg, isLastActionError = true)
                }
                _events.emit(UiEvent.ShowMessage(msg))
            }
        }
    }

    fun runFullSync(silent: Boolean = false) {
        viewModelScope.launch {
            val activeFilters = _selectedEventProjects.value
            _syncPanel.update { it.copy(isSyncingNow = true, statusMessage = null) }
            val batch = repository.syncAllPendingAndRefresh(
                projectFilters = activeFilters
            )
            if (batch.remoteOrderTotalCount != null && _selectedEventProjects.value == activeFilters) {
                _remoteOrderTotalCount.value = batch.remoteOrderTotalCount
            }
            val summary = if (batch.errors.isEmpty()) {
                "Loaded ${batch.pulledOrders} ERPNext orders, pushed ${batch.pushedOrders} new, refreshed ${batch.refreshedOrders} payments, ${batch.catalogCount} items."
            } else {
                batch.errors.first()
            }
            _syncPanel.update {
                it.copy(
                    isSyncingNow = false,
                    companyName = ErpNextConfig.company,
                    statusMessage = summary,
                    isLastActionError = batch.errors.isNotEmpty()
                )
            }
            if (!silent) {
                _events.emit(UiEvent.ShowMessage(summary))
            }
        }
    }

    fun clearSyncLogs() {
        viewModelScope.launch {
            repository.clearSyncLogs()
            _events.emit(UiEvent.ShowMessage("Sync activity log cleared."))
        }
    }

    // --- ERPNext DocType Directory Actions (Side Menu) ---

    fun updateSalesInvoiceSearch(query: String) {
        _salesInvoicesState.update { it.copy(searchQuery = query) }
    }

    fun loadSalesInvoices(query: String = _salesInvoicesState.value.searchQuery) {
        viewModelScope.launch {
            _salesInvoicesState.update { it.copy(isLoading = true, errorMessage = null, searchQuery = query) }
            val res = repository.fetchErpSalesInvoices(query)
            res.onSuccess { list ->
                _salesInvoicesState.update {
                    it.copy(items = list, isLoading = false, hasLoadedOnce = true, errorMessage = null)
                }
            }.onFailure { err ->
                _salesInvoicesState.update {
                    it.copy(isLoading = false, hasLoadedOnce = true, errorMessage = err.message ?: "Unable to load Sales Invoices.")
                }
            }
        }
    }

    fun updateDeliveryNoteSearch(query: String) {
        _deliveryNotesState.update { it.copy(searchQuery = query) }
    }

    fun loadDeliveryNotes(query: String = _deliveryNotesState.value.searchQuery) {
        viewModelScope.launch {
            _deliveryNotesState.update { it.copy(isLoading = true, errorMessage = null, searchQuery = query) }
            val res = repository.fetchErpDeliveryNotes(query)
            res.onSuccess { list ->
                _deliveryNotesState.update {
                    it.copy(items = list, isLoading = false, hasLoadedOnce = true, errorMessage = null)
                }
            }.onFailure { err ->
                _deliveryNotesState.update {
                    it.copy(isLoading = false, hasLoadedOnce = true, errorMessage = err.message ?: "Unable to load Delivery Notes.")
                }
            }
        }
    }

    fun updateCustomerDirectorySearch(query: String) {
        _customersState.update { it.copy(searchQuery = query) }
    }

    fun loadCustomers(query: String = _customersState.value.searchQuery) {
        viewModelScope.launch {
            _customersState.update { it.copy(isLoading = true, errorMessage = null, searchQuery = query) }
            val res = repository.fetchErpCustomers(query)
            res.onSuccess { list ->
                _customersState.update {
                    it.copy(items = list, isLoading = false, hasLoadedOnce = true, errorMessage = null)
                }
            }.onFailure { err ->
                _customersState.update {
                    it.copy(isLoading = false, hasLoadedOnce = true, errorMessage = err.message ?: "Unable to load Customers.")
                }
            }
        }
    }

    // --- Delivery Note Creation (Enabled Warehouses) & WhatsApp PDF Sharing ---

    fun loadEnabledWarehouses() {
        viewModelScope.launch {
            _warehouseState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.fetchEnabledWarehouses()
            result.onSuccess { list ->
                _warehouseState.update {
                    it.copy(
                        warehouses = list,
                        isLoading = false,
                        errorMessage = if (list.isEmpty()) "No enabled warehouses found in ERPNext." else null
                    )
                }
            }.onFailure { err ->
                _warehouseState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Unable to load enabled warehouses."
                    )
                }
            }
        }
    }

    fun deliverSalesOrder(
        orderLocalId: Long,
        sourceWarehouse: String,
        transporterName: String,
        lrNo: String,
        onDelivered: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _warehouseState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = repository.createDeliveryNoteForOrder(
                orderLocalId = orderLocalId,
                sourceWarehouse = sourceWarehouse,
                transporterName = transporterName,
                lrNo = lrNo
            )
            _warehouseState.update {
                it.copy(
                    isSubmitting = false,
                    errorMessage = if (result.success) null else result.message
                )
            }
            _events.emit(UiEvent.ShowMessage(result.message))
            if (result.success) {
                onDelivered()
            }
        }
    }

    fun shareSalesOrderPdfOnWhatsApp(orderLocalId: Long) {
        viewModelScope.launch {
            _isPreparingSharePdf.value = true
            try {
                val details = repository.getOrderWithDetails(orderLocalId)
                if (details == null) {
                    _events.emit(UiEvent.ShowMessage("Order details unavailable to export PDF."))
                    return@launch
                }
                val order = details.order
                val appContext = getApplication<Application>()
                val pdfFile = withContext(Dispatchers.IO) {
                    val remoteBytes = order.erpOrderName?.let { erpName ->
                        repository.downloadDocumentPdfBytes("Sales Order", erpName)
                    }
                    if (remoteBytes != null) {
                        PdfShareHelper.savePdfBytesToCache(
                            context = appContext,
                            fileNameBase = "SalesOrder_${order.displayOrderCode}",
                            pdfBytes = remoteBytes
                        )
                    } else {
                        PdfShareHelper.generateSalesOrderPdf(appContext, details)
                    }
                }
                val caption = "Sales Order ${order.displayOrderCode} for ${order.customerName} · Total: ${Formatters.formatCurrency(order.grandTotal, order.currency)}"
                _events.emit(
                    UiEvent.SharePdfOnWhatsApp(
                        pdfFile = pdfFile,
                        caption = caption,
                        customerPhone = order.customerPhone
                    )
                )
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Unable to prepare Sales Order PDF."))
            } finally {
                _isPreparingSharePdf.value = false
            }
        }
    }

    fun shareDeliveryNotePdfOnWhatsApp(orderLocalId: Long, note: DeliveryNoteEntity) {
        viewModelScope.launch {
            _isPreparingSharePdf.value = true
            try {
                val details = repository.getOrderWithDetails(orderLocalId)
                val appContext = getApplication<Application>()
                val pdfFile = withContext(Dispatchers.IO) {
                    val remoteBytes = repository.downloadDocumentPdfBytes("Delivery Note", note.erpDeliveryNoteName)
                    if (remoteBytes != null) {
                        PdfShareHelper.savePdfBytesToCache(
                            context = appContext,
                            fileNameBase = "DeliveryNote_${note.erpDeliveryNoteName}",
                            pdfBytes = remoteBytes
                        )
                    } else {
                        PdfShareHelper.generateDeliveryNotePdf(appContext, note, details)
                    }
                }
                val customerName = details?.order?.customerName ?: "Customer"
                val caption = "Delivery Note ${note.erpDeliveryNoteName} for $customerName · Status: ${note.status}"
                _events.emit(
                    UiEvent.SharePdfOnWhatsApp(
                        pdfFile = pdfFile,
                        caption = caption,
                        customerPhone = details?.order?.customerPhone
                    )
                )
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Unable to prepare Delivery Note PDF."))
            } finally {
                _isPreparingSharePdf.value = false
            }
        }
    }

    fun shareErpDeliveryNoteOnWhatsApp(note: ErpDeliveryNoteDto) {
        viewModelScope.launch {
            _isPreparingSharePdf.value = true
            try {
                val appContext = getApplication<Application>()
                val pdfFile = withContext(Dispatchers.IO) {
                    val remoteBytes = repository.downloadDocumentPdfBytes("Delivery Note", note.name)
                    if (remoteBytes != null) {
                        PdfShareHelper.savePdfBytesToCache(
                            context = appContext,
                            fileNameBase = "DeliveryNote_${note.name}",
                            pdfBytes = remoteBytes
                        )
                    } else {
                        PdfShareHelper.generateDeliveryNotePdfFromDto(appContext, note)
                    }
                }
                val cust = note.customerName?.ifBlank { null } ?: note.customer ?: "Customer"
                val caption = "Delivery Note ${note.name} for $cust"
                _events.emit(
                    UiEvent.SharePdfOnWhatsApp(
                        pdfFile = pdfFile,
                        caption = caption,
                        customerPhone = null
                    )
                )
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Unable to prepare Delivery Note PDF."))
            } finally {
                _isPreparingSharePdf.value = false
            }
        }
    }

    // --- UPI VPA Settings & QR Payment Support ---

    private fun loadSavedUpiSettings(): UpiSettingsState {
        val savedVpa = prefs.getString(KEY_UPI_VPA, "").orEmpty().trim()
        val savedPayee = prefs.getString(KEY_UPI_PAYEE_NAME, "").orEmpty().trim()
            .ifBlank { ErpNextConfig.apiCompany ?: "OrderPulse" }
        return UpiSettingsState(vpa = savedVpa, payeeName = savedPayee)
    }

    /**
     * Validates and persists the merchant UPI VPA and Payee Name locally so every UPI QR
     * code generated in OrderPulse routes payments directly to the user's VPA.
     *
     * @return null on success, or a plain-language validation error message.
     */
    fun saveUpiSettings(rawVpa: String, rawPayeeName: String): String? {
        val normalizedVpa = UpiQrHelper.normalizeVpa(rawVpa)
        if (!UpiQrHelper.isValidVpa(normalizedVpa)) {
            return "Enter a valid UPI VPA (e.g. yourname@okaxis or merchant@ybl)."
        }
        val cleanPayee = UpiQrHelper.sanitizePayeeName(rawPayeeName)
        prefs.edit()
            .putString(KEY_UPI_VPA, normalizedVpa)
            .putString(KEY_UPI_PAYEE_NAME, cleanPayee)
            .apply()
        _upiSettings.value = UpiSettingsState(vpa = normalizedVpa, payeeName = cleanPayee)
        viewModelScope.launch {
            _events.emit(UiEvent.ShowMessage("Saved UPI VPA: $normalizedVpa"))
        }
        return null
    }

    override fun onCleared() {
        stopRealTimeTracking()
        projectOrderSyncJob?.cancel()
        pincodeLookupJob?.cancel()
        networkMonitor.stop()
        super.onCleared()
    }

    companion object {
        private const val PREFS_NAME = "orderpulse_prefs"
        private const val KEY_ACTIVE_EVENT_PROJECT = "active_event_project"
        private const val KEY_SELECTED_EVENT_PROJECTS = "selected_event_projects"
        private const val KEY_UPI_VPA = "merchant_upi_vpa"
        private const val KEY_UPI_PAYEE_NAME = "merchant_upi_payee_name"
    }
}
