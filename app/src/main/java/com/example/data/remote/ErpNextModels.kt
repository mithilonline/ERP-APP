package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FrappeListResponse<T>(
    @Json(name = "data") val data: List<T> = emptyList()
)

@JsonClass(generateAdapter = true)
data class FrappeDocResponse<T>(
    @Json(name = "data") val data: T? = null
)

@JsonClass(generateAdapter = true)
data class FrappeMessageResponse<T>(
    @Json(name = "message") val message: T? = null
)

@JsonClass(generateAdapter = true)
data class FrappeLoginResponse(
    @Json(name = "message") val message: String? = null,
    @Json(name = "home_page") val homePage: String? = null,
    @Json(name = "full_name") val fullName: String? = null,
    @Json(name = "tmp_id") val tmpId: String? = null
)

@JsonClass(generateAdapter = true)
data class ErpCustomerDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "customer_name") val customerName: String = "",
    @Json(name = "customer_group") val customerGroup: String? = null,
    @Json(name = "territory") val territory: String? = null,
    @Json(name = "mobile_no") val mobileNo: String? = null,
    @Json(name = "email_id") val emailId: String? = null,
    @Json(name = "customer_primary_address") val primaryAddress: String? = null,
    @Json(name = "primary_address") val primaryAddressDisplay: String? = null,
    @Json(name = "customer_primary_contact") val primaryContact: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateErpCustomerRequest(
    @Json(name = "customer_name") val customerName: String,
    @Json(name = "customer_type") val customerType: String = "Individual",
    @Json(name = "mobile_no") val mobileNo: String,
    @Json(name = "email_id") val emailId: String? = null
)

@JsonClass(generateAdapter = true)
data class ErpContactPhoneDto(
    @Json(name = "phone") val phone: String = "",
    @Json(name = "is_primary_phone") val isPrimaryPhone: Int? = null,
    @Json(name = "is_primary_mobile_no") val isPrimaryMobileNo: Int? = null
)

@JsonClass(generateAdapter = true)
data class ErpContactDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null,
    @Json(name = "full_name") val fullName: String? = null,
    @Json(name = "email_id") val emailId: String? = null,
    @Json(name = "mobile_no") val mobileNo: String? = null,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "address") val address: String? = null,
    @Json(name = "phone_nos") val phoneNos: List<ErpContactPhoneDto>? = null,
    @Json(name = "links") val links: List<ErpDynamicLinkDto>? = null
)

@JsonClass(generateAdapter = true)
data class CreateErpContactRequest(
    @Json(name = "first_name") val firstName: String,
    @Json(name = "mobile_no") val mobileNo: String,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "email_id") val emailId: String? = null,
    @Json(name = "phone_nos") val phoneNos: List<ErpContactPhoneDto>,
    @Json(name = "links") val links: List<ErpDynamicLinkDto>
)

@JsonClass(generateAdapter = true)
data class ErpAddressDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "address_title") val addressTitle: String? = null,
    @Json(name = "address_line1") val addressLine1: String? = null,
    @Json(name = "address_line2") val addressLine2: String? = null,
    @Json(name = "city") val city: String? = null,
    @Json(name = "state") val state: String? = null,
    @Json(name = "pincode") val pincode: String? = null,
    @Json(name = "country") val country: String? = null,
    @Json(name = "phone") val phone: String? = null
)

@JsonClass(generateAdapter = true)
data class ErpDynamicLinkDto(
    @Json(name = "link_doctype") val linkDoctype: String = "Customer",
    @Json(name = "link_name") val linkName: String
)

@JsonClass(generateAdapter = true)
data class CreateErpAddressRequest(
    @Json(name = "address_title") val addressTitle: String,
    @Json(name = "address_type") val addressType: String = "Shipping",
    @Json(name = "address_line1") val addressLine1: String,
    @Json(name = "address_line2") val addressLine2: String? = null,
    @Json(name = "city") val city: String,
    @Json(name = "state") val state: String? = null,
    @Json(name = "pincode") val pincode: String? = null,
    @Json(name = "country") val country: String = "India",
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "links") val links: List<ErpDynamicLinkDto>
)

