package com.example.data.local

import androidx.room.withTransaction
import com.example.data.CartItem
import com.example.data.CurrencyCode
import com.example.data.Customer
import com.example.data.CustomerLedgerEntry
import com.example.data.CustomerLedgerType
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.PaymentMethod
import com.example.data.PriceChangeType
import com.example.data.PriceHistoryEntry
import com.example.data.Product
import com.example.data.Sale
import com.example.data.SaleLineItem
import com.example.data.SaleMode
import com.example.data.SaleStatus
import com.example.data.Shop
import com.example.data.StockMovement
import com.example.data.StockMovementType
import com.example.data.todayIsoDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.math.roundToLong

class LocalShopRepository(private val db: BoutiqDatabase) {

    private fun newId(): String = UUID.randomUUID().toString()
    private fun now(): Long = System.currentTimeMillis()
    private fun roundCost(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    // --- Reactive Observations ---
    fun observeShop(): Flow<Shop?> = db.shopDao().observeShop().map { it?.toDomain() }

    fun observeProducts(): Flow<List<Product>> =
        db.productDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observePriceHistory(): Flow<List<PriceHistoryEntry>> =
        db.priceHistoryDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeStockMovements(): Flow<List<StockMovement>> =
        db.stockMovementDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeSales(): Flow<List<Sale>> =
        db.saleDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeExpenses(): Flow<List<Expense>> =
        db.expenseDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeCustomers(): Flow<List<Customer>> =
        db.customerDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observeCustomerLedger(): Flow<List<CustomerLedgerEntry>> =
        db.customerLedgerDao().observeAll().map { list -> list.map { it.toDomain() } }

    fun observePendingSyncCount(): Flow<Int> = db.syncStatsDao().observePendingCount()

    // --- Shop Settings ---
    suspend fun ensureLocalShopExists() {
        if (db.shopDao().getShop() == null) {
            val t = now()
            db.shopDao().upsert(
                ShopEntity(
                    id = "default_local_shop",
                    name = "Ma Boutique",
                    currency = CurrencyCode.XAF.code,
                    phone = "",
                    address = "",
                    createdAtMillis = t,
                    updatedAtMillis = t,
                    pendingSync = true
                )
            )
        }
    }

    suspend fun saveShop(
        name: String,
        currency: CurrencyCode,
        phone: String = "",
        address: String = ""
    ): Result<Unit> = runCatching {
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "Le nom de la boutique est obligatoire." }
        val existing = db.shopDao().getShop()
        val t = now()
        db.shopDao().upsert(
            ShopEntity(
                id = existing?.id ?: "default_local_shop",
                name = cleanName,
                currency = currency.code,
                phone = phone.trim().take(40),
                address = address.trim().take(160),
                createdAtMillis = existing?.createdAtMillis ?: t,
                updatedAtMillis = t,
                pendingSync = true
            )
        )
    }

