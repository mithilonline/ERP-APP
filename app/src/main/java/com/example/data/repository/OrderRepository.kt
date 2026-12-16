package com.example.data.repository

import com.example.data.local.CatalogItemEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.DeliveryNoteEntity
import com.example.data.local.DeliveryOption
import com.example.data.local.DiscountType
import com.example.data.local.OrderDao
import com.example.data.local.OrderStatus
import com.example.data.local.OrderWithDetails
import com.example.data.local.PaymentGateway
import com.example.data.local.PaymentStatus
import com.example.data.local.PaymentTransactionEntity
import com.example.data.local.PaymentTxStatus
import com.example.data.local.ProjectEntity
import com.example.data.local.SalesInvoiceEntity
import com.example.data.local.SalesOrderEntity
import com.example.data.local.SalesOrderItemEntity
import com.example.data.local.SyncLogEntity
import com.example.data.local.SyncStatus
import com.example.data.remote.CreateDeliveryNoteItemRequest
import com.example.data.remote.CreateDeliveryNoteRequest
import com.example.data.remote.CreateErpAddressRequest
import com.example.data.remote.CreateErpContactRequest
import com.example.data.remote.CreateErpCustomerRequest
import com.example.data.remote.CreatePaymentEntryRequest
import com.example.data.remote.CreateSalesOrderItemRequest
import com.example.data.remote.CreateSalesOrderRequest
import com.example.data.remote.ErpAddressDto
import com.example.data.remote.ErpContactDto
import com.example.data.remote.ErpContactPhoneDto
import com.example.data.remote.ErpCustomerDto
import com.example.data.remote.ErpDeliveryNoteDto
import com.example.data.remote.ErpDynamicLinkDto
import com.example.data.remote.ErpNextApiService
import com.example.data.remote.ErpNextClientFactory
import com.example.data.remote.ErpNextConfig
import com.example.data.remote.ErpPaymentReferenceDto
import com.example.data.remote.ErpSalesInvoiceDto
import com.example.data.remote.ErpSalesOrderDto
import com.example.data.remote.ErpWarehouseDto
import com.example.data.remote.FrappeSessionManager
import com.example.data.remote.FrappeUserSession
import com.example.util.Formatters
import com.example.util.NetworkErrorMapper
import com.example.util.OfflineException
import com.example.util.SessionExpiredException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

data class DraftLineItem(
    val itemCode: String,
    val itemName: String,
    val uom: String = "Nos",
    val quantity: Int,
    val rate: Double,
    val rateInput: String = formatEditableNumber(rate)
) {
    val amount: Double get() = Formatters.roundMoney(quantity * rate)

    companion object {
        fun formatEditableNumber(value: Double): String {
            if (value <= 0.0) return ""
            return if (value % 1.0 == 0.0) {
                value.toLong().toString()
            } else {
                String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
            }
        }
    }
}

enum class PaymentPlanType {
    FULL,
    PART_PAYMENT,
    PAY_LATER
}

data class OrderBookingDraft(
    val customerPhone: String,
    val customerName: String,
    val customerEmail: String,
    val erpCustomerName: String?,
    val erpAddressName: String?,
    val addressLine1: String,
    val addressLine2: String,
    val city: String,
    val state: String,
    val postalCode: String,
    val country: String,
    val deliveryDate: String,
    val deliveryOption: DeliveryOption = DeliveryOption.STANDARD_COURIER,
    val project: String? = null,
    val notes: String,
    val items: List<DraftLineItem>,
    val discountType: DiscountType = DiscountType.PERCENTAGE,
    val discountPercent: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxRatePercent: Double,
    val currency: String,
    val paymentPlan: PaymentPlanType,
    val paymentAmount: Double,
    val gateway: PaymentGateway,
    val gatewayReference: String,
    val markReferenceSettledNow: Boolean
)

data class CustomerSearchCandidate(
    val erpCustomerName: String?,
    val fullName: String,
    val phoneNumber: String,
    val mobileNumber: String,
    val email: String?,
    val contactName: String?,
    val customerGroup: String?,
    val territory: String?,
    val primaryAddressName: String?,
    val addressSummary: String,
    val fromErpNext: Boolean
)

data class CustomerLookupResult(
    val normalizedPhone: String,
    val customer: CustomerEntity?,
    val erpAddresses: List<ErpAddressDto>,
    val pastOrders: List<OrderWithDetails> = emptyList(),
    val matchedContactName: String? = null,
    val candidates: List<CustomerSearchCandidate> = emptyList(),
    val fromErpNext: Boolean,
    val message: String
)

data class OrderBookingResult(
    val orderLocalId: Long,
    val syncedToErpNext: Boolean,
    val erpOrderName: String?,
    val checkoutUrl: String?,
    val message: String
)

data class PaymentActionResult(
    val success: Boolean,
    val checkoutUrl: String?,
    val message: String
)

data class SalesOrderPullResult(
    val syncedCount: Int,
    val serverTotalCount: Int?
)

data class SyncBatchResult(
    val pushedOrders: Int,
    val pulledOrders: Int,
    val remoteOrderTotalCount: Int? = null,
    val refreshedOrders: Int,
    val catalogCount: Int,
    val errors: List<String>
)

data class DeliveryNoteActionResult(
    val success: Boolean,
    val erpDeliveryNoteName: String?,
    val message: String
)

