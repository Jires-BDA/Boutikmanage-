package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.Customer
import com.example.data.CustomerLedgerEntry
import com.example.data.Expense
import com.example.data.PriceHistoryEntry
import com.example.data.Product
import com.example.data.Sale
import com.example.data.SaleLineItem
import com.example.data.Shop
import com.example.data.StockMovement
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date

private fun millisToTimestamp(millis: Long): Timestamp =
    Timestamp(Date(millis.coerceAtLeast(0L)))

@Entity(tableName = "shops")
data class ShopEntity(
    @PrimaryKey val id: String,
    val name: String,
    val currency: String,
    val phone: String,
    val address: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = true
) {
    fun toDomain(ownerUid: String = ""): Shop = Shop(
        id = id,
        ownerUid = ownerUid,
        name = name,
        currency = currency,
        phone = phone,
        address = address,
        createdAt = millisToTimestamp(createdAtMillis),
        updatedAt = millisToTimestamp(updatedAtMillis)
    )
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val retailUnit: String,
    val wholesaleUnit: String,
    val unitsPerPack: Int,
    val buyPricePack: Double,
    val unitCost: Double,
    val retailPrice: Double,
    val wholesalePrice: Double,
    val stockQty: Int,
    val lowStockThreshold: Int,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = true
) {
    fun toDomain(ownerUid: String = ""): Product = Product(
        id = id,
        ownerUid = ownerUid,
        name = name,
        category = category,
        retailUnit = retailUnit,
        wholesaleUnit = wholesaleUnit,
        unitsPerPack = unitsPerPack,
        buyPricePack = buyPricePack,
        unitCost = unitCost,
        retailPrice = retailPrice,
        wholesalePrice = wholesalePrice,
        stockQty = stockQty,
        lowStockThreshold = lowStockThreshold,
        createdAt = millisToTimestamp(createdAtMillis),
        updatedAt = millisToTimestamp(updatedAtMillis)
    )
}

@Entity(tableName = "price_history")
data class PriceHistoryEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val productName: String,
    val changeType: String,
    val packQty: Int,
    val buyPricePack: Double,
    val unitCost: Double,
    val retailPrice: Double,
    val wholesalePrice: Double,
    val previousUnitCost: Double,
    val previousRetailPrice: Double,
    val note: String,
    val createdAtMillis: Long,
    val pendingSync: Boolean = true
) {
    fun toDomain(ownerUid: String = ""): PriceHistoryEntry = PriceHistoryEntry(
        id = id,
        ownerUid = ownerUid,
        productId = productId,
        productName = productName,
        changeType = changeType,
        packQty = packQty,
        buyPricePack = buyPricePack,
        unitCost = unitCost,
        retailPrice = retailPrice,
        wholesalePrice = wholesalePrice,
        previousUnitCost = previousUnitCost,
        previousRetailPrice = previousRetailPrice,
        note = note,
        createdAt = millisToTimestamp(createdAtMillis)
    )
}

