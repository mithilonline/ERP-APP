package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {

    // Projects (Events)
    @Query("SELECT * FROM projects ORDER BY projectName ASC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE name = :name LIMIT 1")
    suspend fun getProjectByName(name: String): ProjectEntity?

    @Query("DELETE FROM projects")
    suspend fun deleteAllProjects()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProjects(projects: List<ProjectEntity>)

    // Catalog Items
    @Query("SELECT * FROM catalog_items ORDER BY itemName ASC")
    fun observeCatalogItems(): Flow<List<CatalogItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCatalogItems(items: List<CatalogItemEntity>)

    @Query("SELECT COUNT(*) FROM catalog_items")
    suspend fun getCatalogCount(): Int

    // Customers
    @Query("SELECT * FROM customers WHERE phoneNumber = :phone LIMIT 1")
    suspend fun getCustomerByPhone(phone: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE phoneNumber LIKE :suffixPattern ORDER BY lastSyncedAt DESC LIMIT 1")
    suspend fun getCustomerByPhoneSuffix(suffixPattern: String): CustomerEntity?

    @Query(
        "SELECT * FROM customers " +
            "WHERE fullName LIKE :pattern OR erpCustomerName LIKE :pattern OR phoneNumber LIKE :pattern OR phoneNumber LIKE :digitPattern " +
            "ORDER BY lastSyncedAt DESC LIMIT 20"
    )
    suspend fun searchLocalCustomers(pattern: String, digitPattern: String): List<CustomerEntity>

    @Query("SELECT * FROM customers ORDER BY lastSyncedAt DESC LIMIT 50")
    fun observeRecentCustomers(): Flow<List<CustomerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity)

    // Sales Orders
    @Transaction
    @Query("SELECT * FROM sales_orders ORDER BY createdAt DESC")
    fun observeAllOrdersWithDetails(): Flow<List<OrderWithDetails>>

    @Transaction
    @Query("SELECT * FROM sales_orders WHERE localId = :localId LIMIT 1")
    fun observeOrderWithDetails(localId: Long): Flow<OrderWithDetails?>

    @Transaction
    @Query("SELECT * FROM sales_orders WHERE localId = :localId LIMIT 1")
    suspend fun getOrderWithDetails(localId: Long): OrderWithDetails?

    @Query("SELECT * FROM sales_orders WHERE erpOrderName = :erpName LIMIT 1")
    suspend fun getOrderByErpName(erpName: String): SalesOrderEntity?

    @Query("SELECT * FROM sales_orders WHERE erpOrderName IS NOT NULL")
    suspend fun getAllSyncedOrders(): List<SalesOrderEntity>

    @Transaction
    @Query("SELECT * FROM sales_orders WHERE erpCustomerName = :erpCustomerName OR customerPhone LIKE :phoneSuffixPattern ORDER BY createdAt DESC LIMIT 20")
    suspend fun getOrdersForCustomer(erpCustomerName: String, phoneSuffixPattern: String): List<OrderWithDetails>

    @Query("SELECT * FROM sales_orders WHERE syncStatus != :syncedStatus ORDER BY createdAt ASC")
    suspend fun getUnsyncedOrders(syncedStatus: String = SyncStatus.SYNCED.name): List<SalesOrderEntity>

    @Query("SELECT * FROM sales_orders WHERE erpOrderName IS NOT NULL AND paymentStatus != :paidStatus ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getActiveSyncedOrdersForPaymentTracking(
        paidStatus: String = PaymentStatus.PAID.name,
        limit: Int = 20
    ): List<SalesOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: SalesOrderEntity): Long

    @Update
    suspend fun updateOrder(order: SalesOrderEntity)

    @Transaction
    suspend fun applyRemoteSalesOrdersBatch(
        toUpdate: List<SalesOrderEntity>,
        toInsert: List<SalesOrderEntity>
    ): List<Pair<Long, String>> {
        val result = ArrayList<Pair<Long, String>>(toUpdate.size + toInsert.size)
        for (order in toUpdate) {
            updateOrder(order)
            order.erpOrderName?.let { result.add(order.localId to it) }
        }
        for (order in toInsert) {
            val insertedId = insertOrder(order)
            order.erpOrderName?.let { result.add(insertedId to it) }
        }
        return result
    }

    // Order Items
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrderItems(items: List<SalesOrderItemEntity>)

    @Query("DELETE FROM sales_order_items WHERE orderLocalId = :orderLocalId")
    suspend fun deleteItemsForOrder(orderLocalId: Long)

    // Payment Transactions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentTransaction(tx: PaymentTransactionEntity): Long

    @Update
    suspend fun updatePaymentTransaction(tx: PaymentTransactionEntity)

    @Query("SELECT * FROM payment_transactions WHERE orderLocalId = :orderLocalId ORDER BY createdAt DESC")
    suspend fun getPaymentsForOrder(orderLocalId: Long): List<PaymentTransactionEntity>

    @Query("SELECT * FROM payment_transactions WHERE orderLocalId = :orderLocalId AND erpPaymentEntryName = :erpEntryName LIMIT 1")
    suspend fun getPaymentByErpName(orderLocalId: Long, erpEntryName: String): PaymentTransactionEntity?

    // Associated Sales Invoices
    @Query("DELETE FROM sales_invoices WHERE orderLocalId = :orderLocalId")
    suspend fun deleteInvoicesForOrder(orderLocalId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(invoices: List<SalesInvoiceEntity>)

    // Associated Delivery Notes
    @Query("DELETE FROM delivery_notes WHERE orderLocalId = :orderLocalId")
    suspend fun deleteDeliveryNotesForOrder(orderLocalId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeliveryNotes(notes: List<DeliveryNoteEntity>)

    // Sync Logs
    @Query("SELECT * FROM sync_logs ORDER BY timestamp DESC LIMIT 30")
    fun observeSyncLogs(): Flow<List<SyncLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncLog(log: SyncLogEntity)

    // Multi-user logout cleanup
    @Query("DELETE FROM sales_orders")
    suspend fun deleteAllSalesOrders()

    @Query("DELETE FROM customers")
    suspend fun deleteAllCustomers()

    @Query("DELETE FROM catalog_items")
    suspend fun deleteAllCatalogItems()

    @Query("DELETE FROM sync_logs")
    suspend fun deleteAllSyncLogs()

    @Transaction
    suspend fun clearUserCachedData() {
        deleteAllSalesOrders()
        deleteAllCustomers()
        deleteAllProjects()
        deleteAllCatalogItems()
        deleteAllSyncLogs()
    }
}
