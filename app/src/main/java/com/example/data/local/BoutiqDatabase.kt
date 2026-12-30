package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ShopEntity::class,
        ProductEntity::class,
        PriceHistoryEntity::class,
        StockMovementEntity::class,
        SaleEntity::class,
        ExpenseEntity::class,
        CustomerEntity::class,
        CustomerLedgerEntity::class,
        PendingDeleteEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BoutiqDatabase : RoomDatabase() {
    abstract fun shopDao(): ShopDao
    abstract fun productDao(): ProductDao
    abstract fun priceHistoryDao(): PriceHistoryDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun saleDao(): SaleDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun customerDao(): CustomerDao
    abstract fun customerLedgerDao(): CustomerLedgerDao
    abstract fun pendingDeleteDao(): PendingDeleteDao
    abstract fun syncStatsDao(): SyncStatsDao

    companion object {
        @Volatile
        private var INSTANCE: BoutiqDatabase? = null

        fun getInstance(context: Context): BoutiqDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BoutiqDatabase::class.java,
                    "boutikmanage_local.db"
                ).build().also { INSTANCE = it }
            }
    }
}