@JsonClass(generateAdapter = true)
data class ErpItemDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "item_code") val itemCode: String = "",
    @Json(name = "item_name") val itemName: String = "",
    @Json(name = "item_group") val itemGroup: String? = null,
    @Json(name = "standard_rate") val standardRate: Double? = null,
    @Json(name = "stock_uom") val stockUom: String? = null,
    @Json(name = "description") val description: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateSalesOrderItemRequest(
    @Json(name = "item_code") val itemCode: String,
    @Json(name = "item_name") val itemName: String,
    @Json(name = "qty") val qty: Int,
    @Json(name = "rate") val rate: Double,
    @Json(name = "delivery_date") val deliveryDate: String
)

@JsonClass(generateAdapter = true)
data class CreateSalesOrderRequest(
    @Json(name = "customer") val customer: String,
    @Json(name = "company") val company: String? = null,
    @Json(name = "project") val project: String? = null,
    @Json(name = "delivery_date") val deliveryDate: String,
    @Json(name = "shipping_address_name") val shippingAddressName: String? = null,
    @Json(name = "customer_address") val customerAddress: String? = null,
    @Json(name = "po_no") val poNo: String? = null,
    @Json(name = "terms") val terms: String? = null,
    @Json(name = "apply_discount_on") val applyDiscountOn: String? = null,
    @Json(name = "additional_discount_percentage") val additionalDiscountPercentage: Double? = null,
    @Json(name = "discount_amount") val discountAmount: Double? = null,
    @Json(name = "docstatus") val docStatus: Int = 1,
    @Json(name = "items") val items: List<CreateSalesOrderItemRequest>
)

@JsonClass(generateAdapter = true)
data class ErpSalesOrderItemDto(
    @Json(name = "name") val name: String? = null,
    @Json(name = "item_code") val itemCode: String? = null,
    @Json(name = "item_name") val itemName: String? = null,
    @Json(name = "qty") val qty: Double? = null,
    @Json(name = "delivered_qty") val deliveredQty: Double? = null,
    @Json(name = "rate") val rate: Double? = null,
    @Json(name = "amount") val amount: Double? = null,
    @Json(name = "uom") val uom: String? = null,
    @Json(name = "stock_uom") val stockUom: String? = null,
    @Json(name = "warehouse") val warehouse: String? = null
)

@JsonClass(generateAdapter = true)
data class ErpSalesOrderDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "customer") val customer: String? = null,
    @Json(name = "customer_name") val customerName: String? = null,
    @Json(name = "company") val company: String? = null,
    @Json(name = "project") val project: String? = null,
    @Json(name = "contact_mobile") val contactMobile: String? = null,
    @Json(name = "contact_phone") val contactPhone: String? = null,
    @Json(name = "contact_display") val contactDisplay: String? = null,
    @Json(name = "shipping_address_name") val shippingAddressName: String? = null,
    @Json(name = "customer_address") val customerAddress: String? = null,
    @Json(name = "shipping_address") val shippingAddress: String? = null,
    @Json(name = "address_display") val addressDisplay: String? = null,
    @Json(name = "transaction_date") val transactionDate: String? = null,
    @Json(name = "delivery_date") val deliveryDate: String? = null,
    @Json(name = "creation") val creation: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "total") val total: Double? = null,
    @Json(name = "additional_discount_percentage") val additionalDiscountPercentage: Double? = null,
    @Json(name = "discount_amount") val discountAmount: Double? = null,
    @Json(name = "net_total") val netTotal: Double? = null,
    @Json(name = "total_taxes_and_charges") val totalTaxes: Double? = null,
    @Json(name = "grand_total") val grandTotal: Double? = null,
    @Json(name = "advance_paid") val advancePaid: Double? = null,
    @Json(name = "currency") val currency: String? = null,
    @Json(name = "per_delivered") val perDelivered: Double? = null,
    @Json(name = "per_billed") val perBilled: Double? = null,
    @Json(name = "terms") val terms: String? = null,
    @Json(name = "items") val items: List<ErpSalesOrderItemDto>? = null
)

@JsonClass(generateAdapter = true)
data class ErpSalesInvoiceDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "customer") val customer: String? = null,
    @Json(name = "customer_name") val customerName: String? = null,
    @Json(name = "posting_date") val postingDate: String? = null,
    @Json(name = "due_date") val dueDate: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "grand_total") val grandTotal: Double? = null,
    @Json(name = "outstanding_amount") val outstandingAmount: Double? = null,
    @Json(name = "currency") val currency: String? = null,
    @Json(name = "docstatus") val docStatus: Int? = null
)

