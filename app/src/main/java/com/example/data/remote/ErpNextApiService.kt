package com.example.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

/**
 * Frappe ERPNext REST API client interface covering authentication checks,
 * Customer/Address/Item master sync, Sales Order booking, Payment Entry allocation,
 * and integrated Payment Request gateway checkout links.
 */
interface ErpNextApiService {

    @FormUrlEncoded
    @POST("api/method/login")
    suspend fun login(
        @Field("usr") username: String,
        @Field("pwd") password: String
    ): Response<FrappeLoginResponse>

    @POST("api/method/logout")
    suspend fun logout(): Response<ResponseBody>

    @GET("api/method/frappe.auth.get_logged_user")
    suspend fun getLoggedUser(): FrappeMessageResponse<String>

    @GET("api/resource/Contact")
    suspend fun listContacts(
        @Query("fields") fields: String = "[\"name\",\"first_name\",\"last_name\",\"full_name\",\"email_id\",\"mobile_no\",\"phone\"]",
        @Query("filters") filters: String? = null,
        @Query("or_filters") orFilters: String? = null,
        @Query("limit_page_length") limit: Int = 20
    ): FrappeListResponse<ErpContactDto>

    @GET("api/resource/Contact/{name}")
    suspend fun getContact(
        @Path("name") name: String
    ): FrappeDocResponse<ErpContactDto>

    @POST("api/resource/Contact")
    suspend fun createContact(
        @Body request: CreateErpContactRequest
    ): FrappeDocResponse<ErpContactDto>

    @GET("api/resource/Customer")
    suspend fun listCustomers(
        @Query("fields") fields: String = "[\"name\",\"customer_name\",\"customer_group\",\"territory\",\"mobile_no\",\"email_id\",\"customer_primary_address\",\"primary_address\",\"customer_primary_contact\"]",
        @Query("filters") filters: String? = null,
        @Query("or_filters") orFilters: String? = null,
        @Query("order_by") orderBy: String = "modified desc",
        @Query("limit_page_length") limit: Int = 50
    ): FrappeListResponse<ErpCustomerDto>

    @GET("api/resource/Customer/{name}")
    suspend fun getCustomer(
        @Path("name") name: String
    ): FrappeDocResponse<ErpCustomerDto>

    @POST("api/resource/Customer")
    suspend fun createCustomer(
        @Body request: CreateErpCustomerRequest
    ): FrappeDocResponse<ErpCustomerDto>

    @GET("api/resource/Address")
    suspend fun listAddresses(
        @Query("fields") fields: String = "[\"name\",\"address_title\",\"address_line1\",\"address_line2\",\"city\",\"state\",\"pincode\",\"country\",\"phone\"]",
        @Query("filters") filters: String? = null,
        @Query("limit_page_length") limit: Int = 20
    ): FrappeListResponse<ErpAddressDto>

    @GET("api/resource/Address/{name}")
    suspend fun getAddress(
        @Path("name") name: String
    ): FrappeDocResponse<ErpAddressDto>

    @POST("api/resource/Address")
    suspend fun createAddress(
        @Body request: CreateErpAddressRequest
    ): FrappeDocResponse<ErpAddressDto>

    @GET("api/resource/Item")
    suspend fun listItems(
        @Query("fields") fields: String = "[\"name\",\"item_code\",\"item_name\",\"item_group\",\"standard_rate\",\"stock_uom\",\"description\"]",
        @Query("filters") filters: String = "[[\"Item\",\"disabled\",\"=\",0],[\"Item\",\"is_sales_item\",\"=\",1]]",
        @Query("limit_page_length") limit: Int = 100
    ): FrappeListResponse<ErpItemDto>

    @POST("api/resource/Sales Order")
    suspend fun createSalesOrder(
        @Body request: CreateSalesOrderRequest
    ): FrappeDocResponse<ErpSalesOrderDto>

    @GET("api/method/frappe.client.get_count")
    suspend fun getDocCount(
        @Query("doctype") doctype: String,
        @Query("filters") filters: String? = null
    ): FrappeMessageResponse<Int>

    @GET("api/resource/Sales Order")
    suspend fun listSalesOrders(
        @Query("fields") fields: String = "[\"name\",\"customer\",\"customer_name\",\"company\",\"project\",\"contact_mobile\",\"contact_display\",\"shipping_address_name\",\"shipping_address\",\"address_display\",\"transaction_date\",\"delivery_date\",\"creation\",\"status\",\"total\",\"additional_discount_percentage\",\"discount_amount\",\"net_total\",\"total_taxes_and_charges\",\"grand_total\",\"advance_paid\",\"currency\",\"per_delivered\",\"per_billed\",\"terms\"]",
        @Query("filters") filters: String? = null,
        @Query("or_filters") orFilters: String? = null,
        @Query("order_by") orderBy: String = "creation desc, name desc",
        @Query("limit_start") limitStart: Int = 0,
        @Query("limit_page_length") limit: Int = 100
    ): FrappeListResponse<ErpSalesOrderDto>

