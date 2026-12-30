package com.example.data.sync

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.OperationType
import com.example.data.PreferencesStore
import com.example.data.SaleStatus
import com.example.data.handleFirestoreError
import com.example.data.local.BoutiqDatabase
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerLedgerEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.PriceHistoryEntity
import com.example.data.local.ProductEntity
import com.example.data.local.SaleEntity
import com.example.data.local.ShopEntity
import com.example.data.local.StockMovementEntity
import com.example.data.local.decodeSaleItems
import com.example.data.local.encodeSaleItems
import com.example.data.SaleLineItem
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

enum class SyncPhase {
    LOCAL_ONLY,
    OFFLINE_PENDING,
    SYNCING,
    SYNCED,
    ERROR
}

class CloudSyncEngine(
    private val context: Context,
    private val localDb: BoutiqDatabase,
    private val preferencesStore: PreferencesStore,
    private val networkMonitor: NetworkMonitor
) {
    private val mutex = Mutex()

    private val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    }

    suspend fun syncIfPossible(): Result<Int> {
        val uid = Firebase.auth.currentUser?.uid ?: return Result.success(0)
        if (!networkMonitor.isCurrentlyOnline()) return Result.success(0)

        if (!mutex.tryLock()) return Result.success(0)
        return try {
            val shopDoc = firestore.collection("shops").document(uid)
            var pushed = 0

            // 1. Push pending deletes first
            val deletes = localDb.pendingDeleteDao().getAll()
            for (del in deletes) {
                try {
                    shopDoc.collection(del.collectionName).document(del.docId).delete().await()
                    localDb.pendingDeleteDao().remove(del.collectionName, del.docId)
                    pushed++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.DELETE, "shops/$uid/${del.collectionName}/${del.docId}")
                }
            }

            // 2. Push & merge Shop profile
            pushed += syncShop(uid, shopDoc)

            // 3. Push pending local entities
            pushed += pushProducts(uid, shopDoc)
            pushed += pushPriceHistory(uid, shopDoc)
            pushed += pushStockMovements(uid, shopDoc)
            pushed += pushCustomers(uid, shopDoc)
            pushed += pushSales(uid, shopDoc)
            pushed += pushExpenses(uid, shopDoc)
            pushed += pushCustomerLedger(uid, shopDoc)

            // 4. Pull & merge cloud entities into local Room
            pullAndMerge(uid, shopDoc)

            preferencesStore.setLastSyncMillis(System.currentTimeMillis())
            Log.i("BoutikSync", "Automatic sync complete ($pushed item(s) pushed)")
            Result.success(pushed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "shops/$uid")
            Result.failure(e)
        } finally {
            mutex.unlock()
        }
    }

    private suspend fun syncShop(
        uid: String,
        shopDoc: com.google.firebase.firestore.DocumentReference
    ): Int {
        val localShop = localDb.shopDao().getShop()
        val remoteSnap = shopDoc.get().await()
        if (localShop != null && localShop.pendingSync) {
            if (!remoteSnap.exists()) {
                val payload = buildMap<String, Any> {
                    put("ownerUid", uid)
                    put("name", localShop.name.take(80))
                    put("currency", localShop.currency)
                    if (localShop.phone.isNotBlank()) put("phone", localShop.phone.take(40))
                    if (localShop.address.isNotBlank()) put("address", localShop.address.take(160))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                shopDoc.set(payload).await()
            } else {
                shopDoc.update(
                    mapOf(
                        "name" to localShop.name.take(80),
                        "currency" to localShop.currency,
                        "phone" to localShop.phone.take(40),
                        "address" to localShop.address.take(160),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            localDb.shopDao().markSynced(localShop.id, localShop.updatedAtMillis)
            return 1
        } else if (remoteSnap.exists()) {
            val remoteUpdated = remoteSnap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: 0L
            val remoteCreated = remoteSnap.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: remoteUpdated
            if (localShop == null || remoteUpdated > localShop.updatedAtMillis) {
                localDb.shopDao().upsert(
                    ShopEntity(
                        id = localShop?.id ?: "default_local_shop",
                        name = remoteSnap.getString("name") ?: "Ma Boutique",
                        currency = remoteSnap.getString("currency") ?: "XAF",
                        phone = remoteSnap.getString("phone") ?: "",
                        address = remoteSnap.getString("address") ?: "",
                        createdAtMillis = remoteCreated,
                        updatedAtMillis = remoteUpdated,
                        pendingSync = false
                    )
                )
            }
        }
        return 0
    }

    private suspend fun pushProducts(
        uid: String,
        shopDoc: com.google.firebase.firestore.DocumentReference
    ): Int {
        var count = 0
        for (p in localDb.productDao().getPending()) {
            val ref = shopDoc.collection("products").document(p.id)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val map = buildMap<String, Any> {
                    put("ownerUid", uid)
                    put("name", p.name.take(100))
                    put("category", p.category.take(50))
                    put("retailUnit", p.retailUnit.take(30))
                    if (p.wholesaleUnit.isNotBlank() && p.unitsPerPack > 1) {
                        put("wholesaleUnit", p.wholesaleUnit.take(30))
                    }
                    put("unitsPerPack", p.unitsPerPack)
                    put("buyPricePack", p.buyPricePack)
                    put("unitCost", p.unitCost)
                    put("retailPrice", p.retailPrice)
                    if (p.wholesalePrice > 0.0 && p.unitsPerPack > 1) {
                        put("wholesalePrice", p.wholesalePrice)
                    }
                    put("stockQty", p.stockQty)
                    put("lowStockThreshold", p.lowStockThreshold)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(map).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to p.name.take(100),
                        "category" to p.category.take(50),
                        "retailUnit" to p.retailUnit.take(30),
                        "wholesaleUnit" to p.wholesaleUnit.take(30),
                        "unitsPerPack" to p.unitsPerPack,
                        "buyPricePack" to p.buyPricePack,
                        "unitCost" to p.unitCost,
                        "retailPrice" to p.retailPrice,
                        "wholesalePrice" to p.wholesalePrice,
                        "stockQty" to p.stockQty,
                        "lowStockThreshold" to p.lowStockThreshold,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            localDb.productDao().markSynced(p.id, p.updatedAtMillis)
            count++
        }
        return count
    }

    private suspend fun pushPriceHistory(
        uid: String,
        shopDoc: com.google.firebase.firestore.DocumentReference
    ): Int {
        var count = 0
        for (h in localDb.priceHistoryDao().getPending()) {
            val ref = shopDoc.collection("priceHistory").document(h.id)
            if (!ref.get().await().exists()) {
                val map = buildMap<String, Any> {
                    put("ownerUid", uid)
                    put("productId", h.productId)
                    put("productName", h.productName.take(100))
                    put("changeType", h.changeType)
                    put("packQty", h.packQty)
                    put("buyPricePack", h.buyPricePack)
                    put("unitCost", h.unitCost)
                    put("retailPrice", h.retailPrice)
                    if (h.wholesalePrice > 0.0) put("wholesalePrice", h.wholesalePrice)
                    put("previousUnitCost", h.previousUnitCost)
                    put("previousRetailPrice", h.previousRetailPrice)
                    if (h.note.isNotBlank()) put("note", h.note.take(240))
                    put("createdAt", FieldValue.serverTimestamp())
                }
                ref.set(map).await()
            }
            localDb.priceHistoryDao().markSynced(h.id)
            count++
        }
        return count
    }

    private suspend fun pushStockMovements(
        uid: String,
        shopDoc: com.google.firebase.firestore.DocumentReference
    ): Int {
        var count = 0
        for (m in localDb.stockMovementDao().getPending()) {
            val ref = shopDoc.collection("stockMovements").document(m.id)
            if (!ref.get().await().exists()) {
                val map = buildMap<String, Any> {
                    put("ownerUid", uid)
                    put("productId", m.productId)
                    put("productName", m.productName.take(100))
                    put("type", m.type)
                    put("quantityDelta", m.quantityDelta)
                    put("stockAfter", m.stockAfter)
                    put("unitCost", m.unitCost)
                    if (m.note.isNotBlank()) put("note", m.note.take(240))
                    put("createdAt", FieldValue.serverTimestamp())
                }
                ref.set(map).await()
            }
            localDb.stockMovementDao().markSynced(m.id)
            count++
        }
        return count
    }

    private suspend fun pushCustomers(
        uid: String,
        shopDoc: com.google.firebase.firestore.DocumentReference
    ): Int {
        var count = 0
        for (c in localDb.customerDao().getPending()) {
            val ref = shopDoc.collection("customers").document(c.id)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val map = buildMap<String, Any> {
                    put("ownerUid", uid)
                    put("name", c.name.take(100))
                    if (c.phone.isNotBlank()) put("phone", c.phone.take(40))
                    if (c.note.isNotBlank()) put("note", c.note.take(240))
                    put("totalPurchased", c.totalPurchased)
                    put("totalPaid", c.totalPaid)
                    put("balanceDue", c.balanceDue)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(map).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to c.name.take(100),
                        "phone" to c.phone.take(40),
                        "note" to c.note.take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                ref.update(
                    mapOf(
                        "totalPurchased" to c.totalPurchased,
                        "totalPaid" to c.totalPaid,
                        "balanceDue" to c.balanceDue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            localDb.customerDao().markSynced(c.id, c.updatedAtMillis)
            count++
        }
        return count
    }

    private suspend fun pushSales(
        uid: String,
        shopDoc: com.google.firebase.firestore.DocumentReference
    ): Int {
        var count = 0
        for (s in localDb.saleDao().getPending()) {
            val ref = shopDoc.collection("sales").document(s.id)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val serializedItems = decodeSaleItems(s.itemsJson).map { item ->
                    mapOf<String, Any>(
                        "productId" to item.productId,
                        "productName" to item.productName,
                        "saleMode" to item.saleMode,
                        "quantityUnits" to item.quantityUnits,
                        "packCount" to item.packCount,
                        "unitPriceSnapshot" to item.unitPriceSnapshot,
                        "unitCostSnapshot" to item.unitCostSnapshot,
                        "lineTotal" to item.lineTotal,
                        "lineProfit" to item.lineProfit
                    )
                }
                val createMap = buildMap<String, Any> {
                    put("ownerUid", uid)
                    put("items", serializedItems)
                    put("totalAmount", s.totalAmount)
                    put("totalCost", s.totalCost)
                    put("grossProfit", s.grossProfit)
                    put("paymentMethod", s.paymentMethod)
                    put("amountPaid", s.amountPaid)
                    put("creditAmount", s.creditAmount)
                    if (s.customerId.isNotBlank()) {
                        put("customerId", s.customerId)
                        put("customerName", s.customerName.take(100))
                    }
                    // Rules require COMPLETED on create; if cancelled offline, transition right after
                    put("status", SaleStatus.COMPLETED.name)
                    if (s.note.isNotBlank()) put("note", s.note.take(240))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(createMap).await()
                if (s.status == SaleStatus.CANCELLED.name) {
                    ref.update(
                        mapOf(
                            "status" to SaleStatus.CANCELLED.name,
                            "note" to s.note.take(240),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else if (snap.getString("status") == SaleStatus.COMPLETED.name &&
                s.status == SaleStatus.CANCELLED.name
            ) {
                ref.update(
                    mapOf(
                        "status" to SaleStatus.CANCELLED.name,
                        "note" to s.note.take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            localDb.saleDao().markSynced(s.id, s.updatedAtMillis)
            count++
        }
        return count
    }

    private suspend fun pushExpenses(
        uid: String,
        shopDoc: com.google.firebase.firestore.DocumentReference
    ): Int {
        var count = 0
        for (e in localDb.expenseDao().getPending()) {
            val ref = shopDoc.collection("expenses").document(e.id)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "ownerUid" to uid,
                        "category" to e.category,
                        "amount" to e.amount,
                        "description" to e.description.take(200),
                        "expenseDate" to e.expenseDate,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "category" to e.category,
                        "amount" to e.amount,
                        "description" to e.description.take(200),
                        "expenseDate" to e.expenseDate,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            localDb.expenseDao().markSynced(e.id, e.updatedAtMillis)
            count++
        }
        return count
    }

    private suspend fun pushCustomerLedger(
        uid: String,
        shopDoc: com.google.firebase.firestore.DocumentReference
    ): Int {
        var count = 0
        for (l in localDb.customerLedgerDao().getPending()) {
            val ref = shopDoc.collection("customerLedger").document(l.id)
            if (!ref.get().await().exists()) {
                val map = buildMap<String, Any> {
                    put("ownerUid", uid)
                    put("customerId", l.customerId)
                    put("customerName", l.customerName.take(100))
                    put("type", l.type)
                    put("amount", l.amount)
                    put("paymentMethod", l.paymentMethod)
                    if (l.saleId.isNotBlank()) put("saleId", l.saleId)
                    if (l.note.isNotBlank()) put("note", l.note.take(240))
                    put("createdAt", FieldValue.serverTimestamp())
                }
                ref.set(map).await()
            }
            localDb.customerLedgerDao().markSynced(l.id)
            count++
        }
        return count
    }

    private suspend fun pullAndMerge(
        uid: String,
        shopDoc: com.google.firebase.firestore.DocumentReference
    ) {
        val pendingDeletes = localDb.pendingDeleteDao().getAll()
            .groupBy { it.collectionName }
            .mapValues { (_, v) -> v.map { it.docId }.toSet() }

        // Products
        val remoteProducts = shopDoc.collection("products").get().await()
        val deletedProducts = pendingDeletes["products"].orEmpty()
        for (doc in remoteProducts.documents) {
            if (doc.id in deletedProducts) continue
            val local = localDb.productDao().getById(doc.id)
            if (local != null && local.pendingSync) continue
            val remoteUpdated = doc.millis("updatedAt")
            if (local == null || remoteUpdated > local.updatedAtMillis) {
                localDb.productDao().upsert(
                    ProductEntity(
                        id = doc.id,
                        name = doc.getString("name") ?: "",
                        category = doc.getString("category") ?: "Autres",
                        retailUnit = doc.getString("retailUnit") ?: "pièce",
                        wholesaleUnit = doc.getString("wholesaleUnit") ?: "",
                        unitsPerPack = doc.intVal("unitsPerPack", 1),
                        buyPricePack = doc.doubleVal("buyPricePack"),
                        unitCost = doc.doubleVal("unitCost"),
                        retailPrice = doc.doubleVal("retailPrice"),
                        wholesalePrice = doc.doubleVal("wholesalePrice"),
                        stockQty = doc.intVal("stockQty", 0),
                        lowStockThreshold = doc.intVal("lowStockThreshold", 5),
                        createdAtMillis = doc.millis("createdAt"),
                        updatedAtMillis = remoteUpdated,
                        pendingSync = false
                    )
                )
            }
        }

        // Price History (append-only)
        val existingPhIds = localDb.priceHistoryDao().getAllIds().toSet()
        for (doc in shopDoc.collection("priceHistory").get().await().documents) {
            if (doc.id in existingPhIds) continue
            localDb.priceHistoryDao().upsert(
                PriceHistoryEntity(
                    id = doc.id,
                    productId = doc.getString("productId") ?: "",
                    productName = doc.getString("productName") ?: "",
                    changeType = doc.getString("changeType") ?: "INITIAL",
                    packQty = doc.intVal("packQty", 0),
                    buyPricePack = doc.doubleVal("buyPricePack"),
                    unitCost = doc.doubleVal("unitCost"),
                    retailPrice = doc.doubleVal("retailPrice"),
                    wholesalePrice = doc.doubleVal("wholesalePrice"),
                    previousUnitCost = doc.doubleVal("previousUnitCost"),
                    previousRetailPrice = doc.doubleVal("previousRetailPrice"),
                    note = doc.getString("note") ?: "",
                    createdAtMillis = doc.millis("createdAt"),
                    pendingSync = false
                )
            )
        }

        // Stock Movements (append-only)
        val existingMvIds = localDb.stockMovementDao().getAllIds().toSet()
        for (doc in shopDoc.collection("stockMovements").get().await().documents) {
            if (doc.id in existingMvIds) continue
            localDb.stockMovementDao().upsert(
                StockMovementEntity(
                    id = doc.id,
                    productId = doc.getString("productId") ?: "",
                    productName = doc.getString("productName") ?: "",
                    type = doc.getString("type") ?: "ADJUSTMENT",
                    quantityDelta = doc.intVal("quantityDelta", 0),
                    stockAfter = doc.intVal("stockAfter", 0),
                    unitCost = doc.doubleVal("unitCost"),
                    note = doc.getString("note") ?: "",
                    createdAtMillis = doc.millis("createdAt"),
                    pendingSync = false
                )
            )
        }

        // Sales
        for (doc in shopDoc.collection("sales").get().await().documents) {
            val local = localDb.saleDao().getById(doc.id)
            if (local != null && local.pendingSync) continue
            val remoteUpdated = doc.millis("updatedAt")
            if (local == null || remoteUpdated > local.updatedAtMillis) {
                @Suppress("UNCHECKED_CAST")
                val rawItems = (doc.get("items") as? List<Map<String, Any?>>).orEmpty()
                val items = rawItems.map { m ->
                    SaleLineItem(
                        productId = m["productId"] as? String ?: "",
                        productName = m["productName"] as? String ?: "",
                        saleMode = m["saleMode"] as? String ?: "DETAIL",
                        quantityUnits = (m["quantityUnits"] as? Number)?.toInt() ?: 1,
                        packCount = (m["packCount"] as? Number)?.toInt() ?: 0,
                        unitPriceSnapshot = (m["unitPriceSnapshot"] as? Number)?.toDouble() ?: 0.0,
                        unitCostSnapshot = (m["unitCostSnapshot"] as? Number)?.toDouble() ?: 0.0,
                        lineTotal = (m["lineTotal"] as? Number)?.toDouble() ?: 0.0,
                        lineProfit = (m["lineProfit"] as? Number)?.toDouble() ?: 0.0
                    )
                }
                localDb.saleDao().upsert(
                    SaleEntity(
                        id = doc.id,
                        itemsJson = encodeSaleItems(items),
                        totalAmount = doc.doubleVal("totalAmount"),
                        totalCost = doc.doubleVal("totalCost"),
                        grossProfit = doc.doubleVal("grossProfit"),
                        paymentMethod = doc.getString("paymentMethod") ?: "CASH",
                        amountPaid = doc.doubleVal("amountPaid"),
                        creditAmount = doc.doubleVal("creditAmount"),
                        customerId = doc.getString("customerId") ?: "",
                        customerName = doc.getString("customerName") ?: "",
                        status = doc.getString("status") ?: "COMPLETED",
                        note = doc.getString("note") ?: "",
                        createdAtMillis = doc.millis("createdAt"),
                        updatedAtMillis = remoteUpdated,
                        pendingSync = false
                    )
                )
            }
        }

        // Expenses
        val deletedExpenses = pendingDeletes["expenses"].orEmpty()
        for (doc in shopDoc.collection("expenses").get().await().documents) {
            if (doc.id in deletedExpenses) continue
            val local = localDb.expenseDao().getById(doc.id)
            if (local != null && local.pendingSync) continue
            val remoteUpdated = doc.millis("updatedAt")
            if (local == null || remoteUpdated > local.updatedAtMillis) {
                localDb.expenseDao().upsert(
                    ExpenseEntity(
                        id = doc.id,
                        category = doc.getString("category") ?: "OTHER",
                        amount = doc.doubleVal("amount"),
                        description = doc.getString("description") ?: "",
                        expenseDate = doc.getString("expenseDate") ?: "",
                        createdAtMillis = doc.millis("createdAt"),
                        updatedAtMillis = remoteUpdated,
                        pendingSync = false
                    )
                )
            }
        }

        // Customers
        val deletedCustomers = pendingDeletes["customers"].orEmpty()
        for (doc in shopDoc.collection("customers").get().await().documents) {
            if (doc.id in deletedCustomers) continue
            val local = localDb.customerDao().getById(doc.id)
            if (local != null && local.pendingSync) continue
            val remoteUpdated = doc.millis("updatedAt")
            if (local == null || remoteUpdated > local.updatedAtMillis) {
                localDb.customerDao().upsert(
                    CustomerEntity(
                        id = doc.id,
                        name = doc.getString("name") ?: "",
                        phone = doc.getString("phone") ?: "",
                        note = doc.getString("note") ?: "",
                        totalPurchased = doc.doubleVal("totalPurchased"),
                        totalPaid = doc.doubleVal("totalPaid"),
                        balanceDue = doc.doubleVal("balanceDue"),
                        createdAtMillis = doc.millis("createdAt"),
                        updatedAtMillis = remoteUpdated,
                        pendingSync = false
                    )
                )
            }
        }

        // Customer Ledger (append-only)
        val existingLedgerIds = localDb.customerLedgerDao().getAllIds().toSet()
        for (doc in shopDoc.collection("customerLedger").get().await().documents) {
            if (doc.id in existingLedgerIds) continue
            localDb.customerLedgerDao().upsert(
                CustomerLedgerEntity(
                    id = doc.id,
                    customerId = doc.getString("customerId") ?: "",
                    customerName = doc.getString("customerName") ?: "",
                    type = doc.getString("type") ?: "REPAYMENT",
                    amount = doc.doubleVal("amount"),
                    paymentMethod = doc.getString("paymentMethod") ?: "CASH",
                    saleId = doc.getString("saleId") ?: "",
                    note = doc.getString("note") ?: "",
                    createdAtMillis = doc.millis("createdAt"),
                    pendingSync = false
                )
            )
        }
    }

    private fun DocumentSnapshot.millis(field: String): Long {
        val ts: Timestamp? = getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return ts?.toDate()?.time ?: System.currentTimeMillis()
    }

    private fun DocumentSnapshot.intVal(field: String, default: Int): Int =
        (get(field) as? Number)?.toInt() ?: default

    private fun DocumentSnapshot.doubleVal(field: String): Double =
        (get(field) as? Number)?.toDouble() ?: 0.0
}
