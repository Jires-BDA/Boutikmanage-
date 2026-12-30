package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ShopDao {
    @Query("SELECT * FROM shops LIMIT 1")
    fun observeShop(): Flow<ShopEntity?>

    @Query("SELECT * FROM shops LIMIT 1")
    suspend fun getShop(): ShopEntity?

    @Query("SELECT * FROM shops WHERE pendingSync = 1")
    suspend fun getPending(): List<ShopEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shop: ShopEntity)

    @Query("UPDATE shops SET pendingSync = 0 WHERE id = :id AND updatedAtMillis <= :syncedUpTo")
    suspend fun markSynced(id: String, syncedUpTo: Long)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProductEntity?

    @Query("SELECT * FROM products")
    suspend fun getAll(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE pendingSync = 1")
    suspend fun getPending(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(products: List<ProductEntity>)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE products SET pendingSync = 0 WHERE id = :id AND updatedAtMillis <= :syncedUpTo")
    suspend fun markSynced(id: String, syncedUpTo: Long)
}

@Dao
interface PriceHistoryDao {
    @Query("SELECT * FROM price_history ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<PriceHistoryEntity>>

    @Query("SELECT * FROM price_history WHERE pendingSync = 1")
    suspend fun getPending(): List<PriceHistoryEntity>

    @Query("SELECT id FROM price_history")
    suspend fun getAllIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PriceHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<PriceHistoryEntity>)

    @Query("UPDATE price_history SET pendingSync = 0 WHERE id = :id")
    suspend fun markSynced(id: String)
}

@Dao
interface StockMovementDao {
    @Query("SELECT * FROM stock_movements ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements WHERE pendingSync = 1")
    suspend fun getPending(): List<StockMovementEntity>

    @Query("SELECT id FROM stock_movements")
    suspend fun getAllIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(movement: StockMovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(movements: List<StockMovementEntity>)

    @Query("UPDATE stock_movements SET pendingSync = 0 WHERE id = :id")
    suspend fun markSynced(id: String)
}

@Dao
interface SaleDao {
    @Query("SELECT * FROM sales ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SaleEntity?

    @Query("SELECT * FROM sales WHERE pendingSync = 1")
    suspend fun getPending(): List<SaleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(sale: SaleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sales: List<SaleEntity>)

    @Query("UPDATE sales SET pendingSync = 0 WHERE id = :id AND updatedAtMillis <= :syncedUpTo")
    suspend fun markSynced(id: String, syncedUpTo: Long)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC, createdAtMillis DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ExpenseEntity?

    @Query("SELECT * FROM expenses WHERE pendingSync = 1")
    suspend fun getPending(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(expenses: List<ExpenseEntity>)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE expenses SET pendingSync = 0 WHERE id = :id AND updatedAtMillis <= :syncedUpTo")
    suspend fun markSynced(id: String, syncedUpTo: Long)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE pendingSync = 1")
    suspend fun getPending(): List<CustomerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(customer: CustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(customers: List<CustomerEntity>)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE customers SET pendingSync = 0 WHERE id = :id AND updatedAtMillis <= :syncedUpTo")
    suspend fun markSynced(id: String, syncedUpTo: Long)
}

@Dao
interface CustomerLedgerDao {
    @Query("SELECT * FROM customer_ledger ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<CustomerLedgerEntity>>

    @Query("SELECT * FROM customer_ledger WHERE pendingSync = 1")
    suspend fun getPending(): List<CustomerLedgerEntity>

    @Query("SELECT id FROM customer_ledger")
    suspend fun getAllIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: CustomerLedgerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<CustomerLedgerEntity>)

    @Query("UPDATE customer_ledger SET pendingSync = 0 WHERE id = :id")
    suspend fun markSynced(id: String)
}

@Dao
interface PendingDeleteDao {
    @Query("SELECT * FROM pending_deletes")
    suspend fun getAll(): List<PendingDeleteEntity>

    @Query("SELECT COUNT(*) FROM pending_deletes")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: PendingDeleteEntity)

    @Query("DELETE FROM pending_deletes WHERE collectionName = :collectionName AND docId = :docId")
    suspend fun remove(collectionName: String, docId: String)
}

@Dao
interface SyncStatsDao {
    @Query(
        """
        SELECT 
          (SELECT COUNT(*) FROM shops WHERE pendingSync = 1) +
          (SELECT COUNT(*) FROM products WHERE pendingSync = 1) +
          (SELECT COUNT(*) FROM price_history WHERE pendingSync = 1) +
          (SELECT COUNT(*) FROM stock_movements WHERE pendingSync = 1) +
          (SELECT COUNT(*) FROM sales WHERE pendingSync = 1) +
          (SELECT COUNT(*) FROM expenses WHERE pendingSync = 1) +
          (SELECT COUNT(*) FROM customers WHERE pendingSync = 1) +
          (SELECT COUNT(*) FROM customer_ledger WHERE pendingSync = 1) +
          (SELECT COUNT(*) FROM pending_deletes)
        """
    )
    fun observePendingCount(): Flow<Int>
}
