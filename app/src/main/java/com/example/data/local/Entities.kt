package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class SyncStatus(val label: String) {
    SYNCED("Synced"),
    PENDING_SYNC("Queued for Sync"),
    SYNCING("Syncing…"),
    SYNC_ERROR("Sync Failed")
}

enum class PaymentStatus(val label: String) {
    UNPAID("Unpaid"),
    AWAITING_GATEWAY("Awaiting Gateway"),
    PARTIALLY_PAID("Part Paid"),
    PAID("Fully Paid"),
    FAILED("Payment Failed")
}

enum class OrderStatus(val label: String) {
    DRAFT("Draft"),
    CONFIRMED("Confirmed"),
    TO_DELIVER_AND_BILL("To Deliver & Bill"),
    TO_BILL("To Bill"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled")
}

enum class PaymentTxStatus(val label: String) {
    INITIATED("Awaiting Confirmation"),
    CAPTURED("Paid"),
    FAILED("Failed")
}

enum class PaymentGateway(
    val displayName: String,
    val erpModeOfPayment: String,
    val erpGatewayAccount: String,
    val subtitle: String
) {
    RAZORPAY(
        displayName = "Razorpay Checkout",
        erpModeOfPayment = "Razorpay",
        erpGatewayAccount = "Razorpay",
        subtitle = "Cards, UPI, Wallets & NetBanking via ERPNext"
    ),
    STRIPE(
        displayName = "Stripe Secure Pay",
        erpModeOfPayment = "Stripe",
        erpGatewayAccount = "Stripe",
        subtitle = "Credit/Debit Cards & Apple/Google Pay"
    ),
    PAYPAL(
        displayName = "PayPal Gateway",
        erpModeOfPayment = "PayPal",
        erpGatewayAccount = "PayPal",
        subtitle = "Express checkout & international cards"
    ),
    UPI_INSTANT(
        displayName = "UPI / Bank Transfer",
        erpModeOfPayment = "Wire Transfer",
        erpGatewayAccount = "Bank",
        subtitle = "Direct instant settlement with reference ID"
    )
}

enum class DeliveryOption(
    val displayName: String,
    val subtitle: String,
    val defaultLeadDays: Int
) {
    STANDARD_COURIER(
        displayName = "Standard Courier",
        subtitle = "2–4 business days · Tracked dispatch",
        defaultLeadDays = 3
    ),
    EXPRESS_DELIVERY(
        displayName = "Express Next-Day",
        subtitle = "Priority next-day courier delivery",
        defaultLeadDays = 1
    ),
    SAME_DAY_DISPATCH(
        displayName = "Same-Day Dispatch",
        subtitle = "Urgent local courier same day",
        defaultLeadDays = 0
    ),
    SELF_PICKUP(
        displayName = "Self-Pickup",
        subtitle = "Customer collects from store / warehouse",
        defaultLeadDays = 0
    ),
    SCHEDULED_FREIGHT(
        displayName = "Scheduled Freight",
        subtitle = "Bulk pallet or scheduled transport",
        defaultLeadDays = 5
    )
}

enum class DiscountType(val label: String) {
    PERCENTAGE("Percentage (%)"),
    AMOUNT("Flat Amount (₹)")
}

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val name: String,
    val projectName: String,
    val status: String,
    val isActive: String,
    val lastSyncedAt: Long
) {
    val displayLabel: String
        get() = projectName.ifBlank { name }
}

@Entity(tableName = "catalog_items")
data class CatalogItemEntity(
    @PrimaryKey val itemCode: String,
    val itemName: String,
    val itemGroup: String,
    val rate: Double,
    val uom: String,
    val description: String,
    val lastSyncedAt: Long
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val phoneNumber: String,
    val erpCustomerName: String?,
    val fullName: String,
    val email: String?,
    val erpAddressName: String?,
    val addressLine1: String,
    val addressLine2: String,
    val city: String,
    val state: String,
    val postalCode: String,
    val country: String,
    val lastSyncedAt: Long
)

