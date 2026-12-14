package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProjectEntity::class,
        CatalogItemEntity::class,
        CustomerEntity::class,
        SalesOrderEntity::class,
        SalesOrderItemEntity::class,
        PaymentTransactionEntity::class,
        SalesInvoiceEntity::class,
        DeliveryNoteEntity::class,
        SyncLogEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun orderDao(): OrderDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE sales_orders ADD COLUMN deliveryOption TEXT NOT NULL DEFAULT 'STANDARD_COURIER'"
                )
                db.execSQL(
                    "ALTER TABLE sales_orders ADD COLUMN perDelivered REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE sales_orders ADD COLUMN perBilled REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sales_invoices (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        orderLocalId INTEGER NOT NULL,
                        erpInvoiceName TEXT NOT NULL,
                        postingDate TEXT NOT NULL,
                        dueDate TEXT NOT NULL,
                        status TEXT NOT NULL,
                        grandTotal REAL NOT NULL,
                        outstandingAmount REAL NOT NULL,
                        currency TEXT NOT NULL,
                        lastSyncedAt INTEGER NOT NULL,
                        FOREIGN KEY(orderLocalId) REFERENCES sales_orders(localId) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sales_invoices_orderLocalId ON sales_invoices(orderLocalId)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS delivery_notes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        orderLocalId INTEGER NOT NULL,
                        erpDeliveryNoteName TEXT NOT NULL,
                        postingDate TEXT NOT NULL,
                        status TEXT NOT NULL,
                        totalQty REAL NOT NULL,
                        grandTotal REAL NOT NULL,
                        currency TEXT NOT NULL,
                        transporterName TEXT NOT NULL,
                        trackingNumber TEXT NOT NULL,
                        dispatchDate TEXT NOT NULL,
                        lastSyncedAt INTEGER NOT NULL,
                        FOREIGN KEY(orderLocalId) REFERENCES sales_orders(localId) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_delivery_notes_orderLocalId ON delivery_notes(orderLocalId)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE sales_orders ADD COLUMN discountType TEXT NOT NULL DEFAULT 'PERCENTAGE'"
                )
                db.execSQL(
                    "ALTER TABLE sales_orders ADD COLUMN discountPercent REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE sales_orders ADD COLUMN discountAmount REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sales_orders ADD COLUMN project TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS projects (
                        name TEXT NOT NULL PRIMARY KEY,
                        projectName TEXT NOT NULL,
                        status TEXT NOT NULL,
                        isActive TEXT NOT NULL,
                        lastSyncedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "orderpulse_erpnext.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
