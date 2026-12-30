package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.PreferencesStore
import com.example.data.ThemePreference
import com.example.data.local.BoutiqDatabase
import com.example.data.local.LocalShopRepository
import com.example.data.sync.CloudSyncEngine
import com.example.data.sync.NetworkMonitor
import com.example.viewmodel.BoutiqViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class BoutiqDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isPrimaryBottomTab: Boolean
) {
    DASHBOARD("Accueil", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, true),
    PRODUCTS("Produits", Icons.Rounded.ShoppingBag, Icons.Outlined.ShoppingBag, true),
    SALES("Ventes", Icons.Rounded.PointOfSale, Icons.Outlined.PointOfSale, true),
    STOCK("Stocks", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, true),
    EXPENSES("Dépenses", Icons.Rounded.MoneyOff, Icons.Outlined.MoneyOff, false),
    CUSTOMERS("Clients", Icons.Rounded.People, Icons.Outlined.People, false),
    REPORTS("Rapports", Icons.Rounded.Analytics, Icons.Outlined.Analytics, false),
    SETTINGS("Paramètres", Icons.Rounded.Settings, Icons.Outlined.Settings, false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoutiqAppShell(
    preferencesStore: PreferencesStore,
    themePreference: ThemePreference,
    onChangeTheme: (ThemePreference) -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BoutiqViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val db = BoutiqDatabase.getInstance(appContext)
                val networkMonitor = NetworkMonitor(appContext)
                BoutiqViewModel(
                    repository = LocalShopRepository(db),
                    syncEngine = CloudSyncEngine(
                        context = appContext,
                        localDb = db,
                        preferencesStore = preferencesStore,
                        networkMonitor = networkMonitor
                    ),
                    networkMonitor = networkMonitor,
                    preferencesStore = preferencesStore
                )
            }
        }
    )

    DisposableEffect(viewModel) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            viewModel.onAuthStateChanged(auth.currentUser)
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val shopState by viewModel.shopState.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val priceHistoryState by viewModel.priceHistoryState.collectAsStateWithLifecycle()
    val movementsState by viewModel.stockMovementsState.collectAsStateWithLifecycle()
    val sales by viewModel.sales.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val ledgerState by viewModel.customerLedgerState.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val shopName by viewModel.shopName.collectAsStateWithLifecycle()
    val todaySummary by viewModel.todaySummary.collectAsStateWithLifecycle()
    val weekSummary by viewModel.weekSummary.collectAsStateWithLifecycle()
    val monthSummary by viewModel.monthSummary.collectAsStateWithLifecycle()
    val trendPoints by viewModel.sevenDayTrend.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val isSignedIn by viewModel.isSignedIn.collectAsStateWithLifecycle()
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val syncPhase by viewModel.syncPhase.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val lastSyncMillis by viewModel.lastSyncMillis.collectAsStateWithLifecycle()

    val priceHistory = (priceHistoryState as? UiState.Success)?.data ?: emptyList()
    val movements = (movementsState as? UiState.Success)?.data ?: emptyList()
    val ledger = (ledgerState as? UiState.Success)?.data ?: emptyList()
    val currentShop = (shopState as? UiState.Success)?.data

    var currentDestination by remember { mutableStateOf(BoutiqDestination.DASHBOARD) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showAuthOverlay by remember { mutableStateOf(false) }
    var openAddProductImmediately by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (showAuthOverlay) {
        AuthScreen(
            pendingSyncCount = pendingSyncCount,
            onAuthSuccess = {
                showAuthOverlay = false
                viewModel.onAuthStateChanged(Firebase.auth.currentUser)
            },
            onBack = { showAuthOverlay = false }
        )
        return
    }

    // Back handler returns secondary screens back to Accueil
    BackHandler(enabled = currentDestination != BoutiqDestination.DASHBOARD) {
        currentDestination = BoutiqDestination.DASHBOARD
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isExpanded = maxWidth >= 700.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isExpanded) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.height(12.dp))
                    BoutiqDestination.entries.forEach { dest ->
                        val selected = currentDestination == dest
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentDestination = dest },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label, maxLines = 1) }
                        )
                    }
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!isExpanded) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            BoutiqDestination.entries
                                .filter { it.isPrimaryBottomTab }
                                .forEach { dest ->
                                    val selected = currentDestination == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentDestination = dest },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label, maxLines = 1) }
                                    )
                                }
                            val moreSelected = !currentDestination.isPrimaryBottomTab
                            NavigationBarItem(
                                selected = moreSelected,
                                onClick = { showMoreSheet = true },
                                icon = {
                                    Icon(
                                        imageVector = if (moreSelected) Icons.Rounded.MoreHoriz else Icons.Outlined.MoreHoriz,
                                        contentDescription = "Plus"
                                    )
                                },
                                label = { Text("Plus", maxLines = 1) }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (shopState is UiState.Loading) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        when (currentDestination) {
                            BoutiqDestination.DASHBOARD -> DashboardScreen(
                                shopName = shopName,
                                currency = currency,
                                todaySummary = todaySummary,
                                trendPoints = trendPoints,
                                products = products,
                                recentSales = sales,
                                customers = customers,
                                isSignedIn = isSignedIn,
                                syncPhase = syncPhase,
                                pendingSyncCount = pendingSyncCount,
                                onRequestBackup = { showAuthOverlay = true },
                                onGoToSales = { currentDestination = BoutiqDestination.SALES },
                                onGoToProducts = {
                                    openAddProductImmediately = true
                                    currentDestination = BoutiqDestination.PRODUCTS
                                },
                                onGoToStock = { currentDestination = BoutiqDestination.STOCK },
                                onGoToExpenses = { currentDestination = BoutiqDestination.EXPENSES },
                                onGoToCustomers = { currentDestination = BoutiqDestination.CUSTOMERS },
                                onGoToReports = { currentDestination = BoutiqDestination.REPORTS },
                                onGoToSettings = { currentDestination = BoutiqDestination.SETTINGS }
                            )

                            BoutiqDestination.PRODUCTS -> ProductsScreen(
                                products = products,
                                priceHistory = priceHistory,
                                currency = currency,
                                isBusy = isBusy,
                                openAddImmediately = openAddProductImmediately,
                                onConsumeOpenAdd = { openAddProductImmediately = false },
                                onAddProduct = viewModel::addProduct,
                                onUpdateProduct = viewModel::updateProduct,
                                onDeleteProduct = viewModel::deleteProduct
                            )

                            BoutiqDestination.SALES -> SalesScreen(
                                products = products,
                                sales = sales,
                                customers = customers,
                                cart = cart,
                                currency = currency,
                                isBusy = isBusy,
                                onAddToCart = viewModel::addToCart,
                                onUpdateCartCount = viewModel::updateCartItemCount,
                                onClearCart = viewModel::clearCart,
                                onCompleteSale = { method, customer, paid, note, onDone ->
                                    viewModel.completeSale(method, customer, paid, note) {
                                        onDone()
                                    }
                                },
                                onCancelSale = viewModel::cancelSale,
                                onGoToProducts = {
                                    openAddProductImmediately = true
                                    currentDestination = BoutiqDestination.PRODUCTS
                                }
                            )

                            BoutiqDestination.STOCK -> StockScreen(
                                products = products,
                                movements = movements,
                                currency = currency,
                                isBusy = isBusy,
                                onRestock = viewModel::restockProduct,
                                onAdjust = viewModel::adjustStock,
                                onGoToProducts = {
                                    openAddProductImmediately = true
                                    currentDestination = BoutiqDestination.PRODUCTS
                                }
                            )

                            BoutiqDestination.EXPENSES -> ExpensesScreen(
                                expenses = expenses,
                                currency = currency,
                                isBusy = isBusy,
                                showBackButton = !isExpanded,
                                onBack = { currentDestination = BoutiqDestination.DASHBOARD },
                                onAddExpense = viewModel::addExpense,
                                onUpdateExpense = viewModel::updateExpense,
                                onDeleteExpense = viewModel::deleteExpense
                            )

                            BoutiqDestination.CUSTOMERS -> CustomersScreen(
                                customers = customers,
                                ledger = ledger,
                                currency = currency,
                                isBusy = isBusy,
                                showBackButton = !isExpanded,
                                onBack = { currentDestination = BoutiqDestination.DASHBOARD },
                                onAddCustomer = viewModel::addCustomer,
                                onUpdateCustomer = viewModel::updateCustomer,
                                onDeleteCustomer = viewModel::deleteCustomer,
                                onRecordRepayment = viewModel::recordRepayment
                            )

                            BoutiqDestination.REPORTS -> ReportsScreen(
                                todaySummary = todaySummary,
                                weekSummary = weekSummary,
                                monthSummary = monthSummary,
                                trendPoints = trendPoints,
                                currency = currency,
                                showBackButton = !isExpanded,
                                onBack = { currentDestination = BoutiqDestination.DASHBOARD }
                            )

                            BoutiqDestination.SETTINGS -> SettingsScreen(
                                shop = currentShop,
                                isSignedIn = isSignedIn,
                                userEmail = userEmail,
                                isOnline = isOnline,
                                syncPhase = syncPhase,
                                pendingSyncCount = pendingSyncCount,
                                lastSyncMillis = lastSyncMillis,
                                themePreference = themePreference,
                                isBusy = isBusy,
                                showBackButton = !isExpanded,
                                onBack = { currentDestination = BoutiqDestination.DASHBOARD },
                                onSaveShop = { name, curr, phone, addr ->
                                    viewModel.updateShop(name, curr, phone, addr)
                                },
                                onChangeTheme = onChangeTheme,
                                onRequestSignIn = { showAuthOverlay = true },
                                onSyncNow = { viewModel.syncNow() },
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMoreSheet) {
        ModalBottomSheet(onDismissRequest = { showMoreSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Gestion avancée",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(Modifier.height(12.dp))
                BoutiqDestination.entries
                    .filter { !it.isPrimaryBottomTab }
                    .forEach { dest ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    showMoreSheet = false
                                    currentDestination = dest
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Icon(
                                    imageVector = dest.selectedIcon,
                                    contentDescription = dest.label,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(dest.label, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = when (dest) {
                                            BoutiqDestination.EXPENSES -> "Transport, loyer, électricité, achats stock"
                                            BoutiqDestination.CUSTOMERS -> "Ventes à crédit, dettes et remboursements"
                                            BoutiqDestination.REPORTS -> "Chiffre d'affaires, bénéfice brut & net"
                                            BoutiqDestination.SETTINGS -> "Sauvegarde cloud, boutique, devise, thème"
                                            else -> ""
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
            }
        }
    }
}