@Entity(tableName = "stock_movements")
data class StockMovementEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val productName: String,
    val type: String,
    val quantityDelta: Int,
    val stockAfter: Int,
    val unitCost: Double,
    val note: String,
    val createdAtMillis: Long,
    val pendingSync: Boolean = true
) {
    fun toDomain(ownerUid: String = ""): StockMovement = StockMovement(
        id = id,
        ownerUid = ownerUid,
        productId = productId,
        productName = productName,
        type = type,
        quantityDelta = quantityDelta,
        stockAfter = stockAfter,
        unitCost = unitCost,
        note = note,
        createdAt = millisToTimestamp(createdAtMillis)
    )
}

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey val id: String,
    val itemsJson: String,
    val totalAmount: Double,
    val totalCost: Double,
    val grossProfit: Double,
    val paymentMethod: String,
    val amountPaid: Double,
    val creditAmount: Double,
    val customerId: String,
    val customerName: String,
    val status: String,
    val note: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = true
) {
    fun toDomain(ownerUid: String = ""): Sale = Sale(
        id = id,
        ownerUid = ownerUid,
        items = decodeSaleItems(itemsJson),
        totalAmount = totalAmount,
        totalCost = totalCost,
        grossProfit = grossProfit,
        paymentMethod = paymentMethod,
        amountPaid = amountPaid,
        creditAmount = creditAmount,
        customerId = customerId,
        customerName = customerName,
        status = status,
        note = note,
        createdAt = millisToTimestamp(createdAtMillis),
        updatedAt = millisToTimestamp(updatedAtMillis)
    )
}

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val category: String,
    val amount: Double,
    val description: String,
    val expenseDate: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = true
) {
    fun toDomain(ownerUid: String = ""): Expense = Expense(
        id = id,
        ownerUid = ownerUid,
        category = category,
        amount = amount,
        description = description,
        expenseDate = expenseDate,
        createdAt = millisToTimestamp(createdAtMillis),
        updatedAt = millisToTimestamp(updatedAtMillis)
    )
}

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val note: String,
    val totalPurchased: Double,
    val totalPaid: Double,
    val balanceDue: Double,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = true
) {
    fun toDomain(ownerUid: String = ""): Customer = Customer(
        id = id,
        ownerUid = ownerUid,
        name = name,
        phone = phone,
        note = note,
        totalPurchased = totalPurchased,
        totalPaid = totalPaid,
        balanceDue = balanceDue,
        createdAt = millisToTimestamp(createdAtMillis),
        updatedAt = millisToTimestamp(updatedAtMillis)
    )
}

@Entity(tableName = "customer_ledger")
data class CustomerLedgerEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val customerName: String,
    val type: String,
    val amount: Double,
    val paymentMethod: String,
    val saleId: String,
    val note: String,
    val createdAtMillis: Long,
    val pendingSync: Boolean = true
) {
    fun toDomain(ownerUid: String = ""): CustomerLedgerEntry = CustomerLedgerEntry(
        id = id,
        ownerUid = ownerUid,
        customerId = customerId,
        customerName = customerName,
        type = type,
        amount = amount,
        paymentMethod = paymentMethod,
        saleId = saleId,
        note = note,
        createdAt = millisToTimestamp(createdAtMillis)
    )
}

@Entity(tableName = "pending_deletes", primaryKeys = ["collectionName", "docId"])
data class PendingDeleteEntity(
    val collectionName: String,
    val docId: String,
    val deletedAtMillis: Long
)

fun encodeSaleItems(items: List<SaleLineItem>): String {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(
            JSONObject().apply {
                put("productId", item.productId)
                put("productName", item.productName)
                put("saleMode", item.saleMode)
                put("quantityUnits", item.quantityUnits)
                put("packCount", item.packCount)
                put("unitPriceSnapshot", item.unitPriceSnapshot)
                put("unitCostSnapshot", item.unitCostSnapshot)
                put("lineTotal", item.lineTotal)
                put("lineProfit", item.lineProfit)
            }
        )
    }
    return arr.toString()
}

fun decodeSaleItems(json: String): List<SaleLineItem> = try {
    val arr = JSONArray(json)
    List(arr.length()) { i ->
        val obj = arr.getJSONObject(i)
        SaleLineItem(
            productId = obj.optString("productId", ""),
            productName = obj.optString("productName", ""),
            saleMode = obj.optString("saleMode", "DETAIL"),
            quantityUnits = obj.optInt("quantityUnits", 1),
            packCount = obj.optInt("packCount", 0),
            unitPriceSnapshot = obj.optDouble("unitPriceSnapshot", 0.0),
            unitCostSnapshot = obj.optDouble("unitCostSnapshot", 0.0),
            lineTotal = obj.optDouble("lineTotal", 0.0),
            lineProfit = obj.optDouble("lineProfit", 0.0)
        )
    }
} catch (_: Exception) {
    emptyList()
}