class OrderRepository(
    private val dao: OrderDao,
    private val api: ErpNextApiService,
    private val sessionManager: FrappeSessionManager? = null,
    private val isOnline: () -> Boolean = { true }
) {

    val allOrders: Flow<List<OrderWithDetails>> = dao.observeAllOrdersWithDetails()
    val projects: Flow<List<ProjectEntity>> = dao.observeProjects()
    val catalogItems: Flow<List<CatalogItemEntity>> = dao.observeCatalogItems()
    val syncLogs: Flow<List<SyncLogEntity>> = dao.observeSyncLogs()
    val recentCustomers: Flow<List<CustomerEntity>> = dao.observeRecentCustomers()

    fun observeOrder(localId: Long): Flow<OrderWithDetails?> = dao.observeOrderWithDetails(localId)

    suspend fun getOrderWithDetails(localId: Long): OrderWithDetails? = dao.getOrderWithDetails(localId)

    /**
     * Authenticates a user against Frappe ERPNext (`POST /api/method/login`),
     * extracts the server-issued `sid` session cookie, verifies the logged-in user identity,
     * and persists the encrypted session locally (never storing the raw password).
     */
    suspend fun loginWithFrappe(
        rawSiteUrl: String,
        rawUsername: String,
        password: String
    ): Result<FrappeUserSession> {
        val normalizedUrl = ErpNextConfig.normalizeHttpsSiteUrl(rawSiteUrl)
        if (!ErpNextConfig.isValidHttpsUrl(normalizedUrl)) {
            return Result.failure(
                IllegalArgumentException("Enter a valid HTTPS ERPNext server URL (for example, https://your-site.erpnext.com).")
            )
        }
        val username = rawUsername.trim()
        if (username.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your Frappe username or email."))
        }
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your Frappe password."))
        }
        if (!isOnline()) {
            return Result.failure(OfflineException("No internet connection. Connect to Wi-Fi or mobile data to sign in."))
        }

        val previousSession = ErpNextConfig.getActiveSession()
        ErpNextConfig.setPendingLoginSiteUrl(normalizedUrl)
        return try {
            val response = api.login(username = username, password = password)
            if (!response.isSuccessful) {
                val errBody = runCatching { response.errorBody()?.string() }.getOrNull()
                val serverMsg = NetworkErrorMapper.extractFrappeErrorBodyMessage(errBody)
                val friendly = when (response.code()) {
                    401 -> serverMsg ?: "Invalid Frappe username or password. Please try again."
                    403 -> serverMsg ?: "Access denied for this Frappe account (403)."
                    404 -> "Frappe login endpoint was not found. Check your ERPNext server URL."
                    429 -> "Too many login attempts. Please wait a moment and try again."
                    in 500..599 -> "ERPNext server is temporarily unavailable (HTTP ${response.code()})."
                    else -> serverMsg ?: "Sign in failed (HTTP ${response.code()})."
                }
                return Result.failure(IllegalStateException(friendly))
            }

            val body = response.body()
            val sid = extractSessionIdFromCookies(response.headers().values("Set-Cookie"))
            if (sid.isNullOrBlank() || sid.equals("Guest", ignoreCase = true)) {
                val msg = if (!body?.tmpId.isNullOrBlank()) {
                    "This Frappe account requires two-factor verification (2FA), which is not supported directly in mobile password login."
                } else {
                    "Frappe server did not return an authenticated session cookie. Check your credentials."
                }
                return Result.failure(IllegalStateException(msg))
            }

            // If the server redirected (e.g. apex domain -> www.), keep the canonical HTTPS origin
            // so OkHttp sends the sid Cookie to the exact host without redirect stripping.
            val finalRawUrl = response.raw().request.url
            val canonicalSiteUrl = run {
                val portPart = if (finalRawUrl.port != 443 && finalRawUrl.port > 0) ":${finalRawUrl.port}" else ""
                val candidate = "${finalRawUrl.scheme}://${finalRawUrl.host}$portPart"
                if (ErpNextConfig.isValidHttpsUrl(candidate)) candidate else normalizedUrl
            }

            // Activate session temporarily so `get_logged_user` confirms the canonical user ID
            val provisional = FrappeUserSession(
                siteUrl = canonicalSiteUrl,
                userId = username,
                fullName = body?.fullName?.trim().orEmpty().ifBlank { username },
                sessionId = sid,
                loggedInAt = System.currentTimeMillis()
            )
            ErpNextConfig.updateActiveSession(provisional)

            val confirmedUser = runCatching { api.getLoggedUser().message?.trim() }.getOrNull()
            if (confirmedUser.equals("Guest", ignoreCase = true)) {
                ErpNextConfig.updateActiveSession(previousSession)
                return Result.failure(IllegalStateException("Frappe rejected the session. Please verify your credentials."))
            }

            val discoveredCompany = if (isOnline()) resolveDefaultCompanyFromErpNext() else null
            val finalSession = provisional.copy(
                userId = confirmedUser?.takeIf { it.isNotBlank() } ?: username,
                fullName = body?.fullName?.trim().orEmpty().ifBlank {
                    confirmedUser?.takeIf { it.isNotBlank() } ?: username
                },
                defaultCompany = discoveredCompany ?: ErpNextConfig.apiCompany
            )

            // If switching to a different user or ERPNext site, clear previous user's local cache
            val switchingUserOrSite = previousSession != null && (
                !previousSession.userId.equals(finalSession.userId, ignoreCase = true) ||
                    !previousSession.siteUrl.equals(finalSession.siteUrl, ignoreCase = true)
                )
            withContext(NonCancellable) {
                if (switchingUserOrSite) {
                    ErpNextClientFactory.clearCookies()
                    dao.clearUserCachedData()
                }
                sessionManager?.saveSession(finalSession) ?: ErpNextConfig.updateActiveSession(finalSession)
                logSync("Frappe Sign In", "Signed in as ${finalSession.userId} on ${ErpNextConfig.displayHost}", true)
            }
            Result.success(finalSession)
        } catch (ce: CancellationException) {
            ErpNextConfig.setPendingLoginSiteUrl(null)
            ErpNextConfig.updateActiveSession(previousSession)
            throw ce
        } catch (err: Exception) {
            ErpNextConfig.setPendingLoginSiteUrl(null)
            ErpNextConfig.updateActiveSession(previousSession)
            Result.failure(IllegalStateException(err.safeMessage(), err))
        } finally {
            ErpNextConfig.setPendingLoginSiteUrl(null)
        }
    }

    /**
     * Verifies the currently stored Frappe session against `frappe.auth.get_logged_user`.
     * Returns [SessionExpiredException] if the server explicitly reports Guest or HTTP 401.
     */
    suspend fun verifyActiveSession(): Result<String> {
        if (!ErpNextConfig.hasActiveFrappeSession) {
            return Result.failure(SessionExpiredException())
        }
        if (!isOnline()) {
            return Result.failure(OfflineException("Offline — keeping current session active."))
        }
        return try {
            val user = api.getLoggedUser().message?.trim().orEmpty()
            if (user.isBlank() || user.equals("Guest", ignoreCase = true)) {
                Result.failure(SessionExpiredException("Your Frappe session expired. Please sign in again."))
            } else {
                if (ErpNextConfig.apiCompany == null) {
                    resolveEffectiveCompany()
                }
                Result.success(user)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            if (NetworkErrorMapper.isAuthenticationError(err)) {
                Result.failure(SessionExpiredException("Your Frappe session expired. Please sign in again."))
            } else {
                Result.failure(IllegalStateException(err.safeMessage(), err))
            }
        }
    }

    /**
     * Logs out the current user from Frappe (`POST /api/method/logout` best-effort when online),
     * clears the encrypted session cookie, and wipes local Room cache for multi-user isolation.
     */
    suspend fun logoutFromFrappe(): Result<Unit> {
        return withContext(NonCancellable) {
            if (ErpNextConfig.hasActiveFrappeSession && isOnline()) {
                runCatching { api.logout() }
            }
            ErpNextClientFactory.clearCookies()
            sessionManager?.clearSession() ?: ErpNextConfig.updateActiveSession(null)
            runCatching { dao.clearUserCachedData() }
            Result.success(Unit)
        }
    }

    suspend fun clearSyncLogs() {
        dao.deleteAllSyncLogs()
    }

    private fun extractSessionIdFromCookies(setCookieHeaders: List<String>): String? {
        var resolvedSid: String? = null
        for (header in setCookieHeaders) {
            val firstPair = header.substringBefore(';').trim()
            val eqIdx = firstPair.indexOf('=')
            if (eqIdx <= 0) continue
            val name = firstPair.substring(0, eqIdx).trim()
            val value = firstPair.substring(eqIdx + 1).trim()
            if (name.equals("sid", ignoreCase = true) &&
                value.isNotBlank() &&
                !value.equals("Guest", ignoreCase = true)
            ) {
                resolvedSid = value
            }
        }
        return resolvedSid
    }

    suspend fun testErpConnection(): Result<String> {
        if (!ErpNextConfig.isConfigured) {
            val msg = "Please sign in with your Frappe ERPNext account."
            logSync("Connection Test", msg, false)
            return Result.failure(IllegalStateException(msg))
        }
        if (!isOnline()) {
            val msg = "No internet connection. Check Wi-Fi or mobile data and try again."
            logSync("Connection Test", msg, false)
            return Result.failure(OfflineException(msg))
        }
        return runCatching {
            val user = api.getLoggedUser().message
                ?: throw IllegalStateException("Unexpected empty response from Frappe auth endpoint.")
            if (user.equals("Guest", ignoreCase = true)) {
                throw SessionExpiredException("Your Frappe session expired. Please sign in again.")
            }
            val company = resolveEffectiveCompany()
            val companyLabel = company?.let { " · $it" }.orEmpty()
            logSync("Connection Test", "Authenticated as $user on ${ErpNextConfig.displayHost}$companyLabel", true)
            user
        }.onFailure { err ->
            logSync("Connection Test", err.safeMessage(), false)
        }.recoverCatching { err ->
            if (err is SessionExpiredException) throw err
            throw IllegalStateException(err.safeMessage(), err)
        }
    }

    /**
     * Resolves the real ERPNext Company name to attach to Sales Orders, Payment Entries,
     * and Delivery Notes. Never returns placeholder values such as "Your Company".
     */
    suspend fun resolveEffectiveCompany(
        projectName: String? = null,
        preferredCompany: String? = null,
        forceRefresh: Boolean = false
    ): String? {
        preferredCompany?.trim()
            ?.takeIf { !ErpNextConfig.isPlaceholderCompany(it) }
            ?.let { return it }

        // If the order is linked to a Project, prefer that Project's configured Company
        val cleanProject = projectName?.trim()?.takeIf { it.isNotBlank() }
        if (cleanProject != null && isOnline()) {
            val projectFilters = ErpNextClientFactory.encodeFilters(
                listOf(listOf("Project", "name", "=", cleanProject))
            )
            val projectCompany = runCatching {
                api.listProjects(filters = projectFilters, limit = 1).data
                    .firstOrNull()?.company?.trim()
            }.getOrNull()
            if (!ErpNextConfig.isPlaceholderCompany(projectCompany)) {
                return projectCompany
            }
        }

        if (!forceRefresh) {
            ErpNextConfig.apiCompany?.let { return it }
        }
        if (!isOnline()) return null

        val discovered = resolveDefaultCompanyFromErpNext()
        if (discovered != null) {
            sessionManager?.updateDefaultCompany(discovered) ?: ErpNextConfig.updateResolvedCompany(discovered)
        }
        return discovered
    }

    private suspend fun resolveDefaultCompanyFromErpNext(): String? {
        // 1. User's default company in Frappe User Defaults
        val userDefault = runCatching { api.getUserDefault("company").message?.trim() }.getOrNull()
        if (!ErpNextConfig.isPlaceholderCompany(userDefault)) {
            return userDefault
        }

        // 2. Company master list (standard for single-company or primary-company ERPNext sites)
        val companies = runCatching { api.listCompanies(limit = 50).data }
            .getOrDefault(emptyList())
            .mapNotNull { it.name.trim().takeIf { n -> !ErpNextConfig.isPlaceholderCompany(n) } }
        if (companies.isNotEmpty()) {
            return companies.first()
        }

        // 3. Fallback: infer company from Warehouse, Project, or existing Sales Order records
        val whCompany = runCatching {
            api.listWarehouses(limitStart = 0, limit = 20).data
                .firstOrNull { !ErpNextConfig.isPlaceholderCompany(it.company) }
                ?.company?.trim()
        }.getOrNull()
        if (!ErpNextConfig.isPlaceholderCompany(whCompany)) {
            return whCompany
        }

        val projCompany = runCatching {
            api.listProjects(limit = 20).data
                .firstOrNull { !ErpNextConfig.isPlaceholderCompany(it.company) }
                ?.company?.trim()
        }.getOrNull()
        if (!ErpNextConfig.isPlaceholderCompany(projCompany)) {
            return projCompany
        }

        val orderCompany = runCatching {
            api.listSalesOrders(
                fields = "[\"name\",\"company\"]",
                limitStart = 0,
                limit = 10
            ).data.firstOrNull { !ErpNextConfig.isPlaceholderCompany(it.company) }
                ?.company?.trim()
        }.getOrNull()
        if (!ErpNextConfig.isPlaceholderCompany(orderCompany)) {
            return orderCompany
        }

        return null
    }

    suspend fun syncCatalogItems(): Result<Int> {
        if (!ErpNextConfig.isConfigured) {
            return Result.failure(IllegalStateException("ERPNext credentials not configured."))
        }
        if (!isOnline()) {
            return Result.failure(OfflineException("No internet connection — using cached Item Master on this device."))
        }
        return runCatching {
            val response = api.listItems()
            val now = System.currentTimeMillis()
            val entities = response.data
                .filter { it.itemCode.isNotBlank() || it.name.isNotBlank() }
                .map { dto ->
                    val code = dto.itemCode.ifBlank { dto.name }
                    CatalogItemEntity(
                        itemCode = code,
                        itemName = dto.itemName.ifBlank { code },
                        itemGroup = dto.itemGroup?.ifBlank { "Products" } ?: "Products",
                        rate = dto.standardRate ?: 0.0,
                        uom = dto.stockUom?.ifBlank { "Nos" } ?: "Nos",
                        description = dto.description?.replace(Regex("<[^>]*>"), "")?.trim().orEmpty(),
                        lastSyncedAt = now
                    )
                }
            if (entities.isNotEmpty()) {
                dao.upsertCatalogItems(entities)
            }
            logSync("Catalog Sync", "Synced ${entities.size} sales items from ERPNext.", true)
            entities.size
        }.onFailure { err ->
            logSync("Catalog Sync", err.safeMessage(), false)
        }.recoverCatching { err ->
            throw IllegalStateException(err.safeMessage(), err)
        }
    }

    /**
     * Fetches ERPNext Project records (used as Events) and caches them locally in Room.
     */
    suspend fun syncProjects(): Result<List<ProjectEntity>> {
        if (!ErpNextConfig.isConfigured) {
            return Result.failure(IllegalStateException("ERPNext credentials not configured."))
        }
        if (!isOnline()) {
            return Result.failure(OfflineException("No internet connection — showing saved events/projects."))
        }
        return runCatching {
            val activeFilters = ErpNextClientFactory.encodeFilters(
                listOf(listOf("Project", "is_active", "=", "Yes"))
            )
            var remote = runCatching { api.listProjects(filters = activeFilters, limit = 100).data }
                .getOrDefault(emptyList())
                .filter { it.name.isNotBlank() }

            if (remote.isEmpty()) {
                val openFilters = ErpNextClientFactory.encodeFilters(
                    listOf(listOf("Project", "status", "!=", "Cancelled"))
                )
                remote = runCatching { api.listProjects(filters = openFilters, limit = 100).data }
                    .getOrDefault(emptyList())
                    .filter { it.name.isNotBlank() }
            }

            if (remote.isEmpty()) {
                remote = api.listProjects(filters = null, limit = 100).data
                    .filter { it.name.isNotBlank() }
            }

            val now = System.currentTimeMillis()
            val entities = remote
                .distinctBy { it.name }
                .map { dto ->
                    ProjectEntity(
                        name = dto.name,
                        projectName = dto.projectName?.takeIf { it.isNotBlank() } ?: dto.name,
                        status = dto.status?.takeIf { it.isNotBlank() } ?: "Open",
                        isActive = dto.isActive?.takeIf { it.isNotBlank() } ?: "Yes",
                        lastSyncedAt = now
                    )
                }

            dao.deleteAllProjects()
            if (entities.isNotEmpty()) {
                dao.upsertProjects(entities)
            }
            logSync("Event / Project Sync", "Loaded ${entities.size} project(s) from ERPNext.", true)
            entities
        }.onFailure { err ->
            logSync("Event / Project Sync", err.safeMessage(), false)
        }.recoverCatching { err ->
            throw IllegalStateException(err.safeMessage(), err)
        }
    }

    private data class RemoteContactCustomerMatch(
        val customer: ErpCustomerDto,
        val contact: ErpContactDto?
    )

    /**
     * Searches Frappe ERPNext for a Customer linked to a Contact matching the given phone number.
     * Checks Contact.mobile_no, Contact.phone, and Contact Phone child table first, then resolves
     * the linked Customer via Contact.links (Dynamic Link -> Customer), with fallback to Customer.mobile_no.
     */
    private suspend fun findRemoteCustomerByPhone(normalizedPhone: String): RemoteContactCustomerMatch? {
        val searchDigits = Formatters.extractPhoneSearchDigits(normalizedPhone)
        if (searchDigits.length < 7) return null
        val likePattern = "%$searchDigits%"

        // 1. Search Contact top-level phone & mobile_no fields
        val contactCandidates = LinkedHashMap<String, ErpContactDto>()
        val orFilters = ErpNextClientFactory.encodeFilters(
            listOf(
                listOf("Contact", "mobile_no", "like", likePattern),
                listOf("Contact", "phone", "like", likePattern)
            )
        )
        runCatching { api.listContacts(orFilters = orFilters).data }
            .getOrDefault(emptyList())
            .forEach { if (it.name.isNotBlank()) contactCandidates[it.name] = it }

        // 2. Also search Contact Phone child table (where ERPNext stores all phone_nos rows)
        val childPhoneFilters = ErpNextClientFactory.encodeFilters(
            listOf(listOf("Contact Phone", "phone", "like", likePattern))
        )
        runCatching { api.listContacts(filters = childPhoneFilters).data }
            .getOrDefault(emptyList())
            .forEach { if (it.name.isNotBlank()) contactCandidates[it.name] = it }

        // 3. Fetch full Contact docs to read Dynamic Links (`links`) pointing to a Customer
        for (contactName in contactCandidates.keys.take(5)) {
            val fullContact = runCatching { api.getContact(contactName).data }.getOrNull() ?: continue
            val customerLink = fullContact.links
                ?.firstOrNull {
                    it.linkDoctype.equals("Customer", ignoreCase = true) && it.linkName.isNotBlank()
                }
            if (customerLink != null) {
                val customerDoc = runCatching { api.getCustomer(customerLink.linkName).data }.getOrNull()
                    ?: ErpCustomerDto(
                        name = customerLink.linkName,
                        customerName = customerLink.linkName,
                        mobileNo = fullContact.mobileNo ?: fullContact.phone ?: normalizedPhone,
                        emailId = fullContact.emailId
                    )
                return RemoteContactCustomerMatch(customer = customerDoc, contact = fullContact)
            }
        }

        // 4. Fallback: search Customer.mobile_no directly with partial-digit LIKE
        val customerOrFilters = ErpNextClientFactory.encodeFilters(
            listOf(listOf("Customer", "mobile_no", "like", likePattern))
        )
        val directCustomer = runCatching {
            api.listCustomers(orFilters = customerOrFilters).data.firstOrNull()
        }.getOrNull()
        if (directCustomer != null) {
            val primaryContact = directCustomer.primaryContact
                ?.takeIf { it.isNotBlank() }
                ?.let { contactName -> runCatching { api.getContact(contactName).data }.getOrNull() }
            return RemoteContactCustomerMatch(customer = directCustomer, contact = primaryContact)
        }

        return null
    }

    /**
     * Multi-field Frappe ERPNext search matching phone numbers, mobile numbers (both Contact and
     * Customer DocTypes, including Contact Phone child table), AND customer names / contact names.
     */
    private suspend fun findRemoteCustomersByQuery(rawQuery: String): List<RemoteContactCustomerMatch> {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) return emptyList()

        val searchDigits = Formatters.extractPhoneSearchDigits(trimmed)
        val hasDigits = searchDigits.length >= 4
        val textLike = "%$trimmed%"
        val digitLike = "%$searchDigits%"

        val matchesByCustomerName = LinkedHashMap<String, RemoteContactCustomerMatch>()

        // 1. Direct Customer DocType search (customer_name, name, mobile_no)
        val customerOrList = mutableListOf<List<Any>>(
            listOf("Customer", "customer_name", "like", textLike),
            listOf("Customer", "name", "like", textLike),
            listOf("Customer", "mobile_no", "like", textLike)
        )
        if (hasDigits) {
            customerOrList.add(listOf("Customer", "mobile_no", "like", digitLike))
        }
        val customerOrFilters = ErpNextClientFactory.encodeFilters(customerOrList)
        runCatching { api.listCustomers(orFilters = customerOrFilters, limit = 25).data }
            .getOrDefault(emptyList())
            .forEach { customer ->
                if (customer.name.isNotBlank() && !matchesByCustomerName.containsKey(customer.name)) {
                    val primaryContact = customer.primaryContact
                        ?.takeIf { it.isNotBlank() }
                        ?.let { cName -> runCatching { api.getContact(cName).data }.getOrNull() }
                    matchesByCustomerName[customer.name] = RemoteContactCustomerMatch(
                        customer = customer,
                        contact = primaryContact
                    )
                }
            }

        // 2. Contact DocType search (mobile_no, phone, full_name, first_name, last_name) + Contact Phone child table
        val contactCandidates = LinkedHashMap<String, ErpContactDto>()
        val contactOrList = mutableListOf<List<Any>>(
            listOf("Contact", "mobile_no", "like", textLike),
            listOf("Contact", "phone", "like", textLike),
            listOf("Contact", "full_name", "like", textLike),
            listOf("Contact", "first_name", "like", textLike),
            listOf("Contact", "last_name", "like", textLike)
        )
        if (hasDigits) {
            contactOrList.add(listOf("Contact", "mobile_no", "like", digitLike))
            contactOrList.add(listOf("Contact", "phone", "like", digitLike))
        }
        val contactOrFilters = ErpNextClientFactory.encodeFilters(contactOrList)
        runCatching { api.listContacts(orFilters = contactOrFilters, limit = 20).data }
            .getOrDefault(emptyList())
            .forEach { if (it.name.isNotBlank()) contactCandidates[it.name] = it }

        if (hasDigits) {
            val childPhoneFilters = ErpNextClientFactory.encodeFilters(
                listOf(listOf("Contact Phone", "phone", "like", digitLike))
            )
            runCatching { api.listContacts(filters = childPhoneFilters, limit = 20).data }
                .getOrDefault(emptyList())
                .forEach { if (it.name.isNotBlank()) contactCandidates[it.name] = it }
        }

        // 3. Resolve Contact Dynamic Links -> Customer
        for (contactName in contactCandidates.keys.take(10)) {
            val fullContact = runCatching { api.getContact(contactName).data }.getOrNull() ?: continue
            val customerLink = fullContact.links
                ?.firstOrNull {
                    it.linkDoctype.equals("Customer", ignoreCase = true) && it.linkName.isNotBlank()
                }
            if (customerLink != null && !matchesByCustomerName.containsKey(customerLink.linkName)) {
                val customerDoc = runCatching { api.getCustomer(customerLink.linkName).data }.getOrNull()
                    ?: ErpCustomerDto(
                        name = customerLink.linkName,
                        customerName = customerLink.linkName,
                        mobileNo = fullContact.mobileNo ?: fullContact.phone,
                        emailId = fullContact.emailId
                    )
                matchesByCustomerName[customerLink.linkName] = RemoteContactCustomerMatch(
                    customer = customerDoc,
                    contact = fullContact
                )
            }
        }

        return matchesByCustomerName.values.toList()
    }

    private suspend fun fetchAddressesForCustomer(
        customer: ErpCustomerDto,
        contact: ErpContactDto?
    ): List<ErpAddressDto> {
        val resultMap = LinkedHashMap<String, ErpAddressDto>()

        val addrFilters = ErpNextClientFactory.encodeFilters(
            listOf(
                listOf("Dynamic Link", "link_doctype", "=", "Customer"),
                listOf("Dynamic Link", "link_name", "=", customer.name)
            )
        )
        runCatching { api.listAddresses(filters = addrFilters).data }
            .getOrDefault(emptyList())
            .forEach { if (it.name.isNotBlank()) resultMap[it.name] = it }

        listOfNotNull(customer.primaryAddress, contact?.address)
            .filter { it.isNotBlank() && !resultMap.containsKey(it) }
            .forEach { addrName ->
                runCatching { api.getAddress(addrName).data }
                    .getOrNull()
                    ?.let { if (it.name.isNotBlank()) resultMap[it.name] = it }
            }

        return resultMap.values.toList()
    }

    private fun toSearchCandidate(match: RemoteContactCustomerMatch): CustomerSearchCandidate {
        val c = match.customer
        val contact = match.contact
        val mobile = contact?.mobileNo?.takeIf { it.isNotBlank() }
            ?: c.mobileNo?.takeIf { it.isNotBlank() }
            ?: contact?.phoneNos?.firstOrNull { it.isPrimaryMobileNo == 1 && it.phone.isNotBlank() }?.phone
            ?: ""
        val phone = contact?.phone?.takeIf { it.isNotBlank() }
            ?: contact?.phoneNos?.firstOrNull { it.phone.isNotBlank() }?.phone
            ?: mobile
        return CustomerSearchCandidate(
            erpCustomerName = c.name.takeIf { it.isNotBlank() },
            fullName = c.customerName.ifBlank { c.name },
            phoneNumber = phone.ifBlank { mobile },
            mobileNumber = mobile.ifBlank { phone },
            email = contact?.emailId?.takeIf { it.isNotBlank() } ?: c.emailId,
            contactName = contact?.fullName?.takeIf { it.isNotBlank() } ?: contact?.name,
            customerGroup = c.customerGroup,
            territory = c.territory,
            primaryAddressName = c.primaryAddress ?: contact?.address,
            addressSummary = Formatters.stripHtmlToSingleLine(c.primaryAddressDisplay),
            fromErpNext = true
        )
    }

    private fun CustomerEntity.toSearchCandidate(): CustomerSearchCandidate {
        return CustomerSearchCandidate(
            erpCustomerName = erpCustomerName,
            fullName = fullName,
            phoneNumber = phoneNumber,
            mobileNumber = phoneNumber,
            email = email,
            contactName = null,
            customerGroup = null,
            territory = null,
            primaryAddressName = erpAddressName,
            addressSummary = listOf(addressLine1, city, state).filter { it.isNotBlank() }.joinToString(", "),
            fromErpNext = !erpCustomerName.isNullOrBlank()
        )
    }

    /**
     * Unified basic search supporting phone numbers, mobile numbers, AND customer names.
     * Returns either a hydrated single match, multiple selectable candidates, or a clean new-customer state.
     */
    suspend fun lookupCustomerByQuery(rawQuery: String, countryCode: String): CustomerLookupResult {
        val trimmed = rawQuery.trim()
        val isPhone = Formatters.isLikelyPhoneQuery(trimmed)
        val normalizedPhone = if (isPhone) Formatters.sanitizePhone(countryCode, trimmed) else ""
        val searchDigits = Formatters.extractPhoneSearchDigits(if (isPhone) normalizedPhone else trimmed)
        val pattern = "%$trimmed%"
        val digitPattern = if (searchDigits.length >= 4) "%$searchDigits%" else pattern

        val localMatches = dao.searchLocalCustomers(pattern = pattern, digitPattern = digitPattern)

        if (!ErpNextConfig.isConfigured || !isOnline()) {
            val offlineNote = !isOnline() && ErpNextConfig.isConfigured
            if (localMatches.size == 1) {
                val matched = localMatches.first()
                val suffix = "%${Formatters.extractPhoneSearchDigits(matched.phoneNumber)}"
                val localOrders = dao.getOrdersForCustomer(matched.erpCustomerName.orEmpty(), suffix)
                return CustomerLookupResult(
                    normalizedPhone = matched.phoneNumber,
                    customer = matched,
                    erpAddresses = emptyList(),
                    pastOrders = localOrders,
                    fromErpNext = false,
                    message = if (offlineNote) {
                        "Offline mode: loaded cached profile for ${matched.fullName}."
                    } else {
                        "Found saved customer profile: ${matched.fullName}."
                    }
                )
            }
            if (localMatches.size > 1) {
                return CustomerLookupResult(
                    normalizedPhone = normalizedPhone,
                    customer = null,
                    erpAddresses = emptyList(),
                    candidates = localMatches.map { it.toSearchCandidate() },
                    fromErpNext = false,
                    message = if (offlineNote) {
                        "Offline mode: found ${localMatches.size} saved customers matching \"$trimmed\"."
                    } else {
                        "Found ${localMatches.size} saved customers matching \"$trimmed\". Select one below."
                    }
                )
            }
            return CustomerLookupResult(
                normalizedPhone = normalizedPhone,
                customer = null,
                erpAddresses = emptyList(),
                pastOrders = emptyList(),
                fromErpNext = false,
                message = if (offlineNote) {
                    "Offline mode — enter customer name and address to book locally. Order will sync once back online."
                } else {
                    "New customer — enter name, phone, and delivery address to continue."
                }
            )
        }

        return runCatching {
            val remoteMatches = findRemoteCustomersByQuery(trimmed)
            when {
                remoteMatches.size == 1 -> hydrateRemoteCustomerMatch(remoteMatches.first(), normalizedPhone)
                remoteMatches.size > 1 -> {
                    val candidates = remoteMatches.map { toSearchCandidate(it) }
                    logSync("Customer Lookup", "Found ${candidates.size} ERPNext matches for \"$trimmed\".", true)
                    CustomerLookupResult(
                        normalizedPhone = normalizedPhone,
                        customer = null,
                        erpAddresses = emptyList(),
                        candidates = candidates,
                        fromErpNext = true,
                        message = "Found ${candidates.size} ERPNext customers matching \"$trimmed\". Select a customer to continue."
                    )
                }
                localMatches.size == 1 -> {
                    val localCustomer = localMatches.first()
                    val suffix = "%${Formatters.extractPhoneSearchDigits(localCustomer.phoneNumber)}"
                    val localOrders = dao.getOrdersForCustomer(localCustomer.erpCustomerName.orEmpty(), suffix)
                    CustomerLookupResult(
                        normalizedPhone = localCustomer.phoneNumber,
                        customer = localCustomer,
                        erpAddresses = emptyList(),
                        pastOrders = localOrders,
                        fromErpNext = true,
                        message = "Loaded local profile; will create Customer & Contact in ERPNext on booking."
                    )
                }
                localMatches.size > 1 -> {
                    CustomerLookupResult(
                        normalizedPhone = normalizedPhone,
                        customer = null,
                        erpAddresses = emptyList(),
                        candidates = localMatches.map { it.toSearchCandidate() },
                        fromErpNext = true,
                        message = "Found ${localMatches.size} local customers matching \"$trimmed\"."
                    )
                }
                else -> {
                    CustomerLookupResult(
                        normalizedPhone = normalizedPhone,
                        customer = null,
                        erpAddresses = emptyList(),
                        pastOrders = emptyList(),
                        fromErpNext = true,
                        message = "No matching Customer or Contact found in ERPNext — will register on booking."
                    )
                }
            }
        }.getOrElse { err ->
            logSync("Customer Lookup", err.safeMessage(), false)
            if (localMatches.size == 1) {
                val localCustomer = localMatches.first()
                val suffix = "%${Formatters.extractPhoneSearchDigits(localCustomer.phoneNumber)}"
                val localOrders = dao.getOrdersForCustomer(localCustomer.erpCustomerName.orEmpty(), suffix)
                CustomerLookupResult(
                    normalizedPhone = localCustomer.phoneNumber,
                    customer = localCustomer,
                    erpAddresses = emptyList(),
                    pastOrders = localOrders,
                    fromErpNext = false,
                    message = "Offline lookup: loaded saved profile for ${localCustomer.fullName}."
                )
            } else {
                CustomerLookupResult(
                    normalizedPhone = normalizedPhone,
                    customer = null,
                    erpAddresses = emptyList(),
                    candidates = localMatches.map { it.toSearchCandidate() },
                    fromErpNext = false,
                    message = "Could not reach ERPNext; you can still book offline and sync later."
                )
            }
        }
    }

    suspend fun hydrateCustomerCandidate(candidate: CustomerSearchCandidate): CustomerLookupResult {
        val fallbackPhone = candidate.mobileNumber.ifBlank { candidate.phoneNumber }
        if (!ErpNextConfig.isConfigured || !isOnline() || candidate.erpCustomerName.isNullOrBlank()) {
            val existingLocal = if (fallbackPhone.isNotBlank()) dao.getCustomerByPhone(fallbackPhone) else null
            val entity = existingLocal ?: CustomerEntity(
                phoneNumber = fallbackPhone,
                erpCustomerName = candidate.erpCustomerName,
                fullName = candidate.fullName,
                email = candidate.email,
                erpAddressName = candidate.primaryAddressName,
                addressLine1 = candidate.addressSummary,
                addressLine2 = "",
                city = "",
                state = "",
                postalCode = "",
                country = "India",
                lastSyncedAt = System.currentTimeMillis()
            )
            val suffix = "%${Formatters.extractPhoneSearchDigits(entity.phoneNumber)}"
            val localOrders = dao.getOrdersForCustomer(entity.erpCustomerName.orEmpty(), suffix)
            return CustomerLookupResult(
                normalizedPhone = entity.phoneNumber,
                customer = entity,
                erpAddresses = emptyList(),
                pastOrders = localOrders,
                matchedContactName = candidate.contactName,
                fromErpNext = candidate.fromErpNext,
                message = "Selected customer: ${entity.fullName}"
            )
        }

        return runCatching {
            val customerDoc = api.getCustomer(candidate.erpCustomerName).data
                ?: ErpCustomerDto(
                    name = candidate.erpCustomerName,
                    customerName = candidate.fullName,
                    mobileNo = fallbackPhone.ifBlank { null },
                    emailId = candidate.email,
                    primaryAddress = candidate.primaryAddressName
                )
            val primaryContact = customerDoc.primaryContact
                ?.takeIf { it.isNotBlank() }
                ?.let { cName -> runCatching { api.getContact(cName).data }.getOrNull() }
            hydrateRemoteCustomerMatch(
                RemoteContactCustomerMatch(customer = customerDoc, contact = primaryContact),
                fallbackPhone
            )
        }.getOrElse {
            val entity = CustomerEntity(
                phoneNumber = fallbackPhone,
                erpCustomerName = candidate.erpCustomerName,
                fullName = candidate.fullName,
                email = candidate.email,
                erpAddressName = candidate.primaryAddressName,
                addressLine1 = candidate.addressSummary,
                addressLine2 = "",
                city = "",
                state = "",
                postalCode = "",
                country = "India",
                lastSyncedAt = System.currentTimeMillis()
            )
            CustomerLookupResult(
                normalizedPhone = fallbackPhone,
                customer = entity,
                erpAddresses = emptyList(),
                pastOrders = emptyList(),
                matchedContactName = candidate.contactName,
                fromErpNext = false,
                message = "Loaded customer ${candidate.fullName}."
            )
        }
    }

    private suspend fun hydrateRemoteCustomerMatch(
        remoteMatch: RemoteContactCustomerMatch,
        fallbackPhone: String
    ): CustomerLookupResult {
        val matchedCustomer = remoteMatch.customer
        val matchedContact = remoteMatch.contact
        val addresses = fetchAddressesForCustomer(matchedCustomer, matchedContact)
        val primaryAddr = addresses.firstOrNull { it.name == matchedCustomer.primaryAddress }
            ?: addresses.firstOrNull { it.name == matchedContact?.address }
            ?: addresses.firstOrNull()

        val resolvedPhone = matchedContact?.mobileNo?.takeIf { it.isNotBlank() }
            ?: matchedContact?.phone?.takeIf { it.isNotBlank() }
            ?: matchedContact?.phoneNos?.firstOrNull { it.phone.isNotBlank() }?.phone
            ?: matchedCustomer.mobileNo?.takeIf { it.isNotBlank() }
            ?: fallbackPhone

        val syncedCustomer = CustomerEntity(
            phoneNumber = resolvedPhone.ifBlank { matchedCustomer.name },
            erpCustomerName = matchedCustomer.name,
            fullName = matchedCustomer.customerName.ifBlank { matchedCustomer.name },
            email = matchedContact?.emailId?.takeIf { it.isNotBlank() } ?: matchedCustomer.emailId,
            erpAddressName = primaryAddr?.name,
            addressLine1 = primaryAddr?.addressLine1.orEmpty(),
            addressLine2 = primaryAddr?.addressLine2.orEmpty(),
            city = primaryAddr?.city.orEmpty(),
            state = primaryAddr?.state.orEmpty(),
            postalCode = primaryAddr?.pincode.orEmpty(),
            country = primaryAddr?.country?.ifBlank { "India" } ?: "India",
            lastSyncedAt = System.currentTimeMillis()
        )
        if (resolvedPhone.isNotBlank()) {
            dao.upsertCustomer(syncedCustomer)
        }

        // Pull this customer's old sales orders from Frappe ERPNext so they are immediately visible
        runCatching { pullSalesOrdersFromErpNext(customerFilter = matchedCustomer.name) }
        val digits = Formatters.extractPhoneSearchDigits(resolvedPhone)
        val suffixPattern = if (digits.length >= 4) "%$digits" else "%${matchedCustomer.name}%"
        val pastOrders = dao.getOrdersForCustomer(matchedCustomer.name, suffixPattern)

        val contactLabel = matchedContact?.fullName?.takeIf { it.isNotBlank() }
            ?: matchedContact?.name
        logSync(
            "Customer Lookup",
            "Matched ${matchedCustomer.name}" +
                (contactLabel?.let { " via Contact $it" } ?: "") +
                " (${pastOrders.size} past orders)",
            true
        )
        return CustomerLookupResult(
            normalizedPhone = resolvedPhone,
            customer = syncedCustomer.copy(phoneNumber = resolvedPhone),
            erpAddresses = addresses,
            pastOrders = pastOrders,
            matchedContactName = contactLabel,
            fromErpNext = true,
            message = buildString {
                append("Matched ERPNext customer: ${syncedCustomer.fullName}")
                if (!contactLabel.isNullOrBlank()) append(" (Contact: $contactLabel)")
                if (pastOrders.isNotEmpty()) append(" · ${pastOrders.size} past order(s) loaded")
            }
        )
    }

    /**
     * Fetches Sales Invoice DocType records directly from Frappe ERPNext.
     */
    suspend fun fetchErpSalesInvoices(searchQuery: String = ""): Result<List<ErpSalesInvoiceDto>> {
        if (!ErpNextConfig.isConfigured) {
            return Result.failure(IllegalStateException("ERPNext credentials not configured."))
        }
        if (!isOnline()) {
            return Result.failure(OfflineException("Offline — showing cached Sales Invoices from this device."))
        }
        return runCatching {
            val trimmed = searchQuery.trim()
            val orFilters = if (trimmed.isNotBlank()) {
                val like = "%$trimmed%"
                ErpNextClientFactory.encodeFilters(
                    listOf(
                        listOf("Sales Invoice", "name", "like", like),
                        listOf("Sales Invoice", "customer_name", "like", like),
                        listOf("Sales Invoice", "customer", "like", like),
                        listOf("Sales Invoice", "status", "like", like)
                    )
                )
            } else {
                null
            }
            val list = api.listSalesInvoices(orFilters = orFilters, limit = 50).data
                .filter { it.name.isNotBlank() }
                .distinctBy { it.name }
            logSync("Sales Invoice DocType", "Loaded ${list.size} Sales Invoice(s) from ERPNext.", true)
            list
        }.onFailure { err ->
            logSync("Sales Invoice DocType", err.safeMessage(), false)
        }.recoverCatching { err ->
            throw IllegalStateException(err.safeMessage(), err)
        }
    }

    /**
     * Fetches Delivery Note DocType records directly from Frappe ERPNext.
     */
    suspend fun fetchErpDeliveryNotes(searchQuery: String = ""): Result<List<ErpDeliveryNoteDto>> {
        if (!ErpNextConfig.isConfigured) {
            return Result.failure(IllegalStateException("ERPNext credentials not configured."))
        }
        if (!isOnline()) {
            return Result.failure(OfflineException("Offline — showing cached Delivery Notes from this device."))
        }
        return runCatching {
            val trimmed = searchQuery.trim()
            val orFilters = if (trimmed.isNotBlank()) {
                val like = "%$trimmed%"
                ErpNextClientFactory.encodeFilters(
                    listOf(
                        listOf("Delivery Note", "name", "like", like),
                        listOf("Delivery Note", "customer_name", "like", like),
                        listOf("Delivery Note", "customer", "like", like),
                        listOf("Delivery Note", "status", "like", like),
                        listOf("Delivery Note", "transporter_name", "like", like),
                        listOf("Delivery Note", "lr_no", "like", like)
                    )
                )
            } else {
                null
            }
            val list = api.listDeliveryNotes(orFilters = orFilters, limit = 50).data
                .filter { it.name.isNotBlank() }
                .distinctBy { it.name }
            logSync("Delivery Note DocType", "Loaded ${list.size} Delivery Note(s) from ERPNext.", true)
            list
        }.onFailure { err ->
            logSync("Delivery Note DocType", err.safeMessage(), false)
        }.recoverCatching { err ->
            throw IllegalStateException(err.safeMessage(), err)
        }
    }

    /**
     * Fetches Customer DocType records directly from Frappe ERPNext.
     * When a search query is given, searches Customer name/ID/mobile AND linked Contact phone/mobile numbers.
     */
    suspend fun fetchErpCustomers(searchQuery: String = ""): Result<List<CustomerSearchCandidate>> {
        if (!ErpNextConfig.isConfigured) {
            return Result.failure(IllegalStateException("ERPNext credentials not configured."))
        }
        if (!isOnline()) {
            return Result.failure(OfflineException("Offline — showing cached Customers saved on this device."))
        }
        return runCatching {
            val trimmed = searchQuery.trim()
            val candidates = if (trimmed.isNotBlank()) {
                findRemoteCustomersByQuery(trimmed).map { toSearchCandidate(it) }
            } else {
                api.listCustomers(limit = 50).data
                    .filter { it.name.isNotBlank() }
                    .distinctBy { it.name }
                    .map { dto ->
                        CustomerSearchCandidate(
                            erpCustomerName = dto.name,
                            fullName = dto.customerName.ifBlank { dto.name },
                            phoneNumber = dto.mobileNo.orEmpty(),
                            mobileNumber = dto.mobileNo.orEmpty(),
                            email = dto.emailId,
                            contactName = dto.primaryContact,
                            customerGroup = dto.customerGroup,
                            territory = dto.territory,
                            primaryAddressName = dto.primaryAddress,
                            addressSummary = Formatters.stripHtmlToSingleLine(dto.primaryAddressDisplay),
                            fromErpNext = true
                        )
                    }
            }
            // Cache customers with phone numbers locally for instant offline access
            val now = System.currentTimeMillis()
            candidates.forEach { cand ->
                val bestPhone = cand.mobileNumber.ifBlank { cand.phoneNumber }
                if (bestPhone.isNotBlank()) {
                    dao.upsertCustomer(
                        CustomerEntity(
                            phoneNumber = bestPhone,
                            erpCustomerName = cand.erpCustomerName,
                            fullName = cand.fullName,
                            email = cand.email,
                            erpAddressName = cand.primaryAddressName,
                            addressLine1 = cand.addressSummary,
                            addressLine2 = "",
                            city = "",
                            state = "",
                            postalCode = "",
                            country = "India",
                            lastSyncedAt = now
                        )
                    )
                }
            }
            logSync("Customer DocType", "Loaded ${candidates.size} Customer(s) from ERPNext.", true)
            candidates
        }.onFailure { err ->
            logSync("Customer DocType", err.safeMessage(), false)
        }.recoverCatching { err ->
            throw IllegalStateException(err.safeMessage(), err)
        }
    }

    private suspend fun fetchRemoteSalesOrderCount(filters: String?): Int? {
        return try {
            api.getDocCount(doctype = "Sales Order", filters = filters).message?.takeIf { it >= 0 }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Paginates through ERPNext Sales Order list results for the given filter tuple JSON.
     * Automatically falls back across 3 field tiers if optional/HTML fields are restricted or slow,
     * and never terminates early when Frappe caps page lengths (e.g. 20 or 50 rows per page)
     * or returns joined child-table rows.
     */
    private suspend fun fetchSalesOrderPages(
        filters: String?,
        maxOrders: Int = 2000,
        expectedServerCount: Int? = null
    ): List<ErpSalesOrderDto> {
        val pageSize = 100
        val collectedByName = LinkedHashMap<String, ErpSalesOrderDto>()
        var offset = 0
        var fieldTier = 0 // 0 = full, 1 = core (no large HTML fields), 2 = minimal
        var previousPageNames: List<String>? = null
        val maxOffsetGuard = maxOrders * 5

        while (collectedByName.size < maxOrders && offset < maxOffsetGuard) {
            val page = fetchSingleSalesOrderPage(
                filters = filters,
                offset = offset,
                limit = pageSize,
                startTier = fieldTier
            ).let { (rows, usedTier) ->
                fieldTier = usedTier
                rows
            }

            if (page.isEmpty()) break

            val currentPageNames = page.map { it.name }
            // Guard against a proxy/server ignoring limit_start and repeating the exact same page
            if (currentPageNames == previousPageNames) break
            previousPageNames = currentPageNames

            for (dto in page) {
                if (dto.name.isNotBlank() && !collectedByName.containsKey(dto.name)) {
                    collectedByName[dto.name] = dto
                }
            }

            offset += page.size

            // Stop immediately only if we have a verified server count and reached it on a short page
            if (expectedServerCount != null &&
                expectedServerCount > 0 &&
                collectedByName.size >= expectedServerCount &&
                page.size < pageSize
            ) {
                break
            }
        }

        return collectedByName.values.toList()
    }

    private suspend fun fetchSingleSalesOrderPage(
        filters: String?,
        offset: Int,
        limit: Int,
        startTier: Int
    ): Pair<List<ErpSalesOrderDto>, Int> {
        var tier = startTier
        var lastError: Exception? = null
        while (tier <= 2) {
            try {
                val data = when (tier) {
                    0 -> api.listSalesOrders(
                        filters = filters,
                        limitStart = offset,
                        limit = limit
                    ).data
                    1 -> api.listSalesOrders(
                        fields = CORE_SALES_ORDER_FIELDS,
                        filters = filters,
                        limitStart = offset,
                        limit = limit
                    ).data
                    else -> api.listSalesOrders(
                        fields = MINIMAL_SALES_ORDER_FIELDS,
                        filters = filters,
                        limitStart = offset,
                        limit = limit
                    ).data
                }
                return data to tier
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Exception) {
                lastError = err
                tier++
            }
        }
        throw lastError ?: IllegalStateException("Unable to fetch Sales Orders from ERPNext.")
    }

    private suspend fun collectSalesOrdersForProject(
        projectId: String,
        collected: LinkedHashMap<String, Pair<ErpSalesOrderDto, String?>>,
        maxOrdersPerProject: Int
    ): Int? {
        val headerFilters = ErpNextClientFactory.encodeFilters(
            listOf(listOf("Sales Order", "project", "=", projectId))
        )
        val headerCount = fetchRemoteSalesOrderCount(headerFilters)

        // 1. Orders linked via header Sales Order.project
        fetchSalesOrderPages(
            filters = headerFilters,
            maxOrders = maxOrdersPerProject,
            expectedServerCount = headerCount
        ).forEach { dto ->
            if (dto.name.isNotBlank()) {
                collected[dto.name] = dto to projectId
            }
        }

        // 2. Orders linked via child table Sales Order Item.project (common in ERPNext workflows)
        val itemFilters = ErpNextClientFactory.encodeFilters(
            listOf(listOf("Sales Order Item", "project", "=", projectId))
        )
        try {
            fetchSalesOrderPages(
                filters = itemFilters,
                maxOrders = maxOrdersPerProject,
                expectedServerCount = null
            ).forEach { dto ->
                if (dto.name.isNotBlank() && !collected.containsKey(dto.name)) {
                    collected[dto.name] = dto to projectId
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            // Child-table filter may be restricted on some Frappe roles; header query already succeeded
        }

        // 3. Fallback: if Project display name differs from Project ID, check orders referencing project_name
        val projectEntity = dao.getProjectByName(projectId)
        val altProjectTitle = projectEntity?.projectName?.trim()
        if (!altProjectTitle.isNullOrBlank() && !altProjectTitle.equals(projectId, ignoreCase = true)) {
            val altFilters = ErpNextClientFactory.encodeFilters(
                listOf(listOf("Sales Order", "project", "=", altProjectTitle))
            )
            try {
                fetchSalesOrderPages(
                    filters = altFilters,
                    maxOrders = maxOrdersPerProject,
                    expectedServerCount = null
                ).forEach { dto ->
                    if (dto.name.isNotBlank() && !collected.containsKey(dto.name)) {
                        collected[dto.name] = dto to projectId
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                // Ignore optional title-match fallback errors
            }
        }

        return headerCount
    }

    /**
     * Pulls Sales Orders from Frappe ERPNext into the local Room cache.
     * When [projectFilters] is non-empty, specifically queries ERPNext for all Sales Orders
     * linked to those selected project(s) (both header and line-item links) with full pagination
     * and atomic Room persistence so none are missed or truncated.
     */
    suspend fun pullSalesOrdersFromErpNext(
        customerFilter: String? = null,
        projectFilters: Set<String> = emptySet()
    ): Result<SalesOrderPullResult> {
        if (!ErpNextConfig.isConfigured) {
            return Result.failure(IllegalStateException("ERPNext credentials not configured."))
        }
        if (!isOnline()) {
            return Result.failure(OfflineException("No internet connection — showing cached Sales Orders."))
        }
        return try {
            val cleanedCustomer = customerFilter?.trim()?.takeIf { it.isNotBlank() }
            val cleanedProjects = projectFilters
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()

            val collected = LinkedHashMap<String, Pair<ErpSalesOrderDto, String?>>()
            var serverCountSum: Int? = null

            when {
                cleanedCustomer != null -> {
                    val filters = ErpNextClientFactory.encodeFilters(
                        listOf(listOf("Sales Order", "customer", "=", cleanedCustomer))
                    )
                    val remoteCount = fetchRemoteSalesOrderCount(filters)
                    serverCountSum = remoteCount
                    fetchSalesOrderPages(
                        filters = filters,
                        maxOrders = 500,
                        expectedServerCount = remoteCount
                    ).forEach { dto ->
                        if (dto.name.isNotBlank()) collected[dto.name] = dto to null
                    }
                }
                cleanedProjects.size == 1 -> {
                    val projectId = cleanedProjects.first()
                    serverCountSum = collectSalesOrdersForProject(
                        projectId = projectId,
                        collected = collected,
                        maxOrdersPerProject = 2000
                    )
                }
                cleanedProjects.size > 1 -> {
                    if (cleanedProjects.size <= 6) {
                        var sum = 0
                        var anyCount = false
                        for (projectId in cleanedProjects) {
                            val c = collectSalesOrdersForProject(
                                projectId = projectId,
                                collected = collected,
                                maxOrdersPerProject = 1500
                            )
                            if (c != null) {
                                sum += c
                                anyCount = true
                            }
                        }
                        serverCountSum = if (anyCount) sum else null
                    } else {
                        val inFilters = ErpNextClientFactory.encodeFilters(
                            listOf(listOf("Sales Order", "project", "in", cleanedProjects))
                        )
                        val remoteCount = fetchRemoteSalesOrderCount(inFilters)
                        serverCountSum = remoteCount
                        val batch = runCatching {
                            fetchSalesOrderPages(
                                filters = inFilters,
                                maxOrders = 2000,
                                expectedServerCount = remoteCount
                            )
                        }.getOrDefault(emptyList())
                        if (batch.isNotEmpty()) {
                            batch.forEach { dto ->
                                if (dto.name.isNotBlank()) collected[dto.name] = dto to null
                            }
                            val itemInFilters = ErpNextClientFactory.encodeFilters(
                                listOf(listOf("Sales Order Item", "project", "in", cleanedProjects))
                            )
                            runCatching {
                                fetchSalesOrderPages(filters = itemInFilters, maxOrders = 2000)
                            }.getOrDefault(emptyList()).forEach { dto ->
                                if (dto.name.isNotBlank() && !collected.containsKey(dto.name)) {
                                    collected[dto.name] = dto to null
                                }
                            }
                        } else {
                            for (projectId in cleanedProjects) {
                                runCatching {
                                    collectSalesOrdersForProject(
                                        projectId = projectId,
                                        collected = collected,
                                        maxOrdersPerProject = 1000
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    val remoteCount = fetchRemoteSalesOrderCount(filters = null)
                    serverCountSum = remoteCount
                    fetchSalesOrderPages(
                        filters = null,
                        maxOrders = 2000,
                        expectedServerCount = remoteCount
                    ).forEach { dto ->
                        if (dto.name.isNotBlank()) collected[dto.name] = dto to null
                    }
                }
            }

            val now = System.currentTimeMillis()
            val currencyByErpName = HashMap<String, String>(collected.size)
            val upserted = withContext(NonCancellable) {
                val existingByErpName = dao.getAllSyncedOrders()
                    .mapNotNull { entity -> entity.erpOrderName?.let { it to entity } }
                    .toMap()
                val toUpdate = ArrayList<SalesOrderEntity>()
                val toInsert = ArrayList<SalesOrderEntity>()

                for ((_, pair) in collected) {
                    val (dto, fallbackProjectId) = pair
                    val existing = existingByErpName[dto.name]
                    val mapped = buildRemoteSalesOrderEntity(
                        dto = dto,
                        existing = existing,
                        now = now,
                        fallbackProject = fallbackProjectId
                    )
                    if (existing != null) {
                        toUpdate.add(mapped)
                    } else {
                        toInsert.add(mapped)
                    }
                    currencyByErpName[dto.name] = dto.currency?.takeIf { it.isNotBlank() } ?: "INR"
                }

                dao.applyRemoteSalesOrdersBatch(toUpdate = toUpdate, toInsert = toInsert)
                    .map { (localId, erpName) ->
                        Triple(localId, erpName, currencyByErpName[erpName] ?: "INR")
                    }
            }

            // Hydrate linked Sales Invoices & Delivery Notes for the most recent orders
            for ((localId, erpOrderName, currency) in upserted.take(10)) {
                val syncedInvoices = runCatching {
                    syncAssociatedDocumentsForOrder(
                        orderLocalId = localId,
                        erpOrderName = erpOrderName,
                        fallbackCurrency = currency
                    )
                }.getOrDefault(emptyList())
                if (syncedInvoices.isNotEmpty()) {
                    reconcileOrderPaidFromInvoices(localId, syncedInvoices)
                }
            }

            val count = upserted.size
            val resolvedServerTotal = serverCountSum?.let { maxOf(it, count) }
            val serverCountNote = resolvedServerTotal?.let { " (ERPNext total: $it)" }.orEmpty()
            logSync(
                "Pull Sales Orders",
                when {
                    cleanedCustomer != null ->
                        "Loaded $count order(s)$serverCountNote with linked invoices & delivery notes for $cleanedCustomer."
                    cleanedProjects.size == 1 ->
                        "Synced $count Sales Order(s)$serverCountNote for project ${cleanedProjects.first()}."
                    cleanedProjects.size > 1 ->
                        "Synced $count Sales Order(s)$serverCountNote across ${cleanedProjects.size} selected projects."
                    else ->
                        "Synced $count Sales Order(s)$serverCountNote from ERPNext."
                },
                true
            )
            Result.success(
                SalesOrderPullResult(
                    syncedCount = count,
                    serverTotalCount = resolvedServerTotal
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            logSync("Pull Sales Orders", err.safeMessage(), false)
            Result.failure(IllegalStateException(err.safeMessage(), err))
        }
    }

    private fun buildRemoteSalesOrderEntity(
        dto: ErpSalesOrderDto,
        existing: SalesOrderEntity?,
        now: Long,
        fallbackProject: String? = null
    ): SalesOrderEntity {
        val grandTotal = Formatters.roundMoney(dto.grandTotal ?: existing?.grandTotal ?: 0.0)
        val subtotal = Formatters.roundMoney(
            dto.total?.takeIf { it > 0.0 }
                ?: dto.netTotal
                ?: existing?.subtotal
                ?: grandTotal
        )
        val discountAmount = Formatters.roundMoney(dto.discountAmount ?: existing?.discountAmount ?: 0.0)
        val discountPercent = Formatters.roundMoney(
            dto.additionalDiscountPercentage
                ?: existing?.discountPercent
                ?: if (subtotal > 0.0 && discountAmount > 0.0) (discountAmount / subtotal) * 100.0 else 0.0
        )
        val discountType = existing?.discountType
            ?: if ((dto.additionalDiscountPercentage ?: 0.0) > 0.0) DiscountType.PERCENTAGE.name else DiscountType.AMOUNT.name
        val netSubtotal = Formatters.roundMoney((subtotal - discountAmount).coerceAtLeast(0.0))
        val taxAmount = Formatters.roundMoney(dto.totalTaxes ?: existing?.taxAmount ?: (grandTotal - netSubtotal).coerceAtLeast(0.0))
        val remoteAdvance = Formatters.roundMoney(dto.advancePaid ?: 0.0)
        val existingPaid = existing?.paidAmount ?: 0.0
        val paidAmount = Formatters.roundMoney(maxOf(remoteAdvance, existingPaid).coerceAtMost(grandTotal))
        val pendingAmount = Formatters.roundMoney((grandTotal - paidAmount).coerceAtLeast(0.0))
        val perDelivered = (dto.perDelivered ?: existing?.perDelivered ?: 0.0).coerceIn(0.0, 100.0)
        val perBilled = (dto.perBilled ?: existing?.perBilled ?: 0.0).coerceIn(0.0, 100.0)
        val deliveryOption = parseDeliveryOptionFromTerms(dto.terms, existing?.deliveryOption)

        val paymentStatus = when {
            paidAmount > 0.0 && Formatters.isNearlyZero(pendingAmount) -> PaymentStatus.PAID
            paidAmount > 0.0 -> PaymentStatus.PARTIALLY_PAID
            existing?.paymentStatus == PaymentStatus.AWAITING_GATEWAY.name -> PaymentStatus.AWAITING_GATEWAY
            else -> PaymentStatus.UNPAID
        }

        val mappedOrderStatus = mapErpOrderStatus(dto.status, existing?.orderStatus)
        val addressText = Formatters.stripHtmlToSingleLine(dto.shippingAddress ?: dto.addressDisplay)
        val phoneText = dto.contactMobile?.takeIf { it.isNotBlank() }
            ?: dto.contactPhone?.takeIf { it.isNotBlank() }
            ?: existing?.customerPhone
            ?: ""

        if (existing != null) {
            return existing.copy(
                customerName = dto.customerName?.takeIf { it.isNotBlank() } ?: existing.customerName,
                erpCustomerName = dto.customer?.takeIf { it.isNotBlank() } ?: existing.erpCustomerName,
                customerPhone = phoneText,
                erpAddressName = dto.shippingAddressName?.takeIf { it.isNotBlank() }
                    ?: dto.customerAddress?.takeIf { it.isNotBlank() }
                    ?: existing.erpAddressName,
                addressLine1 = existing.addressLine1.ifBlank { addressText },
                deliveryDate = dto.deliveryDate?.takeIf { it.isNotBlank() } ?: existing.deliveryDate,
                deliveryOption = deliveryOption,
                project = dto.project?.takeIf { it.isNotBlank() }
                    ?: fallbackProject?.takeIf { it.isNotBlank() }
                    ?: existing.project,
                subtotal = subtotal,
                discountType = discountType,
                discountPercent = discountPercent,
                discountAmount = discountAmount,
                taxAmount = taxAmount,
                grandTotal = grandTotal,
                paidAmount = paidAmount,
                pendingAmount = pendingAmount,
                perDelivered = perDelivered,
                perBilled = perBilled,
                currency = dto.currency?.takeIf { it.isNotBlank() } ?: existing.currency,
                orderStatus = mappedOrderStatus,
                paymentStatus = paymentStatus.name,
                syncStatus = SyncStatus.SYNCED.name,
                syncError = null,
                lastSyncedAt = now,
                lastPaymentCheckedAt = now,
                updatedAt = now
            )
        }

        val createdAtMillis = Formatters.parseFrappeTimestamp(dto.creation, dto.transactionDate)
        return SalesOrderEntity(
            erpOrderName = dto.name,
            customerPhone = phoneText,
            customerName = dto.customerName?.takeIf { it.isNotBlank() }
                ?: dto.customer?.takeIf { it.isNotBlank() }
                ?: "ERPNext Customer",
            erpCustomerName = dto.customer,
            erpAddressName = dto.shippingAddressName ?: dto.customerAddress,
            addressLine1 = addressText,
            addressLine2 = "",
            city = "",
            state = "",
            postalCode = "",
            country = "",
            deliveryDate = dto.deliveryDate ?: dto.transactionDate ?: Formatters.todayIsoDate(),
            deliveryOption = deliveryOption,
            project = dto.project?.takeIf { it.isNotBlank() }
                ?: fallbackProject?.takeIf { it.isNotBlank() },
            notes = "",
            subtotal = subtotal,
            discountType = discountType,
            discountPercent = discountPercent,
            discountAmount = discountAmount,
            taxRatePercent = if (netSubtotal > 0.0 && taxAmount > 0.0) {
                Formatters.roundMoney((taxAmount / netSubtotal) * 100.0)
            } else {
                0.0
            },
            taxAmount = taxAmount,
            grandTotal = grandTotal,
            paidAmount = paidAmount,
            pendingAmount = pendingAmount,
            perDelivered = perDelivered,
            perBilled = perBilled,
            currency = dto.currency?.takeIf { it.isNotBlank() } ?: "INR",
            orderStatus = mappedOrderStatus,
            paymentStatus = paymentStatus.name,
            syncStatus = SyncStatus.SYNCED.name,
            syncError = null,
            lastSyncedAt = now,
            lastPaymentCheckedAt = now,
            createdAt = createdAtMillis,
            updatedAt = now
        )
    }

    /**
     * Fetches associated Frappe ERPNext Sales Invoices (linked via Sales Invoice Item.sales_order)
     * and Delivery Notes (linked via Delivery Note Item.against_sales_order) for a Sales Order.
     */
    private suspend fun syncAssociatedDocumentsForOrder(
        orderLocalId: Long,
        erpOrderName: String,
        fallbackCurrency: String
    ): List<SalesInvoiceEntity> {
        val now = System.currentTimeMillis()

        val invoiceFilters = ErpNextClientFactory.encodeFilters(
            listOf(listOf("Sales Invoice Item", "sales_order", "=", erpOrderName))
        )
        val remoteInvoices = runCatching {
            api.listSalesInvoices(filters = invoiceFilters).data
        }.getOrNull()

        val syncedInvoices = if (remoteInvoices != null) {
            val entities = remoteInvoices
                .filter { it.name.isNotBlank() }
                .distinctBy { it.name }
                .map { dto ->
                    SalesInvoiceEntity(
                        orderLocalId = orderLocalId,
                        erpInvoiceName = dto.name,
                        postingDate = dto.postingDate.orEmpty(),
                        dueDate = dto.dueDate.orEmpty(),
                        status = dto.status?.takeIf { it.isNotBlank() } ?: when (dto.docStatus) {
                            0 -> "Draft"
                            2 -> "Cancelled"
                            else -> "Submitted"
                        },
                        grandTotal = Formatters.roundMoney(dto.grandTotal ?: 0.0),
                        outstandingAmount = Formatters.roundMoney(dto.outstandingAmount ?: 0.0),
                        currency = dto.currency?.takeIf { it.isNotBlank() } ?: fallbackCurrency,
                        lastSyncedAt = now
                    )
                }
            dao.deleteInvoicesForOrder(orderLocalId)
            if (entities.isNotEmpty()) {
                dao.insertInvoices(entities)
            }
            entities
        } else {
            emptyList()
        }

        val dnFilters = ErpNextClientFactory.encodeFilters(
            listOf(listOf("Delivery Note Item", "against_sales_order", "=", erpOrderName))
        )
        val remoteDeliveryNotes = runCatching {
            api.listDeliveryNotes(filters = dnFilters).data
        }.getOrNull()

        if (remoteDeliveryNotes != null) {
            val dnEntities = remoteDeliveryNotes
                .filter { it.name.isNotBlank() }
                .distinctBy { it.name }
                .map { dto ->
                    DeliveryNoteEntity(
                        orderLocalId = orderLocalId,
                        erpDeliveryNoteName = dto.name,
                        postingDate = dto.postingDate.orEmpty(),
                        status = dto.status?.takeIf { it.isNotBlank() } ?: when (dto.docStatus) {
                            0 -> "Draft"
                            2 -> "Cancelled"
                            else -> "Submitted"
                        },
                        totalQty = dto.totalQty ?: 0.0,
                        grandTotal = Formatters.roundMoney(dto.grandTotal ?: 0.0),
                        currency = dto.currency?.takeIf { it.isNotBlank() } ?: fallbackCurrency,
                        transporterName = dto.transporterName?.trim().orEmpty(),
                        trackingNumber = dto.lrNo?.trim().orEmpty(),
                        dispatchDate = dto.lrDate?.trim().orEmpty(),
                        lastSyncedAt = now
                    )
                }
            dao.deleteDeliveryNotesForOrder(orderLocalId)
            if (dnEntities.isNotEmpty()) {
                dao.insertDeliveryNotes(dnEntities)
            }
        }

        return syncedInvoices
    }

    private suspend fun reconcileOrderPaidFromInvoices(
        orderLocalId: Long,
        invoices: List<SalesInvoiceEntity>
    ) {
        val invoicePaidSum = computePaidSumFromInvoices(invoices)
        if (invoicePaidSum <= 0.0) return
        val order = dao.getOrderWithDetails(orderLocalId)?.order ?: return
        if (invoicePaidSum <= order.paidAmount + 0.01) return
        val paidAmount = Formatters.roundMoney(invoicePaidSum.coerceAtMost(order.grandTotal))
        val pendingAmount = Formatters.roundMoney((order.grandTotal - paidAmount).coerceAtLeast(0.0))
        val paymentStatus = when {
            paidAmount > 0.0 && Formatters.isNearlyZero(pendingAmount) -> PaymentStatus.PAID
            paidAmount > 0.0 -> PaymentStatus.PARTIALLY_PAID
            else -> runCatching { PaymentStatus.valueOf(order.paymentStatus) }.getOrDefault(PaymentStatus.UNPAID)
        }
        dao.updateOrder(
            order.copy(
                paidAmount = paidAmount,
                pendingAmount = pendingAmount,
                paymentStatus = paymentStatus.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    private fun computePaidSumFromInvoices(invoices: List<SalesInvoiceEntity>): Double {
        return Formatters.roundMoney(
            invoices
                .filter {
                    !it.status.equals("Cancelled", ignoreCase = true) &&
                        !it.status.equals("Draft", ignoreCase = true)
                }
                .sumOf { (it.grandTotal - it.outstandingAmount).coerceAtLeast(0.0) }
        )
    }

    private fun parseDeliveryOptionFromTerms(terms: String?, fallback: String?): String {
        val plain = Formatters.stripHtmlToSingleLine(terms)
        if (plain.isNotBlank()) {
            val matched = DeliveryOption.entries.firstOrNull { option ->
                plain.contains(option.displayName, ignoreCase = true) ||
                    plain.contains(option.name, ignoreCase = true)
            }
            if (matched != null) return matched.name
        }
        return fallback ?: DeliveryOption.STANDARD_COURIER.name
    }

    private fun buildTermsWithDeliveryOption(deliveryOptionName: String, notes: String): String {
        val option = runCatching { DeliveryOption.valueOf(deliveryOptionName) }
            .getOrDefault(DeliveryOption.STANDARD_COURIER)
        return buildString {
            append("Delivery Option: ${option.displayName} (${option.subtitle})")
            if (notes.isNotBlank()) {
                append("\nNotes: ${notes.trim()}")
            }
        }
    }

    private fun mapErpOrderStatus(rawStatus: String?, fallback: String?): String {
        return when (rawStatus?.trim()?.lowercase()) {
            "draft" -> OrderStatus.DRAFT.name
            "completed", "closed" -> OrderStatus.COMPLETED.name
            "cancelled" -> OrderStatus.CANCELLED.name
            "to bill" -> OrderStatus.TO_BILL.name
            "to deliver and bill", "to deliver" -> OrderStatus.TO_DELIVER_AND_BILL.name
            else -> fallback ?: OrderStatus.CONFIRMED.name
        }
    }

    suspend fun bookSalesOrder(draft: OrderBookingDraft): OrderBookingResult {
        val now = System.currentTimeMillis()
        val subtotal = Formatters.roundMoney(draft.items.sumOf { it.amount })
        val discountAmount = when (draft.discountType) {
            DiscountType.PERCENTAGE -> Formatters.roundMoney(
                subtotal * (draft.discountPercent.coerceIn(0.0, 100.0) / 100.0)
            )
            DiscountType.AMOUNT -> Formatters.roundMoney(draft.discountAmount.coerceIn(0.0, subtotal))
        }
        val discountPercent = when (draft.discountType) {
            DiscountType.PERCENTAGE -> Formatters.roundMoney(draft.discountPercent.coerceIn(0.0, 100.0))
            DiscountType.AMOUNT -> if (subtotal > 0.0) {
                Formatters.roundMoney((discountAmount / subtotal) * 100.0)
            } else {
                0.0
            }
        }
        val netSubtotal = Formatters.roundMoney((subtotal - discountAmount).coerceAtLeast(0.0))
        val taxAmount = Formatters.roundMoney(netSubtotal * (draft.taxRatePercent / 100.0))
        val grandTotal = Formatters.roundMoney(netSubtotal + taxAmount)

        val effectivePaymentAmount = when (draft.paymentPlan) {
            PaymentPlanType.FULL -> grandTotal
            PaymentPlanType.PART_PAYMENT -> Formatters.roundMoney(draft.paymentAmount.coerceIn(0.0, grandTotal))
            PaymentPlanType.PAY_LATER -> 0.0
        }

        val isSettledLocally = effectivePaymentAmount > 0.0 && draft.markReferenceSettledNow
        val initialPaid = if (isSettledLocally) effectivePaymentAmount else 0.0
        val initialPending = Formatters.roundMoney((grandTotal - initialPaid).coerceAtLeast(0.0))
        val initialPaymentStatus = when {
            effectivePaymentAmount <= 0.0 -> PaymentStatus.UNPAID
            isSettledLocally && Formatters.isNearlyZero(initialPending) -> PaymentStatus.PAID
            isSettledLocally -> PaymentStatus.PARTIALLY_PAID
            else -> PaymentStatus.AWAITING_GATEWAY
        }

        // Persist customer locally for instant repeat phone lookup
        dao.upsertCustomer(
            CustomerEntity(
                phoneNumber = draft.customerPhone,
                erpCustomerName = draft.erpCustomerName,
                fullName = draft.customerName.trim(),
                email = draft.customerEmail.trim().ifBlank { null },
                erpAddressName = draft.erpAddressName,
                addressLine1 = draft.addressLine1.trim(),
                addressLine2 = draft.addressLine2.trim(),
                city = draft.city.trim(),
                state = draft.state.trim(),
                postalCode = draft.postalCode.trim(),
                country = draft.country.trim().ifBlank { "India" },
                lastSyncedAt = now
            )
        )

        val orderId = dao.insertOrder(
            SalesOrderEntity(
                erpOrderName = null,
                customerPhone = draft.customerPhone,
                customerName = draft.customerName.trim(),
                erpCustomerName = draft.erpCustomerName,
                erpAddressName = draft.erpAddressName,
                addressLine1 = draft.addressLine1.trim(),
                addressLine2 = draft.addressLine2.trim(),
                city = draft.city.trim(),
                state = draft.state.trim(),
                postalCode = draft.postalCode.trim(),
                country = draft.country.trim().ifBlank { "India" },
                deliveryDate = draft.deliveryDate.ifBlank { Formatters.defaultDeliveryIsoDate(draft.deliveryOption.defaultLeadDays) },
                deliveryOption = draft.deliveryOption.name,
                project = draft.project?.trim()?.ifBlank { null },
                notes = draft.notes.trim(),
                subtotal = subtotal,
                discountType = draft.discountType.name,
                discountPercent = discountPercent,
                discountAmount = discountAmount,
                taxRatePercent = draft.taxRatePercent,
                taxAmount = taxAmount,
                grandTotal = grandTotal,
                paidAmount = initialPaid,
                pendingAmount = initialPending,
                currency = draft.currency,
                orderStatus = OrderStatus.CONFIRMED.name,
                paymentStatus = initialPaymentStatus.name,
                syncStatus = SyncStatus.PENDING_SYNC.name,
                syncError = null,
                lastSyncedAt = null,
                lastPaymentCheckedAt = null,
                createdAt = now,
                updatedAt = now
            )
        )

        dao.insertOrderItems(
            draft.items.map { item ->
                SalesOrderItemEntity(
                    orderLocalId = orderId,
                    itemCode = item.itemCode,
                    itemName = item.itemName,
                    uom = item.uom,
                    quantity = item.quantity,
                    rate = item.rate,
                    amount = item.amount
                )
            }
        )

        var createdTxId: Long? = null
        if (effectivePaymentAmount > 0.0) {
            val generatedRef = draft.gatewayReference.trim().ifBlank {
                "OP-${UUID.randomUUID().toString().take(8).uppercase()}"
            }
            createdTxId = dao.insertPaymentTransaction(
                PaymentTransactionEntity(
                    orderLocalId = orderId,
                    erpPaymentEntryName = null,
                    erpPaymentRequestName = null,
                    gatewayName = draft.gateway.displayName,
                    gatewayCheckoutUrl = null,
                    gatewayReference = generatedRef,
                    amount = effectivePaymentAmount,
                    status = if (isSettledLocally) PaymentTxStatus.CAPTURED.name else PaymentTxStatus.INITIATED.name,
                    isPartPayment = draft.paymentPlan == PaymentPlanType.PART_PAYMENT,
                    syncStatus = SyncStatus.PENDING_SYNC.name,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }

        if (!ErpNextConfig.isConfigured) {
            return OrderBookingResult(
                orderLocalId = orderId,
                syncedToErpNext = false,
                erpOrderName = null,
                checkoutUrl = null,
                message = "Order saved locally and queued for Frappe ERPNext sync once secrets are configured."
            )
        }

        if (!isOnline()) {
            logSync("Offline Queue", "Order #$orderId saved locally; will sync automatically when online.", true)
            return OrderBookingResult(
                orderLocalId = orderId,
                syncedToErpNext = false,
                erpOrderName = null,
                checkoutUrl = null,
                message = "No internet — Sales Order saved locally and queued to sync automatically when online."
            )
        }

        return syncOrderToErpNext(orderId, createdTxId, draft.gateway)
    }

    suspend fun syncOrderToErpNext(
        orderLocalId: Long,
        targetPaymentTxId: Long? = null,
        preferredGateway: PaymentGateway = PaymentGateway.RAZORPAY
    ): OrderBookingResult {
        val details = dao.getOrderWithDetails(orderLocalId)
            ?: return OrderBookingResult(orderLocalId, false, null, null, "Order not found.")

        if (!ErpNextConfig.isConfigured) {
            return OrderBookingResult(
                orderLocalId = orderLocalId,
                syncedToErpNext = false,
                erpOrderName = details.order.erpOrderName,
                checkoutUrl = null,
                message = "Configure ERPNext secrets in AI Studio to synchronize."
            )
        }

        if (!isOnline()) {
            return OrderBookingResult(
                orderLocalId = orderLocalId,
                syncedToErpNext = false,
                erpOrderName = details.order.erpOrderName,
                checkoutUrl = null,
                message = "No internet connection — order remains queued and will sync automatically when online."
            )
        }

        var order = details.order
        dao.updateOrder(order.copy(syncStatus = SyncStatus.SYNCING.name, syncError = null))

        return runCatching {
            // 1. Ensure Customer & linked Contact exist in ERPNext
            val erpCustomerName = order.erpCustomerName?.takeIf { it.isNotBlank() } ?: run {
                val existingMatch = findRemoteCustomerByPhone(order.customerPhone)
                if (existingMatch != null) {
                    existingMatch.customer.name
                } else {
                    val createdCustomerName = api.createCustomer(
                        CreateErpCustomerRequest(
                            customerName = order.customerName,
                            mobileNo = order.customerPhone
                        )
                    ).data?.name ?: order.customerName

                    // Create linked Contact so future Contact-based phone lookups find this Customer
                    runCatching {
                        api.createContact(
                            CreateErpContactRequest(
                                firstName = order.customerName,
                                mobileNo = order.customerPhone,
                                phone = order.customerPhone,
                                phoneNos = listOf(
                                    ErpContactPhoneDto(
                                        phone = order.customerPhone,
                                        isPrimaryPhone = 1,
                                        isPrimaryMobileNo = 1
                                    )
                                ),
                                links = listOf(
                                    ErpDynamicLinkDto(
                                        linkDoctype = "Customer",
                                        linkName = createdCustomerName
                                    )
                                )
                            )
                        )
                    }
                    createdCustomerName
                }
            }

            // 2. Ensure Shipping Address in ERPNext
            val erpAddressName = order.erpAddressName?.takeIf { it.isNotBlank() } ?: run {
                runCatching {
                    api.createAddress(
                        CreateErpAddressRequest(
                            addressTitle = "${order.customerName} - Shipping",
                            addressLine1 = order.addressLine1,
                            addressLine2 = order.addressLine2.ifBlank { null },
                            city = order.city,
                            state = order.state.ifBlank { null },
                            pincode = order.postalCode.ifBlank { null },
                            country = order.country.ifBlank { "India" },
                            phone = order.customerPhone,
                            links = listOf(ErpDynamicLinkDto(linkName = erpCustomerName))
                        )
                    ).data?.name
                }.getOrNull()
            }

            val resolvedCompany = resolveEffectiveCompany(projectName = order.project)

            // 3. Create Sales Order in ERPNext if not already created
            val erpOrderName = order.erpOrderName?.takeIf { it.isNotBlank() } ?: run {
                val hasDiscount = order.discountAmount > 0.0
                val isPercentDiscount = order.discountType == DiscountType.PERCENTAGE.name
                val buildRequest: (String?) -> CreateSalesOrderRequest = { targetCompany ->
                    CreateSalesOrderRequest(
                        customer = erpCustomerName,
                        company = targetCompany?.takeIf { !ErpNextConfig.isPlaceholderCompany(it) },
                        project = order.project?.takeIf { it.isNotBlank() },
                        deliveryDate = order.deliveryDate,
                        shippingAddressName = erpAddressName,
                        customerAddress = erpAddressName,
                        poNo = "APP-${order.localId}",
                        terms = buildTermsWithDeliveryOption(order.deliveryOption, order.notes),
                        applyDiscountOn = if (hasDiscount) "Net Total" else null,
                        additionalDiscountPercentage = if (hasDiscount && isPercentDiscount && order.discountPercent > 0.0) {
                            order.discountPercent
                        } else {
                            null
                        },
                        discountAmount = if (hasDiscount && !isPercentDiscount) {
                            order.discountAmount
                        } else {
                            null
                        },
                        items = details.items.map { item ->
                            CreateSalesOrderItemRequest(
                                itemCode = item.itemCode,
                                itemName = item.itemName,
                                qty = item.quantity,
                                rate = item.rate,
                                deliveryDate = order.deliveryDate
                            )
                        }
                    )
                }

                val created = try {
                    api.createSalesOrder(buildRequest(resolvedCompany)).data
                } catch (firstErr: Exception) {
                    val errMsg = firstErr.safeMessage().lowercase()
                    val isCompanyError = errMsg.contains("company") && (
                        errMsg.contains("could not find") ||
                            errMsg.contains("not found") ||
                            errMsg.contains("locate") ||
                            errMsg.contains("does not exist") ||
                            errMsg.contains("mandatory")
                        )
                    if (!isCompanyError) throw firstErr

                    // Clear potentially stale cached company, force-refresh from ERPNext, and retry once
                    sessionManager?.updateDefaultCompany(null) ?: ErpNextConfig.updateResolvedCompany(null)
                    val refreshedCompany = resolveEffectiveCompany(
                        projectName = order.project,
                        forceRefresh = true
                    )
                    val retryCompany = if (refreshedCompany != null && !refreshedCompany.equals(resolvedCompany, ignoreCase = true)) {
                        refreshedCompany
                    } else {
                        null // Let ERPNext fall back to Global Defaults default_company
                    }
                    api.createSalesOrder(buildRequest(retryCompany)).data
                } ?: throw IllegalStateException("ERPNext did not return a Sales Order ID.")
                created.name
            }

            val paymentCompany = resolvedCompany ?: ErpNextConfig.apiCompany
            var checkoutUrl: String? = null
            val paymentsToSync = dao.getPaymentsForOrder(orderLocalId)
                .filter { it.syncStatus != SyncStatus.SYNCED.name }

            for (tx in paymentsToSync) {
                val gateway = PaymentGateway.entries.firstOrNull { it.displayName == tx.gatewayName }
                    ?: preferredGateway

                if (tx.status == PaymentTxStatus.CAPTURED.name) {
                    val entry = api.createPaymentEntry(
                        CreatePaymentEntryRequest(
                            party = erpCustomerName,
                            company = paymentCompany,
                            paidAmount = tx.amount,
                            receivedAmount = tx.amount,
                            modeOfPayment = gateway.erpModeOfPayment,
                            referenceNo = tx.gatewayReference,
                            referenceDate = Formatters.todayIsoDate(),
                            references = listOf(
                                ErpPaymentReferenceDto(
                                    referenceName = erpOrderName,
                                    allocatedAmount = tx.amount
                                )
                            )
                        )
                    ).data
                    dao.updatePaymentTransaction(
                        tx.copy(
                            erpPaymentEntryName = entry?.name,
                            syncStatus = SyncStatus.SYNCED.name,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                } else if (tx.status == PaymentTxStatus.INITIATED.name) {
                    val reqDto = api.makePaymentRequest(
                        docName = erpOrderName,
                        party = erpCustomerName,
                        paymentGatewayAccount = gateway.erpGatewayAccount,
                        grandTotal = tx.amount
                    ).message
                    val safeUrl = ErpNextConfig.resolveSafeCheckoutUrl(reqDto?.paymentUrl)
                    if (targetPaymentTxId == null || tx.id == targetPaymentTxId) {
                        checkoutUrl = safeUrl
                    }
                    dao.updatePaymentTransaction(
                        tx.copy(
                            erpPaymentRequestName = reqDto?.name,
                            gatewayCheckoutUrl = safeUrl,
                            syncStatus = SyncStatus.SYNCED.name,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }

            val now = System.currentTimeMillis()
            order = order.copy(
                erpOrderName = erpOrderName,
                erpCustomerName = erpCustomerName,
                erpAddressName = erpAddressName,
                orderStatus = OrderStatus.TO_DELIVER_AND_BILL.name,
                syncStatus = SyncStatus.SYNCED.name,
                syncError = null,
                lastSyncedAt = now,
                lastPaymentCheckedAt = now,
                updatedAt = now
            )
            dao.updateOrder(order)
            logSync("Sales Order Sync", "Synced $erpOrderName to Frappe ERPNext.", true)

            OrderBookingResult(
                orderLocalId = orderLocalId,
                syncedToErpNext = true,
                erpOrderName = erpOrderName,
                checkoutUrl = checkoutUrl,
                message = if (checkoutUrl != null) {
                    "Synced $erpOrderName — secure gateway checkout ready."
                } else {
                    "Sales Order $erpOrderName synced to Frappe ERPNext."
                }
            )
        }.getOrElse { err ->
            val isConnectivityDrop = !isOnline() || NetworkErrorMapper.isConnectivityError(err)
            val cleanErr = err.safeMessage()
            dao.updateOrder(
                order.copy(
                    syncStatus = if (isConnectivityDrop) SyncStatus.PENDING_SYNC.name else SyncStatus.SYNC_ERROR.name,
                    syncError = if (isConnectivityDrop) "Waiting for internet connection" else cleanErr,
                    updatedAt = System.currentTimeMillis()
                )
            )
            logSync("Sales Order Sync", "Order #${order.localId}: $cleanErr", false)
            OrderBookingResult(
                orderLocalId = orderLocalId,
                syncedToErpNext = false,
                erpOrderName = order.erpOrderName,
                checkoutUrl = null,
                message = if (isConnectivityDrop) {
                    "No internet — saved locally and queued to sync automatically when back online."
                } else {
                    "Saved locally. Sync error: $cleanErr"
                }
            )
        }
    }

    suspend fun addInstallmentPayment(
        orderLocalId: Long,
        amount: Double,
        gateway: PaymentGateway,
        gatewayReference: String,
        markSettledNow: Boolean
    ): PaymentActionResult {
        val details = dao.getOrderWithDetails(orderLocalId)
            ?: return PaymentActionResult(false, null, "Order not found.")
        val order = details.order
        val clampedAmount = Formatters.roundMoney(amount)
        if (clampedAmount <= 0.0) {
            return PaymentActionResult(false, null, "Enter a valid payment amount greater than zero.")
        }
        if (clampedAmount > order.pendingAmount + 0.01) {
            return PaymentActionResult(false, null, "Amount exceeds remaining balance.")
        }

        val now = System.currentTimeMillis()
        val ref = gatewayReference.trim().ifBlank {
            "PAY-${UUID.randomUUID().toString().take(8).uppercase()}"
        }
        val isPart = !Formatters.isNearlyZero(order.pendingAmount - clampedAmount)
        val txId = dao.insertPaymentTransaction(
            PaymentTransactionEntity(
                orderLocalId = orderLocalId,
                erpPaymentEntryName = null,
                erpPaymentRequestName = null,
                gatewayName = gateway.displayName,
                gatewayCheckoutUrl = null,
                gatewayReference = ref,
                amount = clampedAmount,
                status = if (markSettledNow) PaymentTxStatus.CAPTURED.name else PaymentTxStatus.INITIATED.name,
                isPartPayment = isPart,
                syncStatus = SyncStatus.PENDING_SYNC.name,
                createdAt = now,
                updatedAt = now
            )
        )

        recalculateOrderPaymentTotals(orderLocalId)

        if (!ErpNextConfig.isConfigured || !isOnline()) {
            val offlineOnly = ErpNextConfig.isConfigured && !isOnline()
            return PaymentActionResult(
                success = true,
                checkoutUrl = null,
                message = when {
                    offlineOnly && markSettledNow ->
                        "No internet — payment recorded locally and queued to sync when back online."
                    offlineOnly ->
                        "No internet — payment request queued locally. Gateway link opens once online."
                    markSettledNow ->
                        "Payment recorded locally and queued to sync with ERPNext."
                    else ->
                        "Payment request queued. Configure ERPNext secrets to open live gateway checkout."
                }
            )
        }

        val syncRes = syncOrderToErpNext(orderLocalId, txId, gateway)
        recalculateOrderPaymentTotals(orderLocalId)
        return PaymentActionResult(
            success = syncRes.syncedToErpNext,
            checkoutUrl = syncRes.checkoutUrl,
            message = syncRes.message
        )
    }

    suspend fun markTransactionCaptured(orderLocalId: Long, txId: Long, referenceNo: String): PaymentActionResult {
        val payments = dao.getPaymentsForOrder(orderLocalId)
        val target = payments.firstOrNull { it.id == txId }
            ?: return PaymentActionResult(false, null, "Payment entry not found.")

        val updatedTx = target.copy(
            status = PaymentTxStatus.CAPTURED.name,
            gatewayReference = referenceNo.trim().ifBlank { target.gatewayReference },
            syncStatus = SyncStatus.PENDING_SYNC.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.updatePaymentTransaction(updatedTx)
        recalculateOrderPaymentTotals(orderLocalId)

        if (ErpNextConfig.isConfigured && isOnline()) {
            val res = syncOrderToErpNext(orderLocalId, txId)
            return PaymentActionResult(res.syncedToErpNext, res.checkoutUrl, res.message)
        }
        return PaymentActionResult(
            true,
            null,
            if (!isOnline() && ErpNextConfig.isConfigured) {
                "No internet — payment confirmed locally and queued to sync when online."
            } else {
                "Payment confirmed locally; queued for ERPNext sync."
            }
        )
    }

    suspend fun refreshOrderPaymentStatus(orderLocalId: Long): Result<SalesOrderEntity> {
        val details = dao.getOrderWithDetails(orderLocalId)
            ?: return Result.failure(IllegalArgumentException("Order not found."))
        val order = details.order
        val erpName = order.erpOrderName
            ?: return Result.failure(IllegalStateException("Order not synced to ERPNext yet."))
        if (!ErpNextConfig.isConfigured) {
            return Result.failure(IllegalStateException("ERPNext secrets not configured."))
        }
        if (!isOnline()) {
            return Result.failure(OfflineException("No internet — showing last synced status from this device."))
        }

        return runCatching {
            val remoteOrder = api.getSalesOrder(erpName).data
                ?: throw IllegalStateException("ERPNext returned empty Sales Order payload.")

            val now = System.currentTimeMillis()
            // Check any awaiting Payment Requests in ERPNext
            for (tx in details.payments) {
                val reqName = tx.erpPaymentRequestName
                if (!reqName.isNullOrBlank() && tx.status == PaymentTxStatus.INITIATED.name) {
                    val reqStatus = runCatching { api.getPaymentRequest(reqName).data?.status }.getOrNull()
                    if (reqStatus.equals("Paid", ignoreCase = true)) {
                        dao.updatePaymentTransaction(
                            tx.copy(
                                status = PaymentTxStatus.CAPTURED.name,
                                syncStatus = SyncStatus.SYNCED.name,
                                updatedAt = now
                            )
                        )
                    } else if (reqStatus.equals("Failed", ignoreCase = true) ||
                        reqStatus.equals("Cancelled", ignoreCase = true)
                    ) {
                        dao.updatePaymentTransaction(
                            tx.copy(
                                status = PaymentTxStatus.FAILED.name,
                                updatedAt = now
                            )
                        )
                    }
                }
            }

            // Hydrate line items from full ERPNext Sales Order doc (especially for pulled historical orders)
            val remoteItems = remoteOrder.items.orEmpty()
            if (remoteItems.isNotEmpty()) {
                dao.deleteItemsForOrder(orderLocalId)
                dao.insertOrderItems(
                    remoteItems.map { item ->
                        val qty = (item.qty ?: 1.0).toInt().coerceAtLeast(1)
                        val rate = Formatters.roundMoney(item.rate ?: 0.0)
                        val amount = Formatters.roundMoney(item.amount ?: (qty * rate))
                        SalesOrderItemEntity(
                            orderLocalId = orderLocalId,
                            itemCode = item.itemCode?.ifBlank { "ITEM" } ?: "ITEM",
                            itemName = item.itemName?.ifBlank { item.itemCode ?: "Item" } ?: "Item",
                            uom = item.uom?.ifBlank { item.stockUom ?: "Nos" } ?: "Nos",
                            quantity = qty,
                            rate = rate,
                            amount = amount
                        )
                    }
                )
            }

            // Pull ERPNext Payment Entries specifically referencing this Sales Order
            val refFilters = ErpNextClientFactory.encodeFilters(
                listOf(
                    listOf("Payment Entry Reference", "reference_name", "=", erpName),
                    listOf("Payment Entry", "docstatus", "=", 1)
                )
            )
            val remoteEntries = runCatching {
                api.listPaymentEntries(filters = refFilters).data
            }.getOrDefault(emptyList())
            for (entry in remoteEntries) {
                if (entry.name.isBlank()) continue
                val existing = dao.getPaymentByErpName(orderLocalId, entry.name)
                if (existing == null &&
                    (entry.referenceNo == null || details.payments.none { it.gatewayReference == entry.referenceNo })
                ) {
                    val paidAmt = entry.paidAmount ?: 0.0
                    if (paidAmt > 0.0) {
                        dao.insertPaymentTransaction(
                            PaymentTransactionEntity(
                                orderLocalId = orderLocalId,
                                erpPaymentEntryName = entry.name,
                                erpPaymentRequestName = null,
                                gatewayName = entry.modeOfPayment ?: "ERPNext Gateway",
                                gatewayCheckoutUrl = null,
                                gatewayReference = entry.referenceNo ?: entry.name,
                                amount = paidAmt,
                                status = PaymentTxStatus.CAPTURED.name,
                                isPartPayment = paidAmt < order.grandTotal - 0.01,
                                syncStatus = SyncStatus.SYNCED.name,
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                    }
                }
            }

            val resolvedCurrency = remoteOrder.currency?.ifBlank { order.currency } ?: order.currency
            val syncedInvoices = syncAssociatedDocumentsForOrder(
                orderLocalId = orderLocalId,
                erpOrderName = erpName,
                fallbackCurrency = resolvedCurrency
            )
            val invoicePaidSum = computePaidSumFromInvoices(syncedInvoices)

            val localCapturedSum = dao.getPaymentsForOrder(orderLocalId)
                .filter { it.status == PaymentTxStatus.CAPTURED.name }
                .sumOf { it.amount }
            val remoteAdvance = remoteOrder.advancePaid ?: 0.0
            val grandTotal = remoteOrder.grandTotal?.takeIf { it > 0.0 } ?: order.grandTotal
            val subtotal = Formatters.roundMoney(remoteOrder.netTotal ?: order.subtotal)
            val taxAmount = Formatters.roundMoney(remoteOrder.totalTaxes ?: order.taxAmount)
            val paidAmount = Formatters.roundMoney(
                maxOf(remoteAdvance, localCapturedSum, invoicePaidSum).coerceAtMost(grandTotal)
            )
            val pendingAmount = Formatters.roundMoney((grandTotal - paidAmount).coerceAtLeast(0.0))
            val hasAwaitingGateway = dao.getPaymentsForOrder(orderLocalId)
                .any { it.status == PaymentTxStatus.INITIATED.name }

            val paymentStatus = when {
                paidAmount > 0.0 && Formatters.isNearlyZero(pendingAmount) -> PaymentStatus.PAID
                paidAmount > 0.0 -> PaymentStatus.PARTIALLY_PAID
                hasAwaitingGateway -> PaymentStatus.AWAITING_GATEWAY
                else -> PaymentStatus.UNPAID
            }

            val mappedOrderStatus = mapErpOrderStatus(remoteOrder.status, order.orderStatus)
            val resolvedAddress = Formatters.stripHtmlToSingleLine(
                remoteOrder.shippingAddress ?: remoteOrder.addressDisplay
            )
            val resolvedPhone = remoteOrder.contactMobile?.takeIf { it.isNotBlank() }
                ?: remoteOrder.contactPhone?.takeIf { it.isNotBlank() }
                ?: order.customerPhone
            val resolvedDeliveryOption = parseDeliveryOptionFromTerms(remoteOrder.terms, order.deliveryOption)
            val perDelivered = (remoteOrder.perDelivered ?: order.perDelivered).coerceIn(0.0, 100.0)
            val perBilled = (remoteOrder.perBilled ?: order.perBilled).coerceIn(0.0, 100.0)

            val updatedOrder = order.copy(
                customerPhone = resolvedPhone,
                addressLine1 = order.addressLine1.ifBlank { resolvedAddress },
                deliveryOption = resolvedDeliveryOption,
                project = remoteOrder.project?.takeIf { it.isNotBlank() } ?: order.project,
                subtotal = subtotal,
                taxAmount = taxAmount,
                grandTotal = grandTotal,
                paidAmount = paidAmount,
                pendingAmount = pendingAmount,
                perDelivered = perDelivered,
                perBilled = perBilled,
                currency = resolvedCurrency,
                orderStatus = mappedOrderStatus,
                paymentStatus = paymentStatus.name,
                syncStatus = SyncStatus.SYNCED.name,
                syncError = null,
                lastPaymentCheckedAt = now,
                lastSyncedAt = now,
                updatedAt = now
            )
            dao.updateOrder(updatedOrder)
            logSync(
                "Payment Tracker",
                "$erpName: ${paymentStatus.label} (${Formatters.formatCurrency(paidAmount, updatedOrder.currency)} / ${Formatters.formatCurrency(grandTotal, updatedOrder.currency)})",
                true
            )
            updatedOrder
        }.onFailure { err ->
            logSync("Payment Tracker", "$erpName: ${err.safeMessage()}", false)
        }.recoverCatching { err ->
            throw IllegalStateException(err.safeMessage(), err)
        }
    }

    /**
     * Fetches ALL enabled non-group Warehouses from Frappe ERPNext using full pagination
     * so large warehouse lists or server-side page caps never truncate results.
     */
    suspend fun fetchEnabledWarehouses(): Result<List<ErpWarehouseDto>> {
        if (!ErpNextConfig.isConfigured) {
            return Result.failure(
                IllegalStateException("Configure Frappe ERPNext credentials or sign in to load enabled warehouses.")
            )
        }
        if (!isOnline()) {
            return Result.failure(
                OfflineException("No internet connection. Reconnect to load enabled ERPNext warehouses.")
            )
        }
        return runCatching {
            val allRaw = fetchAllWarehousesPaginated(filtersJson = null).ifEmpty {
                val enabledOnlyFilters = ErpNextClientFactory.encodeFilters(
                    listOf(listOf("Warehouse", "disabled", "=", 0))
                )
                fetchAllWarehousesPaginated(filtersJson = enabledOnlyFilters)
            }

            // Filter NULL-safely in Kotlin so rows where disabled/is_group are NULL in MariaDB are not lost
            val enabledWarehouses = allRaw.filter { it.name.isNotBlank() && (it.disabled ?: 0) == 0 }
            val leafEnabled = enabledWarehouses.filter { (it.isGroup ?: 0) == 0 }
            val finalWarehouses = (if (leafEnabled.isNotEmpty()) leafEnabled else enabledWarehouses)
                .sortedBy { (it.warehouseName?.takeIf { n -> n.isNotBlank() } ?: it.name).lowercase() }

            logSync(
                "Warehouse Lookup",
                "Loaded ${finalWarehouses.size} enabled warehouse(s) (${allRaw.size} total scanned) from ERPNext.",
                true
            )
            finalWarehouses
        }.onFailure { err ->
            logSync("Warehouse Lookup", err.safeMessage(), false)
        }.recoverCatching { err ->
            throw IllegalStateException(err.safeMessage(), err)
        }
    }

    private suspend fun fetchAllWarehousesPaginated(filtersJson: String?): List<ErpWarehouseDto> {
        val fieldTiers = listOf(
            "[\"name\",\"warehouse_name\",\"company\",\"warehouse_type\",\"is_group\",\"disabled\"]",
            "[\"name\",\"warehouse_name\",\"is_group\",\"disabled\"]",
            "[\"name\"]"
        )
        val expectedCount = runCatching {
            api.getDocCount(doctype = "Warehouse", filters = filtersJson).message
        }.getOrNull()

        var activeTierIndex = 0
        val collectedByName = LinkedHashMap<String, ErpWarehouseDto>()
        val requestedPageSize = 200
        var offset = 0
        var observedPageCap: Int? = null
        val maxPages = 100 // Safety ceiling: up to 20,000 warehouses

        for (pageIndex in 0 until maxPages) {
            var page: List<ErpWarehouseDto>? = null
            var lastError: Throwable? = null

            while (activeTierIndex < fieldTiers.size) {
                try {
                    page = api.listWarehouses(
                        fields = fieldTiers[activeTierIndex],
                        filters = filtersJson,
                        orderBy = "warehouse_name asc, name asc",
                        limitStart = offset,
                        limit = requestedPageSize
                    ).data
                    break
                } catch (err: Throwable) {
                    lastError = err
                    if (NetworkErrorMapper.isAuthenticationError(err) || NetworkErrorMapper.isConnectivityError(err)) {
                        throw err
                    }
                    activeTierIndex++
                }
            }

            if (page == null) {
                if (collectedByName.isNotEmpty()) break
                throw lastError ?: IllegalStateException("Unable to load warehouses from ERPNext.")
            }

            if (page.isEmpty()) break

            var addedInPage = 0
            for (wh in page) {
                if (wh.name.isNotBlank() && !collectedByName.containsKey(wh.name)) {
                    collectedByName[wh.name] = wh
                    addedInPage++
                }
            }

            // Guard against servers that ignore limit_start and repeat the same page
            if (addedInPage == 0) break

            offset += page.size

            if (expectedCount != null && expectedCount > 0 && collectedByName.size >= expectedCount) {
                break
            }

            if (pageIndex == 0) {
                observedPageCap = page.size
                // If expectedCount is known and already met, we broke above.
                // If page returned fewer than requestedPageSize and we don't know expectedCount,
                // keep probing one more page in case the server enforces a smaller page cap (e.g. 20 or 50).
                if (expectedCount == null && page.size < 20) {
                    break
                }
            } else {
                val cap = observedPageCap ?: requestedPageSize
                if (page.size < cap && (expectedCount == null || collectedByName.size >= expectedCount)) {
                    break
                }
            }
        }

        return collectedByName.values.toList()
    }

    /**
     * Creates and submits a Frappe ERPNext Delivery Note against the specified Sales Order
     * using the selected enabled source warehouse, then refreshes local fulfillment & DN records.
     */
    suspend fun createDeliveryNoteForOrder(
        orderLocalId: Long,
        sourceWarehouse: String,
        transporterName: String = "",
        lrNo: String = ""
    ): DeliveryNoteActionResult {
        val cleanWarehouse = sourceWarehouse.trim()
        if (cleanWarehouse.isBlank()) {
            return DeliveryNoteActionResult(false, null, "Select an enabled source warehouse first.")
        }
        if (!ErpNextConfig.isConfigured) {
            return DeliveryNoteActionResult(
                false,
                null,
                "Configure Frappe ERPNext credentials in AI Studio Secrets to create a Delivery Note."
            )
        }
        if (!isOnline()) {
            return DeliveryNoteActionResult(
                false,
                null,
                "No internet connection. Connect to Wi-Fi or mobile data to dispatch a Delivery Note on ERPNext."
            )
        }

        var details = dao.getOrderWithDetails(orderLocalId)
            ?: return DeliveryNoteActionResult(false, null, "Sales Order not found.")

        // Ensure Sales Order exists on ERPNext first
        var erpOrderName = details.order.erpOrderName?.takeIf { it.isNotBlank() }
        if (erpOrderName == null) {
            val syncRes = syncOrderToErpNext(orderLocalId)
            if (!syncRes.syncedToErpNext || syncRes.erpOrderName.isNullOrBlank()) {
                return DeliveryNoteActionResult(false, null, "Could not sync Sales Order first: ${syncRes.message}")
            }
            erpOrderName = syncRes.erpOrderName
            details = dao.getOrderWithDetails(orderLocalId) ?: details
        }

        val order = details.order
        val erpCustomer = order.erpCustomerName?.takeIf { it.isNotBlank() } ?: order.customerName

        return runCatching {
            val remoteOrder = api.getSalesOrder(erpOrderName).data
            val remoteItems = remoteOrder?.items.orEmpty()

            val dnItems: List<CreateDeliveryNoteItemRequest> = if (remoteItems.isNotEmpty()) {
                remoteItems.mapNotNull { rItem ->
                    val code = rItem.itemCode?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val totalQty = rItem.qty ?: 0.0
                    val deliveredQty = rItem.deliveredQty ?: 0.0
                    val remainingQty = Formatters.roundMoney((totalQty - deliveredQty).coerceAtLeast(0.0))
                    if (remainingQty <= 0.0) return@mapNotNull null
                    CreateDeliveryNoteItemRequest(
                        itemCode = code,
                        itemName = rItem.itemName?.ifBlank { code } ?: code,
                        qty = remainingQty,
                        rate = rItem.rate ?: 0.0,
                        warehouse = cleanWarehouse,
                        againstSalesOrder = erpOrderName,
                        soDetail = rItem.name?.takeIf { it.isNotBlank() }
                    )
                }
            } else {
                details.items.map { localItem ->
                    CreateDeliveryNoteItemRequest(
                        itemCode = localItem.itemCode,
                        itemName = localItem.itemName,
                        qty = localItem.quantity.toDouble(),
                        rate = localItem.rate,
                        warehouse = cleanWarehouse,
                        againstSalesOrder = erpOrderName,
                        soDetail = null
                    )
                }
            }

            if (dnItems.isEmpty()) {
                return@runCatching DeliveryNoteActionResult(
                    success = false,
                    erpDeliveryNoteName = null,
                    message = "All items on $erpOrderName are already delivered in ERPNext."
                )
            }

            val dnCompany = resolveEffectiveCompany(
                projectName = remoteOrder?.project?.takeIf { it.isNotBlank() } ?: order.project,
                preferredCompany = remoteOrder?.company
            )
            val created = api.createDeliveryNote(
                CreateDeliveryNoteRequest(
                    customer = remoteOrder?.customer?.takeIf { it.isNotBlank() } ?: erpCustomer,
                    company = dnCompany,
                    project = remoteOrder?.project?.takeIf { it.isNotBlank() } ?: order.project?.takeIf { it.isNotBlank() },
                    setWarehouse = cleanWarehouse,
                    shippingAddressName = remoteOrder?.shippingAddressName?.takeIf { it.isNotBlank() }
                        ?: order.erpAddressName?.takeIf { it.isNotBlank() },
                    transporterName = transporterName.trim().ifBlank { null },
                    lrNo = lrNo.trim().ifBlank { null },
                    docStatus = 1,
                    items = dnItems
                )
            ).data ?: throw IllegalStateException("ERPNext did not return a Delivery Note ID.")

            val now = System.currentTimeMillis()
            val totalQtyDispatched = dnItems.sumOf { it.qty }
            val estimatedTotal = Formatters.roundMoney(created.grandTotal ?: order.grandTotal)
            dao.insertDeliveryNotes(
                listOf(
                    DeliveryNoteEntity(
                        orderLocalId = orderLocalId,
                        erpDeliveryNoteName = created.name,
                        postingDate = created.postingDate?.ifBlank { Formatters.todayIsoDate() } ?: Formatters.todayIsoDate(),
                        status = created.status?.ifBlank { "To Bill" } ?: "To Bill",
                        totalQty = created.totalQty ?: totalQtyDispatched,
                        grandTotal = estimatedTotal,
                        currency = created.currency?.takeIf { it.isNotBlank() } ?: order.currency,
                        transporterName = created.transporterName?.trim().orEmpty().ifBlank { transporterName.trim() },
                        trackingNumber = created.lrNo?.trim().orEmpty().ifBlank { lrNo.trim() },
                        dispatchDate = created.lrDate?.trim().orEmpty().ifBlank { Formatters.todayIsoDate() },
                        lastSyncedAt = now
                    )
                )
            )

            // Refresh full Sales Order fulfillment %, status, and linked Delivery Notes from ERPNext
            runCatching { refreshOrderPaymentStatus(orderLocalId) }

            logSync(
                "Delivery Note",
                "Created ${created.name} for $erpOrderName from $cleanWarehouse.",
                true
            )
            DeliveryNoteActionResult(
                success = true,
                erpDeliveryNoteName = created.name,
                message = "Delivery Note ${created.name} created from $cleanWarehouse."
            )
        }.getOrElse { err ->
            val msg = err.safeMessage()
            logSync("Delivery Note", "$erpOrderName: $msg", false)
            DeliveryNoteActionResult(
                success = false,
                erpDeliveryNoteName = null,
                message = "Failed to create Delivery Note: $msg"
            )
        }
    }

    /**
     * Downloads the official Frappe ERPNext print-format PDF for a Sales Order or Delivery Note.
     * Returns null if unavailable so the caller can fall back to local PDF generation.
     */
    suspend fun downloadDocumentPdfBytes(doctype: String, erpDocName: String): ByteArray? {
        if (!ErpNextConfig.isConfigured || !isOnline() || erpDocName.isBlank()) return null
        return runCatching {
            val response = api.downloadDocumentPdf(doctype = doctype, name = erpDocName)
            if (!response.isSuccessful) return@runCatching null
            val bytes = response.body()?.bytes() ?: return@runCatching null
            val isPdf = bytes.size >= 4 &&
                bytes[0] == '%'.code.toByte() &&
                bytes[1] == 'P'.code.toByte() &&
                bytes[2] == 'D'.code.toByte() &&
                bytes[3] == 'F'.code.toByte()
            if (isPdf) bytes else null
        }.getOrNull()
    }

    suspend fun syncAllPendingAndRefresh(projectFilters: Set<String> = emptySet()): SyncBatchResult {
        if (!ErpNextConfig.isConfigured) {
            return SyncBatchResult(
                pushedOrders = 0,
                pulledOrders = 0,
                refreshedOrders = 0,
                catalogCount = dao.getCatalogCount(),
                errors = listOf("Add ERPNEXT_BASE_URL, ERPNEXT_API_KEY, and ERPNEXT_API_SECRET in AI Studio Secrets.")
            )
        }
        if (!isOnline()) {
            return SyncBatchResult(
                pushedOrders = 0,
                pulledOrders = 0,
                refreshedOrders = 0,
                catalogCount = dao.getCatalogCount(),
                errors = listOf("No internet connection. Queued orders will sync automatically when you are back online.")
            )
        }

        val errors = mutableListOf<String>()
        var pushed = 0
        var refreshed = 0

        val unsynced = dao.getUnsyncedOrders()
        for (order in unsynced) {
            val res = syncOrderToErpNext(order.localId)
            if (res.syncedToErpNext) pushed++ else errors.add(res.message)
        }

        val pulledRes = pullSalesOrdersFromErpNext(projectFilters = projectFilters)
        val pulledSummary = pulledRes.getOrElse {
            errors.add(it.safeMessage())
            SalesOrderPullResult(syncedCount = 0, serverTotalCount = null)
        }

        val activeSynced = dao.getActiveSyncedOrdersForPaymentTracking(limit = 15)
        for (order in activeSynced) {
            val res = refreshOrderPaymentStatus(order.localId)
            if (res.isSuccess) refreshed++ else errors.add(res.exceptionOrNull()?.safeMessage() ?: "Refresh failed")
        }

        runCatching { syncProjects() }

        val catalogRes = syncCatalogItems()
        val catalogCount = catalogRes.getOrElse {
            errors.add(it.safeMessage())
            dao.getCatalogCount()
        }

        return SyncBatchResult(
            pushedOrders = pushed,
            pulledOrders = pulledSummary.syncedCount,
            remoteOrderTotalCount = pulledSummary.serverTotalCount,
            refreshedOrders = refreshed,
            catalogCount = catalogCount,
            errors = errors
        )
    }

    private suspend fun recalculateOrderPaymentTotals(orderLocalId: Long) {
        val details = dao.getOrderWithDetails(orderLocalId) ?: return
        val order = details.order
        val captured = Formatters.roundMoney(
            details.payments
                .filter { it.status == PaymentTxStatus.CAPTURED.name }
                .sumOf { it.amount }
                .coerceAtMost(order.grandTotal)
        )
        val pending = Formatters.roundMoney((order.grandTotal - captured).coerceAtLeast(0.0))
        val hasInitiated = details.payments.any { it.status == PaymentTxStatus.INITIATED.name }
        val newStatus = when {
            captured > 0.0 && Formatters.isNearlyZero(pending) -> PaymentStatus.PAID
            captured > 0.0 -> PaymentStatus.PARTIALLY_PAID
            hasInitiated -> PaymentStatus.AWAITING_GATEWAY
            else -> PaymentStatus.UNPAID
        }
        dao.updateOrder(
            order.copy(
                paidAmount = captured,
                pendingAmount = pending,
                paymentStatus = newStatus.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun logSync(action: String, detail: String, isSuccess: Boolean) {
        dao.insertSyncLog(
            SyncLogEntity(
                action = action,
                detail = detail,
                isSuccess = isSuccess,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    private fun Throwable.safeMessage(): String = NetworkErrorMapper.toUserMessage(this)

    companion object {
        private const val CORE_SALES_ORDER_FIELDS =
            "[\"name\",\"customer\",\"customer_name\",\"project\",\"transaction_date\",\"delivery_date\",\"creation\",\"status\",\"total\",\"net_total\",\"grand_total\",\"advance_paid\",\"currency\",\"per_delivered\",\"per_billed\"]"

        private const val MINIMAL_SALES_ORDER_FIELDS =
            "[\"name\",\"customer\",\"customer_name\",\"project\",\"transaction_date\",\"delivery_date\",\"creation\",\"status\",\"grand_total\",\"currency\"]"
    }
}