@Entity(tableName = "sales_orders")
data class SalesOrderEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0L,
    val erpOrderName: String?,
    val customerPhone: String,
    val customerName: String,
    val erpCustomerName: String?,
    val erpAddressName: String?,
    val addressLine1: String,
    val addressLine2: String,
    val city: String,
    val state: String,
    val postalCode: String,
    val country: String,
    val deliveryDate: String,
    val deliveryOption: String = DeliveryOption.STANDARD_COURIER.name,
    val project: String? = null,
    val notes: String,
    val subtotal: Double,
    val discountType: String = DiscountType.PERCENTAGE.name,
    val discountPercent: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxRatePercent: Double,
    val taxAmount: Double,
    val grandTotal: Double,
    val paidAmount: Double,
    val pendingAmount: Double,
    val perDelivered: Double = 0.0,
    val perBilled: Double = 0.0,
    val currency: String,
    val orderStatus: String,
    val paymentStatus: String,
    val syncStatus: String,
    val syncError: String?,
    val lastSyncedAt: Long?,
    val lastPaymentCheckedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long
) {
    val formattedAddress: String
        get() = listOf(addressLine1, addressLine2, city, state, postalCode, country)
            .filter { it.isNotBlank() }
            .joinToString(", ")

    val displayOrderCode: String
        get() = erpOrderName ?: "LOCAL-SO-${localId.toString().padStart(4, '0')}"

    val paymentProgress: Float
        get() = if (grandTotal <= 0.0) 0f else (paidAmount / grandTotal).toFloat().coerceIn(0f, 1f)

    val isPendingDelivery: Boolean
        get() = orderStatus != OrderStatus.CANCELLED.name &&
            orderStatus != OrderStatus.COMPLETED.name &&
            orderStatus != OrderStatus.TO_BILL.name &&
            perDelivered < 99.9
}

@Entity(
    tableName = "sales_order_items",
    foreignKeys = [
        ForeignKey(
            entity = SalesOrderEntity::class,
            parentColumns = ["localId"],
            childColumns = ["orderLocalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("orderLocalId")]
)
data class SalesOrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderLocalId: Long,
    val itemCode: String,
    val itemName: String,
    val uom: String,
    val quantity: Int,
    val rate: Double,
    val amount: Double
)

@Entity(
    tableName = "payment_transactions",
    foreignKeys = [
        ForeignKey(
            entity = SalesOrderEntity::class,
            parentColumns = ["localId"],
            childColumns = ["orderLocalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("orderLocalId")]
)
data class PaymentTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderLocalId: Long,
    val erpPaymentEntryName: String?,
    val erpPaymentRequestName: String?,
    val gatewayName: String,
    val gatewayCheckoutUrl: String?,
    val gatewayReference: String,
    val amount: Double,
    val status: String,
    val isPartPayment: Boolean,
    val syncStatus: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "sales_invoices",
    foreignKeys = [
        ForeignKey(
            entity = SalesOrderEntity::class,
            parentColumns = ["localId"],
            childColumns = ["orderLocalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("orderLocalId")]
)
data class SalesInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderLocalId: Long,
    val erpInvoiceName: String,
    val postingDate: String,
    val dueDate: String,
    val status: String,
    val grandTotal: Double,
    val outstandingAmount: Double,
    val currency: String,
    val lastSyncedAt: Long
)

@Entity(
    tableName = "delivery_notes",
    foreignKeys = [
        ForeignKey(
            entity = SalesOrderEntity::class,
            parentColumns = ["localId"],
            childColumns = ["orderLocalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("orderLocalId")]
)
data class DeliveryNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderLocalId: Long,
    val erpDeliveryNoteName: String,
    val postingDate: String,
    val status: String,
    val totalQty: Double,
    val grandTotal: Double,
    val currency: String,
    val transporterName: String,
    val trackingNumber: String,
    val dispatchDate: String,
    val lastSyncedAt: Long
)

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val action: String,
    val detail: String,
    val isSuccess: Boolean,
    val timestamp: Long
)

data class OrderWithDetails(
    @Embedded val order: SalesOrderEntity,
    @Relation(
        parentColumn = "localId",
        entityColumn = "orderLocalId"
    )
    val items: List<SalesOrderItemEntity>,
    @Relation(
        parentColumn = "localId",
        entityColumn = "orderLocalId"
    )
    val payments: List<PaymentTransactionEntity>,
    @Relation(
        parentColumn = "localId",
        entityColumn = "orderLocalId"
    )
    val invoices: List<SalesInvoiceEntity> = emptyList(),
    @Relation(
        parentColumn = "localId",
        entityColumn = "orderLocalId"
    )
    val deliveryNotes: List<DeliveryNoteEntity> = emptyList()
)