@JsonClass(generateAdapter = true)
data class ErpDeliveryNoteDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "customer") val customer: String? = null,
    @Json(name = "customer_name") val customerName: String? = null,
    @Json(name = "posting_date") val postingDate: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "total_qty") val totalQty: Double? = null,
    @Json(name = "grand_total") val grandTotal: Double? = null,
    @Json(name = "currency") val currency: String? = null,
    @Json(name = "transporter_name") val transporterName: String? = null,
    @Json(name = "lr_no") val lrNo: String? = null,
    @Json(name = "lr_date") val lrDate: String? = null,
    @Json(name = "docstatus") val docStatus: Int? = null
)

@JsonClass(generateAdapter = true)
data class ErpWarehouseDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "warehouse_name") val warehouseName: String? = null,
    @Json(name = "company") val company: String? = null,
    @Json(name = "warehouse_type") val warehouseType: String? = null,
    @Json(name = "is_group") val isGroup: Int? = null,
    @Json(name = "disabled") val disabled: Int? = null
)

@JsonClass(generateAdapter = true)
data class CreateDeliveryNoteItemRequest(
    @Json(name = "item_code") val itemCode: String,
    @Json(name = "item_name") val itemName: String,
    @Json(name = "qty") val qty: Double,
    @Json(name = "rate") val rate: Double,
    @Json(name = "warehouse") val warehouse: String,
    @Json(name = "against_sales_order") val againstSalesOrder: String,
    @Json(name = "so_detail") val soDetail: String? = null
)

@JsonClass(generateAdapter = true)
data class ErpCompanyDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "company_name") val companyName: String? = null,
    @Json(name = "default_currency") val defaultCurrency: String? = null,
    @Json(name = "abbr") val abbr: String? = null
)

@JsonClass(generateAdapter = true)
data class ErpProjectDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "project_name") val projectName: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "is_active") val isActive: String? = null,
    @Json(name = "company") val company: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateDeliveryNoteRequest(
    @Json(name = "customer") val customer: String,
    @Json(name = "company") val company: String? = null,
    @Json(name = "project") val project: String? = null,
    @Json(name = "set_warehouse") val setWarehouse: String,
    @Json(name = "shipping_address_name") val shippingAddressName: String? = null,
    @Json(name = "transporter_name") val transporterName: String? = null,
    @Json(name = "lr_no") val lrNo: String? = null,
    @Json(name = "docstatus") val docStatus: Int = 1,
    @Json(name = "items") val items: List<CreateDeliveryNoteItemRequest>
)

@JsonClass(generateAdapter = true)
data class ErpPaymentReferenceDto(
    @Json(name = "reference_doctype") val referenceDoctype: String = "Sales Order",
    @Json(name = "reference_name") val referenceName: String,
    @Json(name = "allocated_amount") val allocatedAmount: Double
)

@JsonClass(generateAdapter = true)
data class CreatePaymentEntryRequest(
    @Json(name = "payment_type") val paymentType: String = "Receive",
    @Json(name = "party_type") val partyType: String = "Customer",
    @Json(name = "party") val party: String,
    @Json(name = "company") val company: String? = null,
    @Json(name = "paid_amount") val paidAmount: Double,
    @Json(name = "received_amount") val receivedAmount: Double,
    @Json(name = "mode_of_payment") val modeOfPayment: String,
    @Json(name = "reference_no") val referenceNo: String,
    @Json(name = "reference_date") val referenceDate: String,
    @Json(name = "docstatus") val docStatus: Int = 1,
    @Json(name = "references") val references: List<ErpPaymentReferenceDto>
)

@JsonClass(generateAdapter = true)
data class ErpPaymentEntryDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "party") val party: String? = null,
    @Json(name = "paid_amount") val paidAmount: Double? = null,
    @Json(name = "mode_of_payment") val modeOfPayment: String? = null,
    @Json(name = "reference_no") val referenceNo: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "docstatus") val docStatus: Int? = null
)

@JsonClass(generateAdapter = true)
data class ErpPaymentRequestDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "status") val status: String? = null,
    @Json(name = "grand_total") val grandTotal: Double? = null,
    @Json(name = "payment_url") val paymentUrl: String? = null,
    @Json(name = "reference_name") val referenceName: String? = null
)