    // --- Products ---
    suspend fun addProduct(
        name: String,
        category: String,
        retailUnit: String,
        wholesaleUnit: String,
        unitsPerPack: Int,
        buyPricePack: Double,
        retailPrice: Double,
        wholesalePrice: Double,
        stockQty: Int,
        lowStockThreshold: Int
    ): Result<String> = runCatching {
        val cleanName = name.trim().take(100)
        val cleanCat = category.trim().ifBlank { "Autres" }.take(50)
        val cleanRetailUnit = retailUnit.trim().ifBlank { "pièce" }.take(30)
        val safeUnitsPerPack = unitsPerPack.coerceIn(1, 100000)
        val cleanWholesaleUnit = if (safeUnitsPerPack > 1) wholesaleUnit.trim().take(30) else ""
        val safeBuyPack = buyPricePack.coerceAtLeast(0.0)
        val computedUnitCost = roundCost(safeBuyPack / safeUnitsPerPack)
        val safeRetailPrice = retailPrice.coerceAtLeast(0.0)
        val safeWholesalePrice = if (safeUnitsPerPack > 1) wholesalePrice.coerceAtLeast(0.0) else 0.0
        val safeStock = stockQty.coerceIn(0, 10_000_000)
        val safeThreshold = lowStockThreshold.coerceIn(0, 100_000)

        require(cleanName.isNotEmpty()) { "Veuillez saisir le nom du produit." }
        require(safeRetailPrice > 0.0) { "Le prix de vente doit être supérieur à 0." }

        val prodId = newId()
        val t = now()
        db.withTransaction {
            db.productDao().upsert(
                ProductEntity(
                    id = prodId,
                    name = cleanName,
                    category = cleanCat,
                    retailUnit = cleanRetailUnit,
                    wholesaleUnit = cleanWholesaleUnit,
                    unitsPerPack = safeUnitsPerPack,
                    buyPricePack = safeBuyPack,
                    unitCost = computedUnitCost,
                    retailPrice = safeRetailPrice,
                    wholesalePrice = safeWholesalePrice,
                    stockQty = safeStock,
                    lowStockThreshold = safeThreshold,
                    createdAtMillis = t,
                    updatedAtMillis = t,
                    pendingSync = true
                )
            )
            db.priceHistoryDao().upsert(
                PriceHistoryEntity(
                    id = newId(),
                    productId = prodId,
                    productName = cleanName,
                    changeType = PriceChangeType.INITIAL.name,
                    packQty = safeStock,
                    buyPricePack = safeBuyPack,
                    unitCost = computedUnitCost,
                    retailPrice = safeRetailPrice,
                    wholesalePrice = safeWholesalePrice,
                    previousUnitCost = computedUnitCost,
                    previousRetailPrice = safeRetailPrice,
                    note = "Création du produit",
                    createdAtMillis = t,
                    pendingSync = true
                )
            )
            if (safeStock > 0) {
                db.stockMovementDao().upsert(
                    StockMovementEntity(
                        id = newId(),
                        productId = prodId,
                        productName = cleanName,
                        type = StockMovementType.IN_RESTOCK.name,
                        quantityDelta = safeStock,
                        stockAfter = safeStock,
                        unitCost = computedUnitCost,
                        note = "Stock initial",
                        createdAtMillis = t,
                        pendingSync = true
                    )
                )
            }
        }
        prodId
    }

