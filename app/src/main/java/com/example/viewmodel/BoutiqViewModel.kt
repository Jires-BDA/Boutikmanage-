package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CartItem
import com.example.data.CurrencyCode
import com.example.data.Customer
import com.example.data.CustomerLedgerEntry
import com.example.data.DayTrendPoint
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.PaymentMethod
import com.example.data.PeriodFinancialSummary
import com.example.data.PreferencesStore
import com.example.data.PriceHistoryEntry
import com.example.data.Product
import com.example.data.ProductProfitRank
import com.example.data.ReportPeriod
import com.example.data.Sale
import com.example.data.SaleMode
import com.example.data.SaleStatus
import com.example.data.Shop
import com.example.data.StockMovement
import com.example.data.dayShortLabel
import com.example.data.friendlyFirestoreMessage
import com.example.data.isoDateDaysAgo
import com.example.data.local.LocalShopRepository
import com.example.data.startOfDayMillis
import com.example.data.startOfMonthIsoDate
import com.example.data.startOfMonthMillis
import com.example.data.sync.CloudSyncEngine
import com.example.data.sync.NetworkMonitor
import com.example.data.sync.SyncPhase
import com.example.data.timestampToIsoDate
import com.example.data.todayIsoDate
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class BoutiqViewModel(
    private val repository: LocalShopRepository,
    private val syncEngine: CloudSyncEngine,
    private val networkMonitor: NetworkMonitor,
    private val preferencesStore: PreferencesStore
) : ViewModel() {

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // --- Auth & Auto-Sync State ---
    private val _currentUid = MutableStateFlow(Firebase.auth.currentUser?.uid)
    private val _userEmail = MutableStateFlow(Firebase.auth.currentUser?.email)
    val userEmail: StateFlow<String?> = _userEmail.asStateFlow()

    val isSignedIn: StateFlow<Boolean> = _currentUid
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), _currentUid.value != null)

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), networkMonitor.isCurrentlyOnline())

    val pendingSyncCount: StateFlow<Int> = repository.observePendingSyncCount()
        .catch { emit(0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val lastSyncMillis: StateFlow<Long> = preferencesStore.lastSyncMillis
        .catch { emit(0L) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0L)

    private val _isSyncing = MutableStateFlow(false)
    private val _lastSyncFailed = MutableStateFlow(false)

    private data class SyncInputs(
        val signedIn: Boolean,
        val online: Boolean,
        val syncing: Boolean,
        val failed: Boolean,
        val pending: Int
    )

    val syncPhase: StateFlow<SyncPhase> = combine(
        isSignedIn,
        isOnline,
        _isSyncing,
        _lastSyncFailed,
        pendingSyncCount
    ) { signedIn, online, syncing, failed, pending ->
        SyncInputs(signedIn, online, syncing, failed, pending)
    }.map { s ->
        when {
            !s.signedIn -> SyncPhase.LOCAL_ONLY
            s.syncing -> SyncPhase.SYNCING
            !s.online -> SyncPhase.OFFLINE_PENDING
            s.failed -> SyncPhase.ERROR
            s.pending > 0 -> SyncPhase.OFFLINE_PENDING
            else -> SyncPhase.SYNCED
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        if (_currentUid.value == null) SyncPhase.LOCAL_ONLY else SyncPhase.OFFLINE_PENDING
    )

    // --- Local Room Reactive Streams ---
    val shopState: StateFlow<UiState<Shop?>> = repository.observeShop()
        .asUiState("Impossible de charger les informations de la boutique.")

    val productsState: StateFlow<UiState<List<Product>>> = repository.observeProducts()
        .asUiState("Impossible de charger les produits.")

    val priceHistoryState: StateFlow<UiState<List<PriceHistoryEntry>>> = repository.observePriceHistory()
        .asUiState("Impossible de charger l'historique des prix.")

    val stockMovementsState: StateFlow<UiState<List<StockMovement>>> = repository.observeStockMovements()
        .asUiState("Impossible de charger les mouvements de stock.")

    val salesState: StateFlow<UiState<List<Sale>>> = repository.observeSales()
        .asUiState("Impossible de charger les ventes.")

    val expensesState: StateFlow<UiState<List<Expense>>> = repository.observeExpenses()
        .asUiState("Impossible de charger les dépenses.")

    val customersState: StateFlow<UiState<List<Customer>>> = repository.observeCustomers()
        .asUiState("Impossible de charger les clients.")

    val customerLedgerState: StateFlow<UiState<List<CustomerLedgerEntry>>> = repository.observeCustomerLedger()
        .asUiState("Impossible de charger l'historique des crédits.")

    // Convenience lists for analytics & mutations
    val products: StateFlow<List<Product>> = productsState
        .map { (it as? UiState.Success)?.data ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sales: StateFlow<List<Sale>> = salesState
        .map { (it as? UiState.Success)?.data ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val expenses: StateFlow<List<Expense>> = expensesState
        .map { (it as? UiState.Success)?.data ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customers: StateFlow<List<Customer>> = customersState
        .map { (it as? UiState.Success)?.data ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val currency: StateFlow<CurrencyCode> = shopState
        .map { (it as? UiState.Success)?.data?.currencyEnum ?: CurrencyCode.XAF }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CurrencyCode.XAF)

    val shopName: StateFlow<String> = shopState
        .map { (it as? UiState.Success)?.data?.name ?: "Ma Boutique" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "Ma Boutique")

    // Financial summaries derived purely from real recorded data
    val todaySummary: StateFlow<PeriodFinancialSummary> = combine(sales, expenses) { s, e ->
        computeSummary(s, e, ReportPeriod.TODAY)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PeriodFinancialSummary())

    val weekSummary: StateFlow<PeriodFinancialSummary> = combine(sales, expenses) { s, e ->
        computeSummary(s, e, ReportPeriod.WEEK)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PeriodFinancialSummary())

    val monthSummary: StateFlow<PeriodFinancialSummary> = combine(sales, expenses) { s, e ->
        computeSummary(s, e, ReportPeriod.MONTH)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PeriodFinancialSummary())

    val sevenDayTrend: StateFlow<List<DayTrendPoint>> = combine(sales, expenses) { s, e ->
        computeSevenDayTrend(s, e)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- POS Shopping Cart ---
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureLocalShopExists()
        }
        // Automatically sync whenever internet connectivity returns and a Google account is linked
        viewModelScope.launch {
            combine(networkMonitor.isOnline, _currentUid) { online, uid ->
                online && uid != null
            }
                .distinctUntilChanged()
                .collect { canSync ->
                    if (canSync) {
                        triggerAutoSync(showFeedback = false)
                    }
                }
        }
    }

    fun onAuthStateChanged(user: FirebaseUser?) {
        val previousUid = _currentUid.value
        val newUid = user?.uid
        _currentUid.value = newUid
        _userEmail.value = user?.email

        if (newUid != null && previousUid != newUid) {
            _lastSyncFailed.value = false
            _messages.trySend("Compte connecté. Sauvegarde automatique activée.")
            triggerAutoSync(showFeedback = true)
        } else if (newUid == null && previousUid != null) {
            _lastSyncFailed.value = false
            _isSyncing.value = false
            _messages.trySend("Déconnecté. Vos données restent enregistrées sur ce téléphone.")
        }
    }

    fun syncNow() {
        if (_currentUid.value == null) {
            _messages.trySend("Connectez votre compte Google pour sauvegarder dans le cloud.")
            return
        }
        if (!networkMonitor.isCurrentlyOnline()) {
            _messages.trySend("Pas de connexion Internet. La sauvegarde démarrera automatiquement au retour du réseau.")
            return
        }
        triggerAutoSync(showFeedback = true)
    }

    private fun triggerAutoSync(showFeedback: Boolean) {
        if (_currentUid.value == null) return
        if (!networkMonitor.isCurrentlyOnline()) return
        if (_isSyncing.value) return

        viewModelScope.launch {
            _isSyncing.value = true
            _lastSyncFailed.value = false
            val result = try {
                syncEngine.syncIfPossible()
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isSyncing.value = false
            }
            result.onSuccess { pushed ->
                _lastSyncFailed.value = false
                if (showFeedback) {
                    if (pushed > 0) {
                        _messages.trySend("Sauvegarde terminée ($pushed modification(s) envoyée(s)).")
                    } else {
                        _messages.trySend("Toutes vos données sont déjà à jour dans le cloud.")
                    }
                }
            }.onFailure { err ->
                _lastSyncFailed.value = true
                if (showFeedback) {
                    _messages.trySend(
                        friendlyFirestoreMessage(
                            err,
                            "Synchronisation différée. Elle reprendra automatiquement au retour de la connexion."
                        )
                    )
                }
            }
        }
    }

    fun addToCart(product: Product, mode: SaleMode = SaleMode.DETAIL) {
        val current = _cart.value.toMutableList()
        val effectiveMode = if (mode == SaleMode.GROS && !product.hasWholesale) SaleMode.DETAIL else mode
        val index = current.indexOfFirst { it.product.id == product.id && it.saleMode == effectiveMode }
        val unitsToAdd = if (effectiveMode == SaleMode.GROS) product.unitsPerPack else 1
        val alreadyInCartUnits = current.filter { it.product.id == product.id }.sumOf { it.quantityUnits }
        if (alreadyInCartUnits + unitsToAdd > product.stockQty) {
            _messages.trySend("Stock insuffisant pour ${product.name} (${product.stockQty} ${product.retailUnit} dispo).")
            return
        }
        if (index >= 0) {
            current[index] = current[index].copy(count = current[index].count + 1)
        } else {
            current.add(CartItem(product = product, saleMode = effectiveMode, count = 1))
        }
        _cart.value = current
    }

    fun updateCartItemCount(productId: String, mode: SaleMode, newCount: Int) {
        val current = _cart.value.toMutableList()
        val index = current.indexOfFirst { it.product.id == productId && it.saleMode == mode }
        if (index < 0) return
        if (newCount <= 0) {
            current.removeAt(index)
            _cart.value = current
            return
        }
        val item = current[index]
        val otherUnits = current
            .filterIndexed { i, c -> i != index && c.product.id == productId }
            .sumOf { it.quantityUnits }
        val unitsNeeded = if (mode == SaleMode.GROS && item.product.hasWholesale) {
            newCount * item.product.unitsPerPack
        } else {
            newCount
        }
        if (otherUnits + unitsNeeded > item.product.stockQty) {
            _messages.trySend("Stock max atteint pour ${item.product.name}.")
            return
        }
        current[index] = item.copy(count = newCount)
        _cart.value = current
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    // --- Local-First Mutations (Auto-Sync Silently When Online & Signed In) ---
    fun createShop(
        name: String,
        currency: CurrencyCode,
        phone: String = "",
        address: String = "",
        onSuccess: () -> Unit = {}
    ) = launchMutation("Boutique enregistrée.", onSuccess) {
        repository.saveShop(name, currency, phone, address)
    }

    fun updateShop(
        name: String,
        currency: CurrencyCode,
        phone: String,
        address: String,
        onSuccess: () -> Unit = {}
    ) = launchMutation("Paramètres mis à jour.", onSuccess) {
        repository.saveShop(name, currency, phone, address)
    }

    fun addProduct(
        name: String,
        category: String,
        retailUnit: String,
        wholesaleUnit: String,
        unitsPerPack: Int,
        buyPricePack: Double,
        retailPrice: Double,
        wholesalePrice: Double,
        stockQty: Int,
        lowStockThreshold: Int,
        onSuccess: () -> Unit = {}
    ) = launchMutation("Produit ajouté avec succès.", onSuccess) {
        repository.addProduct(
            name, category, retailUnit, wholesaleUnit, unitsPerPack,
            buyPricePack, retailPrice, wholesalePrice, stockQty, lowStockThreshold
        ).map { }
    }

    fun updateProduct(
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
        priceChangeNote: String,
        onSuccess: () -> Unit = {}
    ) = launchMutation("Produit mis à jour (historique conservé).", onSuccess) {
        repository.updateProduct(
            existing, name, category, retailUnit, wholesaleUnit, unitsPerPack,
            buyPricePack, retailPrice, wholesalePrice, lowStockThreshold, priceChangeNote
        )
    }

    fun deleteProduct(productId: String, onSuccess: () -> Unit = {}) =
        launchMutation("Produit supprimé.", onSuccess) {
            repository.deleteProduct(productId)
        }

    fun restockProduct(
        product: Product,
        isPackMode: Boolean,
        count: Int,
        totalPurchaseCost: Double,
        newRetailPrice: Double?,
        recordAsExpense: Boolean,
        note: String,
        onSuccess: () -> Unit = {}
    ) = launchMutation("Approvisionnement enregistré et stock mis à jour.", onSuccess) {
        repository.restockProduct(
            product, isPackMode, count, totalPurchaseCost, newRetailPrice, recordAsExpense, note
        )
    }

    fun adjustStock(
        product: Product,
        newStockQty: Int,
        note: String,
        onSuccess: () -> Unit = {}
    ) = launchMutation("Stock ajusté.", onSuccess) {
        repository.adjustStock(product, newStockQty, note)
    }

    fun completeSale(
        paymentMethod: PaymentMethod,
        customer: Customer?,
        amountPaidInput: Double,
        note: String,
        onSuccess: (String) -> Unit = {}
    ) {
        val currentCart = _cart.value
        if (currentCart.isEmpty()) {
            _messages.trySend("Votre panier est vide.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val latestMap = products.value.associateBy { it.id }
            val syncedCart = currentCart.mapNotNull { item ->
                val fresh = latestMap[item.product.id] ?: return@mapNotNull null
                item.copy(product = fresh)
            }
            val result = repository.completeSale(syncedCart, paymentMethod, customer, amountPaidInput, note)
            _isBusy.value = false
            result.onSuccess { saleId ->
                _cart.value = emptyList()
                _messages.trySend("Vente validée ! Stock mis à jour automatiquement.")
                triggerAutoSync(showFeedback = false)
                onSuccess(saleId)
            }.onFailure { err ->
                _messages.trySend(err.message ?: "Erreur lors de l'enregistrement de la vente.")
            }
        }
    }

    fun cancelSale(sale: Sale, reason: String = "Annulation de vente") {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.cancelSale(sale, reason)
            _isBusy.value = false
            result.onSuccess {
                _messages.trySend("Vente annulée et stock restauré.")
                triggerAutoSync(showFeedback = false)
            }.onFailure { err ->
                _messages.trySend(err.message ?: "Impossible d'annuler cette vente.")
            }
        }
    }

    fun addExpense(
        category: ExpenseCategory,
        amount: Double,
        description: String,
        expenseDate: String,
        onSuccess: () -> Unit = {}
    ) = launchMutation("Dépense enregistrée.", onSuccess) {
        repository.addExpense(category, amount, description, expenseDate)
    }

    fun updateExpense(
        expenseId: String,
        category: ExpenseCategory,
        amount: Double,
        description: String,
        expenseDate: String,
        onSuccess: () -> Unit = {}
    ) = launchMutation("Dépense mise à jour.", onSuccess) {
        repository.updateExpense(expenseId, category, amount, description, expenseDate)
    }

    fun deleteExpense(expenseId: String) = launchMutation("Dépense supprimée.") {
        repository.deleteExpense(expenseId)
    }

    fun addCustomer(
        name: String,
        phone: String,
        note: String,
        initialDebt: Double = 0.0,
        onSuccess: () -> Unit = {}
    ) = launchMutation("Client enregistré.", onSuccess) {
        repository.addCustomer(name, phone, note, initialDebt).map { }
    }

    fun updateCustomer(
        customerId: String,
        name: String,
        phone: String,
        note: String,
        onSuccess: () -> Unit = {}
    ) = launchMutation("Client mis à jour.", onSuccess) {
        repository.updateCustomer(customerId, name, phone, note)
    }

    fun deleteCustomer(customerId: String) = launchMutation("Client supprimé.") {
        repository.deleteCustomer(customerId)
    }

    fun recordRepayment(
        customer: Customer,
        amount: Double,
        paymentMethod: PaymentMethod,
        note: String,
        onSuccess: () -> Unit = {}
    ) = launchMutation("Remboursement enregistré.", onSuccess) {
        repository.recordRepayment(customer, amount, paymentMethod, note)
    }

    fun notifyMessage(msg: String) {
        _messages.trySend(msg)
    }

    private fun launchMutation(
        successMessage: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                _messages.trySend(successMessage)
                triggerAutoSync(showFeedback = false)
                onSuccess()
            }.onFailure { err ->
                _messages.trySend(err.message ?: "Une erreur est survenue.")
            }
        }
    }

    private fun <T> Flow<T>.asUiState(errorFallback: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(UiState.Error(error.message ?: errorFallback))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    companion object {
        private fun computeSummary(
            allSales: List<Sale>,
            allExpenses: List<Expense>,
            period: ReportPeriod
        ): PeriodFinancialSummary {
            val minTimeMillis = when (period) {
                ReportPeriod.TODAY -> startOfDayMillis(0)
                ReportPeriod.WEEK -> startOfDayMillis(6)
                ReportPeriod.MONTH -> startOfMonthMillis()
            }
            val minIsoDate = when (period) {
                ReportPeriod.TODAY -> todayIsoDate()
                ReportPeriod.WEEK -> isoDateDaysAgo(6)
                ReportPeriod.MONTH -> startOfMonthIsoDate()
            }

            val periodSales = allSales.filter { sale ->
                sale.statusEnum == SaleStatus.COMPLETED &&
                    (sale.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= minTimeMillis
            }

            val periodExpenses = allExpenses.filter { exp -> exp.expenseDate >= minIsoDate }

            val revenue = periodSales.sumOf { it.totalAmount }
            val cogs = periodSales.sumOf { it.totalCost }
            val grossProfit = periodSales.sumOf { it.grossProfit }
            val opExpenses = periodExpenses
                .filter { it.categoryEnum.countsInNetProfit }
                .sumOf { it.amount }
            val merchPurchases = periodExpenses
                .filter { !it.categoryEnum.countsInNetProfit }
                .sumOf { it.amount }

            val paymentMap = periodSales.groupBy { it.paymentMethodEnum }
                .mapValues { (_, list) -> list.sumOf { it.totalAmount } }

            val rankMap = mutableMapOf<String, ProductProfitRank>()
            for (sale in periodSales) {
                for (line in sale.items) {
                    val existing = rankMap[line.productName]
                    if (existing == null) {
                        rankMap[line.productName] = ProductProfitRank(
                            productName = line.productName,
                            unitsSold = line.quantityUnits,
                            revenue = line.lineTotal,
                            profit = line.lineProfit
                        )
                    } else {
                        rankMap[line.productName] = existing.copy(
                            unitsSold = existing.unitsSold + line.quantityUnits,
                            revenue = existing.revenue + line.lineTotal,
                            profit = existing.profit + line.lineProfit
                        )
                    }
                }
            }

            return PeriodFinancialSummary(
                revenue = revenue,
                costOfGoodsSold = cogs,
                grossProfit = grossProfit,
                operatingExpenses = opExpenses,
                merchandisePurchases = merchPurchases,
                salesCount = periodSales.size,
                paymentBreakdown = paymentMap,
                topProducts = rankMap.values.sortedByDescending { it.profit }.take(6)
            )
        }

        private fun computeSevenDayTrend(
            allSales: List<Sale>,
            allExpenses: List<Expense>
        ): List<DayTrendPoint> {
            val completedSales = allSales.filter { it.statusEnum == SaleStatus.COMPLETED }
            val salesByDate = completedSales.groupBy { timestampToIsoDate(it.createdAt) }
            val opExpensesByDate = allExpenses
                .filter { it.categoryEnum.countsInNetProfit }
                .groupBy { it.expenseDate }

            return (6 downTo 0).map { daysAgo ->
                val dateKey = isoDateDaysAgo(daysAgo)
                val daySales = salesByDate[dateKey].orEmpty()
                val dayOpExp = opExpensesByDate[dateKey].orEmpty().sumOf { it.amount }
                DayTrendPoint(
                    label = if (daysAgo == 0) "Auj." else dayShortLabel(daysAgo),
                    dateKey = dateKey,
                    revenue = daySales.sumOf { it.totalAmount },
                    grossProfit = daySales.sumOf { it.grossProfit },
                    operatingExpenses = dayOpExp
                )
            }
        }
    }
}