    @GET("api/resource/Sales Order/{name}")
    suspend fun getSalesOrder(
        @Path("name") name: String
    ): FrappeDocResponse<ErpSalesOrderDto>

    @GET("api/resource/Sales Invoice")
    suspend fun listSalesInvoices(
        @Query("fields") fields: String = "[\"name\",\"customer\",\"customer_name\",\"posting_date\",\"due_date\",\"status\",\"grand_total\",\"outstanding_amount\",\"currency\",\"docstatus\"]",
        @Query("filters") filters: String? = null,
        @Query("or_filters") orFilters: String? = null,
        @Query("order_by") orderBy: String = "posting_date desc",
        @Query("limit_page_length") limit: Int = 50
    ): FrappeListResponse<ErpSalesInvoiceDto>

    @GET("api/resource/Delivery Note")
    suspend fun listDeliveryNotes(
        @Query("fields") fields: String = "[\"name\",\"customer\",\"customer_name\",\"posting_date\",\"status\",\"total_qty\",\"grand_total\",\"currency\",\"transporter_name\",\"lr_no\",\"lr_date\",\"docstatus\"]",
        @Query("filters") filters: String? = null,
        @Query("or_filters") orFilters: String? = null,
        @Query("order_by") orderBy: String = "posting_date desc",
        @Query("limit_page_length") limit: Int = 50
    ): FrappeListResponse<ErpDeliveryNoteDto>

    @POST("api/resource/Delivery Note")
    suspend fun createDeliveryNote(
        @Body request: CreateDeliveryNoteRequest
    ): FrappeDocResponse<ErpDeliveryNoteDto>

    @GET("api/resource/Warehouse")
    suspend fun listWarehouses(
        @Query("fields") fields: String = "[\"name\",\"warehouse_name\",\"company\",\"warehouse_type\",\"is_group\",\"disabled\"]",
        @Query("filters") filters: String? = null,
        @Query("order_by") orderBy: String = "warehouse_name asc, name asc",
        @Query("limit_start") limitStart: Int = 0,
        @Query("limit_page_length") limit: Int = 200
    ): FrappeListResponse<ErpWarehouseDto>

    @GET("api/resource/Project")
    suspend fun listProjects(
        @Query("fields") fields: String = "[\"name\",\"project_name\",\"status\",\"is_active\",\"company\"]",
        @Query("filters") filters: String? = null,
        @Query("order_by") orderBy: String = "modified desc",
        @Query("limit_page_length") limit: Int = 100
    ): FrappeListResponse<ErpProjectDto>

    @GET("api/resource/Company")
    suspend fun listCompanies(
        @Query("fields") fields: String = "[\"name\",\"company_name\",\"default_currency\",\"abbr\"]",
        @Query("limit_page_length") limit: Int = 50
    ): FrappeListResponse<ErpCompanyDto>

    @GET("api/method/frappe.defaults.get_user_default")
    suspend fun getUserDefault(
        @Query("key") key: String = "company"
    ): FrappeMessageResponse<String>

    @Streaming
    @GET("api/method/frappe.utils.print_format.download_pdf")
    suspend fun downloadDocumentPdf(
        @Query("doctype") doctype: String,
        @Query("name") name: String,
        @Query("no_letterhead") noLetterhead: Int = 0
    ): Response<ResponseBody>

    @POST("api/resource/Payment Entry")
    suspend fun createPaymentEntry(
        @Body request: CreatePaymentEntryRequest
    ): FrappeDocResponse<ErpPaymentEntryDto>

    @GET("api/resource/Payment Entry")
    suspend fun listPaymentEntries(
        @Query("fields") fields: String = "[\"name\",\"party\",\"paid_amount\",\"mode_of_payment\",\"reference_no\",\"status\",\"docstatus\"]",
        @Query("filters") filters: String? = null,
        @Query("limit_page_length") limit: Int = 30
    ): FrappeListResponse<ErpPaymentEntryDto>

    @FormUrlEncoded
    @POST("api/method/erpnext.accounts.doctype.payment_request.payment_request.make_payment_request")
    suspend fun makePaymentRequest(
        @Field("dt") doctype: String = "Sales Order",
        @Field("dn") docName: String,
        @Field("party_type") partyType: String = "Customer",
        @Field("party") party: String,
        @Field("payment_gateway_account") paymentGatewayAccount: String? = null,
        @Field("grand_total") grandTotal: Double? = null,
        @Field("submit_doc") submitDoc: Int = 1,
        @Field("return_doc") returnDoc: Int = 1
    ): FrappeMessageResponse<ErpPaymentRequestDto>

    @GET("api/resource/Payment Request/{name}")
    suspend fun getPaymentRequest(
        @Path("name") name: String
    ): FrappeDocResponse<ErpPaymentRequestDto>
}