    suspend fun updateProduct(
        existing: Product,
        name: String,
        category: String,
        retailUnit: String,
        wholesaleUnit: String,
        unitsPerPack: Int,
        buyPricePack: Double,
        retailPrice: Double,
        wholesalePrice: Double,
        lowStockThreshold: Int,
        priceChangeNote: String = ""
    ): Result<Unit> = runCatching {
        val current = db.productDao().getById(existing.id)
            ?: throw IllegalArgumentException("Produit introuvable.")
        val cleanName = name.trim().take(100)
        val cleanCat = category.trim().ifBlank { "Autres" }.take(50)
        val cleanRetailUnit = retailUnit.trim().ifBlank { "pièce" }.take(30)
        val safeUnitsPerPack = unitsPerPack.coerceIn(1, 100000)
        val cleanWholesaleUnit = if (safeUnitsPerPack > 1) wholesaleUnit.trim().take(30) else ""
        val safeBuyPack = buyPricePack.coerceAtLeast(0.0)
        val newUnitCost = roundCost(safeBuyPack / safeUnitsPerPack)
        val safeRetailPrice = retailPrice.coerceAtLeast(0.0)
        val safeWholesalePrice = if (safeUnitsPerPack > 1) wholesalePrice.coerceAtLeast(0.0) else 0.0
        val safeThreshold = lowStockThreshold.coerceIn(0, 100_000)

        require(cleanName.isNotEmpty()) { "Le nom du produit est obligatoire." }
        require(safeRetailPrice > 0.0) { "Le prix de vente doit être supérieur à 0." }

        val t = now()
        db.withTransaction {
            db.productDao().upsert(
                current.copy(
                    name = cleanName,
                    category = cleanCat,
                    retailUnit = cleanRetailUnit,
                    wholesaleUnit = cleanWholesaleUnit,
                    unitsPerPack = safeUnitsPerPack,
                    buyPricePack = safeBuyPack,
                    unitCost = newUnitCost,
                    retailPrice = safeRetailPrice,
                    wholesalePrice = safeWholesalePrice,
                    lowStockThreshold = safeThreshold,
                    updatedAtMillis = t,
                    pendingSync = true
                )
            )
            val priceChanged = kotlin.math.abs(newUnitCost - current.unitCost) >= 0.5 ||
                kotlin.math.abs(safeRetailPrice - current.retailPrice) >= 0.5 ||
                kotlin.math.abs(safeWholesalePrice - current.wholesalePrice) >= 0.5

            if (priceChanged) {
                db.priceHistoryDao().upsert(
                    PriceHistoryEntity(
                        id = newId(),
                        productId = current.id,
                        productName = cleanName,
                        changeType = PriceChangeType.PRICE_EDIT.name,
                        packQty = 0,
                        buyPricePack = safeBuyPack,
                        unitCost = newUnitCost,
                        retailPrice = safeRetailPrice,
                        wholesalePrice = safeWholesalePrice,
                        previousUnitCost = current.unitCost,
                        previousRetailPrice = current.retailPrice,
                        note = priceChangeNote.trim().ifBlank { "Modification des tarifs" }.take(240),
                        createdAtMillis = t,
                        pendingSync = true
                    )
                )
            }
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> = runCatching {
        db.withTransaction {
            db.productDao().deleteById(productId)
            db.pendingDeleteDao().insert(PendingDeleteEntity("products", productId, now()))
        }
    }

    // --- Stock Restock (Weighted Average Cost CMP + Price History + optional Expense) ---
    suspend fun restockProduct(
        product: Product,
        isPackMode: Boolean,
        count: Int,
        totalPurchaseCost: Double,
        newRetailPrice: Double?,
        recordAsExpense: Boolean,
        note: String = ""
    ): Result<Unit> = runCatching {
        require(count > 0) { "La quantité reçue doit être supérieure à 0." }
        require(totalPurchaseCost >= 0.0) { "Le coût d'achat doit être positif." }
        val current = db.productDao().getById(product.id)
            ?: throw IllegalArgumentException("Produit introuvable.")

        val hasWholesale = current.unitsPerPack > 1 && current.wholesaleUnit.isNotBlank()
        val addedUnits = if (isPackMode && hasWholesale) count * current.unitsPerPack else count
        val batchUnitCost = if (addedUnits > 0) totalPurchaseCost / addedUnits else current.unitCost
        val newStock = current.stockQty + addedUnits
        val weightedUnitCost = if (newStock > 0) {
            roundCost(((current.stockQty * current.unitCost) + (addedUnits * batchUnitCost)) / newStock)
        } else {
            roundCost(batchUnitCost)
        }
        val finalBuyPricePack = if (isPackMode && hasWholesale) {
            roundCost(totalPurchaseCost / count)
        } else {
            roundCost(batchUnitCost * current.unitsPerPack)
        }
        val finalRetailPrice = if (newRetailPrice != null && newRetailPrice > 0.0) {
            newRetailPrice
        } else {
            current.retailPrice
        }

        val t = now()
        val historyNote = note.trim().ifBlank {
            if (isPackMode && hasWholesale) {
                "Approvisionnement: $count ${current.wholesaleUnit}(s) ($addedUnits ${current.retailUnit}s)"
            } else {
                "Approvisionnement: $addedUnits ${current.retailUnit}(s)"
            }
        }.take(240)

        db.withTransaction {
            db.productDao().upsert(
                current.copy(
                    buyPricePack = finalBuyPricePack,
                    unitCost = weightedUnitCost,
                    retailPrice = finalRetailPrice,
                    stockQty = newStock,
                    updatedAtMillis = t,
                    pendingSync = true
                )
            )
            db.priceHistoryDao().upsert(
                PriceHistoryEntity(
                    id = newId(),
                    productId = current.id,
                    productName = current.name,
                    changeType = PriceChangeType.RESTOCK.name,
                    packQty = addedUnits,
                    buyPricePack = finalBuyPricePack,
                    unitCost = roundCost(batchUnitCost),
                    retailPrice = finalRetailPrice,
                    wholesalePrice = current.wholesalePrice,
                    previousUnitCost = current.unitCost,
                    previousRetailPrice = current.retailPrice,
                    note = historyNote,
                    createdAtMillis = t,
                    pendingSync = true
                )
            )
            db.stockMovementDao().upsert(
                StockMovementEntity(
                    id = newId(),
                    productId = current.id,
                    productName = current.name,
                    type = StockMovementType.IN_RESTOCK.name,
                    quantityDelta = addedUnits,
                    stockAfter = newStock,
                    unitCost = roundCost(batchUnitCost),
                    note = historyNote,
                    createdAtMillis = t,
                    pendingSync = true
                )
            )
            if (recordAsExpense && totalPurchaseCost > 0.0) {
                db.expenseDao().upsert(
                    ExpenseEntity(
                        id = newId(),
                        category = ExpenseCategory.MERCHANDISE.name,
                        amount = totalPurchaseCost,
                        description = "Stock: ${current.name} (+$addedUnits ${current.retailUnit})".take(200),
                        expenseDate = todayIsoDate(),
                        createdAtMillis = t,
                        updatedAtMillis = t,
                        pendingSync = true
                    )
                )
            }
        }
    }

    suspend fun adjustStock(
        product: Product,
        newStockQty: Int,
        note: String
    ): Result<Unit> = runCatching {
        val current = db.productDao().getById(product.id)
            ?: throw IllegalArgumentException("Produit introuvable.")
        val safeStock = newStockQty.coerceIn(0, 10_000_000)
        val delta = safeStock - current.stockQty
        require(delta != 0) { "La quantité n'a pas changé." }
        val t = now()
        db.withTransaction {
            db.productDao().upsert(
                current.copy(stockQty = safeStock, updatedAtMillis = t, pendingSync = true)
            )
            db.stockMovementDao().upsert(
                StockMovementEntity(
                    id = newId(),
                    productId = current.id,
                    productName = current.name,
                    type = StockMovementType.ADJUSTMENT.name,
                    quantityDelta = delta,
                    stockAfter = safeStock,
                    unitCost = current.unitCost,
                    note = note.trim().ifBlank { "Ajustement d'inventaire" }.take(240),
                    createdAtMillis = t,
                    pendingSync = true
                )
            )
        }
    }

    // --- Sales (Atomic SQLite Transaction) ---
    suspend fun completeSale(
        cartItems: List<CartItem>,
        paymentMethod: PaymentMethod,
        customer: Customer?,
        amountPaidInput: Double,
        note: String = ""
    ): Result<String> = runCatching {
        require(cartItems.isNotEmpty()) { "Le panier est vide." }
        if (paymentMethod == PaymentMethod.CREDIT) {
            require(customer != null) { "Veuillez sélectionner un client pour une vente à crédit." }
        }

        val saleId = newId()
        val t = now()

        db.withTransaction {
            val requestedByProduct = cartItems.groupBy { it.product.id }
                .mapValues { (_, list) -> list.sumOf { it.quantityUnits } }

            val freshProducts = mutableMapOf<String, ProductEntity>()
            for ((prodId, needed) in requestedByProduct) {
                val entity = db.productDao().getById(prodId)
                    ?: throw IllegalArgumentException("Un produit du panier n'existe plus.")
                require(entity.stockQty >= needed) {
                    "Stock insuffisant pour ${entity.name} (${entity.stockQty} ${entity.retailUnit} dispo, $needed demandés)."
                }
                freshProducts[prodId] = entity
            }

            val lineItems = cartItems.map { item ->
                val fresh = freshProducts[item.product.id]!!
                val lineCost = item.quantityUnits * fresh.unitCost
                val lineProfit = item.lineTotal - lineCost
                SaleLineItem(
                    productId = fresh.id,
                    productName = fresh.name,
                    saleMode = item.saleMode.name,
                    quantityUnits = item.quantityUnits,
                    packCount = if (item.saleMode == SaleMode.GROS) item.count else 0,
                    unitPriceSnapshot = item.effectiveUnitPrice,
                    unitCostSnapshot = fresh.unitCost,
                    lineTotal = item.lineTotal,
                    lineProfit = lineProfit
                )
            }

            val totalAmount = lineItems.sumOf { it.lineTotal }
            val totalCost = lineItems.sumOf { it.quantityUnits * it.unitCostSnapshot }
            val grossProfit = totalAmount - totalCost
            val safePaid = if (paymentMethod == PaymentMethod.CREDIT) {
                amountPaidInput.coerceIn(0.0, totalAmount)
            } else {
                totalAmount
            }
            val creditAmount = (totalAmount - safePaid).coerceAtLeast(0.0)

            db.saleDao().upsert(
                SaleEntity(
                    id = saleId,
                    itemsJson = encodeSaleItems(lineItems),
                    totalAmount = totalAmount,
                    totalCost = totalCost,
                    grossProfit = grossProfit,
                    paymentMethod = paymentMethod.name,
                    amountPaid = safePaid,
                    creditAmount = creditAmount,
                    customerId = customer?.id ?: "",
                    customerName = customer?.name ?: "",
                    status = SaleStatus.COMPLETED.name,
                    note = note.trim().take(240),
                    createdAtMillis = t,
                    updatedAtMillis = t,
                    pendingSync = true
                )
            )

            for ((prodId, qtySold) in requestedByProduct) {
                val fresh = freshProducts[prodId]!!
                val newStock = (fresh.stockQty - qtySold).coerceAtLeast(0)
                db.productDao().upsert(
                    fresh.copy(stockQty = newStock, updatedAtMillis = t, pendingSync = true)
                )
                db.stockMovementDao().upsert(
                    StockMovementEntity(
                        id = newId(),
                        productId = prodId,
                        productName = fresh.name,
                        type = StockMovementType.OUT_SALE.name,
                        quantityDelta = -qtySold,
                        stockAfter = newStock,
                        unitCost = fresh.unitCost,
                        note = "Vente (${paymentMethod.label})".take(240),
                        createdAtMillis = t,
                        pendingSync = true
                    )
                )
            }

            if (customer != null) {
                val freshCust = db.customerDao().getById(customer.id)
                if (freshCust != null) {
                    db.customerDao().upsert(
                        freshCust.copy(
                            totalPurchased = freshCust.totalPurchased + totalAmount,
                            totalPaid = freshCust.totalPaid + safePaid,
                            balanceDue = (freshCust.balanceDue + creditAmount).coerceAtLeast(0.0),
                            updatedAtMillis = t,
                            pendingSync = true
                        )
                    )
                    if (creditAmount > 0.0) {
                        db.customerLedgerDao().upsert(
                            CustomerLedgerEntity(
                                id = newId(),
                                customerId = freshCust.id,
                                customerName = freshCust.name,
                                type = CustomerLedgerType.CREDIT_SALE.name,
                                amount = creditAmount,
                                paymentMethod = PaymentMethod.CREDIT.name,
                                saleId = saleId,
                                note = "Vente à crédit (${lineItems.size} article(s))",
                                createdAtMillis = t,
                                pendingSync = true
                            )
                        )
                    }
                }
            }
        }
        saleId
    }

    suspend fun cancelSale(
        sale: Sale,
        reason: String = "Annulation de vente"
    ): Result<Unit> = runCatching {
        val current = db.saleDao().getById(sale.id)
            ?: throw IllegalArgumentException("Vente introuvable.")
        require(current.status == SaleStatus.COMPLETED.name) { "Cette vente est déjà annulée." }
        val t = now()
        val lines = decodeSaleItems(current.itemsJson)

        db.withTransaction {
            db.saleDao().upsert(
                current.copy(
                    status = SaleStatus.CANCELLED.name,
                    note = reason.trim().ifBlank { "Annulation" }.take(240),
                    updatedAtMillis = t,
                    pendingSync = true
                )
            )
            val restoredByProduct = lines.groupBy { it.productId }
                .mapValues { (_, list) -> list.sumOf { it.quantityUnits } }
            for ((prodId, qtyRestore) in restoredByProduct) {
                val prod = db.productDao().getById(prodId) ?: continue
                val newStock = prod.stockQty + qtyRestore
                db.productDao().upsert(
                    prod.copy(stockQty = newStock, updatedAtMillis = t, pendingSync = true)
                )
                db.stockMovementDao().upsert(
                    StockMovementEntity(
                        id = newId(),
                        productId = prodId,
                        productName = prod.name,
                        type = StockMovementType.IN_SALE_CANCEL.name,
                        quantityDelta = qtyRestore,
                        stockAfter = newStock,
                        unitCost = prod.unitCost,
                        note = reason.trim().ifBlank { "Annulation vente" }.take(240),
                        createdAtMillis = t,
                        pendingSync = true
                    )
                )
            }
            if (current.customerId.isNotBlank() && current.creditAmount > 0.0) {
                val cust = db.customerDao().getById(current.customerId)
                if (cust != null) {
                    db.customerDao().upsert(
                        cust.copy(
                            totalPurchased = (cust.totalPurchased - current.totalAmount).coerceAtLeast(0.0),
                            totalPaid = (cust.totalPaid - current.amountPaid).coerceAtLeast(0.0),
                            balanceDue = (cust.balanceDue - current.creditAmount).coerceAtLeast(0.0),
                            updatedAtMillis = t,
                            pendingSync = true
                        )
                    )
                    db.customerLedgerDao().upsert(
                        CustomerLedgerEntity(
                            id = newId(),
                            customerId = cust.id,
                            customerName = cust.name,
                            type = CustomerLedgerType.REPAYMENT.name,
                            amount = current.creditAmount,
                            paymentMethod = PaymentMethod.CREDIT.name,
                            saleId = current.id,
                            note = "Annulation vente à crédit",
                            createdAtMillis = t,
                            pendingSync = true
                        )
                    )
                }
            }
        }
    }

    // --- Expenses ---
    suspend fun addExpense(
        category: ExpenseCategory,
        amount: Double,
        description: String,
        expenseDate: String
    ): Result<Unit> = runCatching {
        require(amount > 0.0) { "Le montant doit être supérieur à 0." }
        val cleanDesc = description.trim().take(200)
        require(cleanDesc.isNotEmpty()) { "Veuillez saisir une description." }
        require(ISO_DATE_REGEX.matches(expenseDate)) { "Format de date invalide (AAAA-MM-JJ)." }
        val t = now()
        db.expenseDao().upsert(
            ExpenseEntity(
                id = newId(),
                category = category.name,
                amount = amount,
                description = cleanDesc,
                expenseDate = expenseDate,
                createdAtMillis = t,
                updatedAtMillis = t,
                pendingSync = true
            )
        )
    }

    suspend fun updateExpense(
        expenseId: String,
        category: ExpenseCategory,
        amount: Double,
        description: String,
        expenseDate: String
    ): Result<Unit> = runCatching {
        val current = db.expenseDao().getById(expenseId)
            ?: throw IllegalArgumentException("Dépense introuvable.")
        require(amount > 0.0) { "Le montant doit être supérieur à 0." }
        val cleanDesc = description.trim().take(200)
        require(cleanDesc.isNotEmpty()) { "Veuillez saisir une description." }
        require(ISO_DATE_REGEX.matches(expenseDate)) { "Format de date invalide (AAAA-MM-JJ)." }
        db.expenseDao().upsert(
            current.copy(
                category = category.name,
                amount = amount,
                description = cleanDesc,
                expenseDate = expenseDate,
                updatedAtMillis = now(),
                pendingSync = true
            )
        )
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> = runCatching {
        db.withTransaction {
            db.expenseDao().deleteById(expenseId)
            db.pendingDeleteDao().insert(PendingDeleteEntity("expenses", expenseId, now()))
        }
    }

    // --- Customers & Credits ---
    suspend fun addCustomer(
        name: String,
        phone: String,
        note: String,
        initialDebt: Double = 0.0
    ): Result<String> = runCatching {
        val cleanName = name.trim().take(100)
        require(cleanName.isNotEmpty()) { "Veuillez saisir le nom du client." }
        val safeDebt = initialDebt.coerceAtLeast(0.0)
        val custId = newId()
        val t = now()
        db.withTransaction {
            db.customerDao().upsert(
                CustomerEntity(
                    id = custId,
                    name = cleanName,
                    phone = phone.trim().take(40),
                    note = note.trim().take(240),
                    totalPurchased = safeDebt,
                    totalPaid = 0.0,
                    balanceDue = safeDebt,
                    createdAtMillis = t,
                    updatedAtMillis = t,
                    pendingSync = true
                )
            )
            if (safeDebt > 0.0) {
                db.customerLedgerDao().upsert(
                    CustomerLedgerEntity(
                        id = newId(),
                        customerId = custId,
                        customerName = cleanName,
                        type = CustomerLedgerType.CREDIT_SALE.name,
                        amount = safeDebt,
                        paymentMethod = PaymentMethod.CREDIT.name,
                        saleId = "",
                        note = "Dette initiale reportée",
                        createdAtMillis = t,
                        pendingSync = true
                    )
                )
            }
        }
        custId
    }

    suspend fun updateCustomer(
        customerId: String,
        name: String,
        phone: String,
        note: String
    ): Result<Unit> = runCatching {
        val current = db.customerDao().getById(customerId)
            ?: throw IllegalArgumentException("Client introuvable.")
        val cleanName = name.trim().take(100)
        require(cleanName.isNotEmpty()) { "Le nom du client est obligatoire." }
        db.customerDao().upsert(
            current.copy(
                name = cleanName,
                phone = phone.trim().take(40),
                note = note.trim().take(240),
                updatedAtMillis = now(),
                pendingSync = true
            )
        )
    }

    suspend fun deleteCustomer(customerId: String): Result<Unit> = runCatching {
        db.withTransaction {
            db.customerDao().deleteById(customerId)
            db.pendingDeleteDao().insert(PendingDeleteEntity("customers", customerId, now()))
        }
    }

    suspend fun recordRepayment(
        customer: Customer,
        amount: Double,
        paymentMethod: PaymentMethod,
        note: String
    ): Result<Unit> = runCatching {
        val current = db.customerDao().getById(customer.id)
            ?: throw IllegalArgumentException("Client introuvable.")
        require(amount > 0.0) { "Le montant du remboursement doit être supérieur à 0." }
        require(amount <= current.balanceDue + 0.01) {
            "Le montant dépasse la dette restante du client."
        }
        val t = now()
        db.withTransaction {
            db.customerDao().upsert(
                current.copy(
                    totalPaid = current.totalPaid + amount,
                    balanceDue = (current.balanceDue - amount).coerceAtLeast(0.0),
                    updatedAtMillis = t,
                    pendingSync = true
                )
            )
            db.customerLedgerDao().upsert(
                CustomerLedgerEntity(
                    id = newId(),
                    customerId = current.id,
                    customerName = current.name,
                    type = CustomerLedgerType.REPAYMENT.name,
                    amount = amount,
                    paymentMethod = paymentMethod.name,
                    saleId = "",
                    note = note.trim().ifBlank { "Remboursement client" }.take(240),
                    createdAtMillis = t,
                    pendingSync = true
                )
            )
        }
    }

    companion object {
        private val ISO_DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    }
}
