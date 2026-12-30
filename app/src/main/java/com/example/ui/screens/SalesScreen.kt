package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CartItem
import com.example.data.CurrencyCode
import com.example.data.Customer
import com.example.data.DefaultProductCategories
import com.example.data.PaymentMethod
import com.example.data.Product
import com.example.data.Sale
import com.example.data.SaleMode
import com.example.data.SaleStatus
import com.example.data.formatMoney
import com.example.data.formatShortDateTime
import com.example.ui.components.BoutiqBadge
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CurrencyText
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterChipRow
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg

@Composable
fun SalesScreen(
    products: List<Product>,
    sales: List<Sale>,
    customers: List<Customer>,
    cart: List<CartItem>,
    currency: CurrencyCode,
    isBusy: Boolean,
    onAddToCart: (Product, SaleMode) -> Unit,
    onUpdateCartCount: (String, SaleMode, Int) -> Unit,
    onClearCart: () -> Unit,
    onCompleteSale: (PaymentMethod, Customer?, Double, String, () -> Unit) -> Unit,
    onCancelSale: (Sale) -> Unit,
    onGoToProducts: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tout") }
    var showCheckout by remember { mutableStateOf(false) }
    var saleToCancel by remember { mutableStateOf<Sale?>(null) }

    val categories by remember(products) {
        derivedStateOf {
            listOf("Tout") + (DefaultProductCategories + products.map { it.category }).distinct()
        }
    }

    val filteredProducts by remember(products, searchQuery, selectedCategory) {
        derivedStateOf {
            products.filter { p ->
                val matchesCat = selectedCategory == "Tout" || p.category.equals(selectedCategory, ignoreCase = true)
                val q = searchQuery.trim()
                val matchesQ = q.isEmpty() || p.name.contains(q, ignoreCase = true)
                matchesCat && matchesQ
            }
        }
    }

    val cartTotal = remember(cart) { cart.sumOf { it.lineTotal } }
    val cartProfit = remember(cart) { cart.sumOf { it.lineProfit } }
    val cartCount = remember(cart) { cart.sumOf { it.count } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = "Ventes & caisse",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Vendez au détail ou en gros : stock et bénéfice mis à jour automatiquement",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SecondaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Caisse") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Historique (${sales.size})") }
                )
            }

            if (selectedTab == 0) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Rechercher un produit à vendre...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        FilterChipRow(
                            options = categories,
                            selectedOption = selectedCategory,
                            onSelect = { selectedCategory = it }
                        )
                    }

                    if (filteredProducts.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                title = if (products.isEmpty()) "Aucun produit en rayon" else "Aucun résultat",
                                message = if (products.isEmpty()) {
                                    "Créez d'abord vos produits dans l'onglet Produits pour commencer à encaisser."
                                } else {
                                    "Aucun article ne correspond à votre recherche."
                                },
                                actionLabel = if (products.isEmpty()) "Ajouter un produit" else null,
                                onAction = if (products.isEmpty()) onGoToProducts else null
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = if (cart.isNotEmpty()) 110.dp else 24.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredProducts, key = { it.id }) { product ->
                                PosProductCard(
                                    product = product,
                                    currency = currency,
                                    onAddDetail = { onAddToCart(product, SaleMode.DETAIL) },
                                    onAddWholesale = { onAddToCart(product, SaleMode.GROS) }
                                )
                            }
                        }
                    }
                }
            } else {
                if (sales.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            title = "Aucune vente enregistrée",
                            message = "Validez votre première vente dans l'onglet Caisse pour consulter votre historique et vos bénéfices.",
                            showIllustration = false
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(sales, key = { it.id }) { sale ->
                            SaleHistoryCard(
                                sale = sale,
                                currency = currency,
                                onCancel = { saleToCancel = sale }
                            )
                        }
                        item { Spacer(Modifier.height(20.dp)) }
                    }
                }
            }
        }

        // Floating Cart Summary Bar
        AnimatedVisibility(
            visible = selectedTab == 0 && cart.isNotEmpty(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { showCheckout = true }
                    .testTag("open_checkout_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column {
                        Text(
                            text = "$cartCount article(s) • Encaisser",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "Bénéfice estimé : +${formatMoney(cartProfit, currency)}",
                            style = MonoAmountStyle.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatMoney(cartTotal, currency),
                            style = MonoAmountStyle.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.ShoppingCartCheckout,
                            contentDescription = "Encaisser",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }

    if (showCheckout) {
        CheckoutSheet(
            cart = cart,
            customers = customers,
            currency = currency,
            isBusy = isBusy,
            onUpdateCount = onUpdateCartCount,
            onClear = {
                onClearCart()
                showCheckout = false
            },
            onDismiss = { showCheckout = false },
            onConfirm = { method, customer, paid, note ->
                onCompleteSale(method, customer, paid, note) {
                    showCheckout = false
                }
            }
        )
    }

    saleToCancel?.let { sale ->
        ConfirmDeleteDialog(
            title = "Annuler cette vente ?",
            message = "Le montant de ${formatMoney(sale.totalAmount, currency)} sera annulé, les quantités vendues seront remises en stock et tout crédit client associé sera ajusté.",
            confirmLabel = "Annuler la vente",
            onConfirm = {
                onCancelSale(sale)
                saleToCancel = null
            },
            onDismiss = { saleToCancel = null }
        )
    }
}

@Composable
private fun PosProductCard(
    product: Product,
    currency: CurrencyCode,
    onAddDetail: () -> Unit,
    onAddWholesale: () -> Unit
) {
    val canSellWholesale = product.hasWholesale && product.stockQty >= product.unitsPerPack
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Stock : ${product.stockQty} ${product.retailUnit}(s) • Bén. +${formatMoney(product.unitProfit, currency)}/u.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (product.isOutOfStock) {
                    BoutiqBadge(
                        label = "Rupture",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                } else {
                    CurrencyText(
                        amount = product.retailPrice,
                        currency = currency,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 15.sp
                    )
                }
            }

            if (!product.isOutOfStock) {
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onAddDetail,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("1 ${product.retailUnit}", maxLines = 1)
                    }
                    if (product.hasWholesale) {
                        Surface(
                            color = if (canSellWholesale) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = canSellWholesale, onClick = onAddWholesale)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = "1 ${product.wholesaleUnit} • ${formatMoney(product.effectiveWholesalePrice, currency)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (canSellWholesale) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SaleHistoryCard(
    sale: Sale,
    currency: CurrencyCode,
    onCancel: () -> Unit
) {
    val isCancelled = sale.statusEnum == SaleStatus.CANCELLED
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatShortDateTime(sale.createdAt),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = buildString {
                            append(sale.paymentMethodEnum.label)
                            if (sale.customerName.isNotBlank()) append(" • ${sale.customerName}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BoutiqBadge(
                    label = sale.statusEnum.label,
                    containerColor = if (isCancelled) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        ProfitGreenBg
                    },
                    contentColor = if (isCancelled) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        ProfitGreen
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            sale.items.forEach { line ->
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        text = "${line.quantityUnits}× ${line.productName}" +
                            if (line.saleModeEnum == SaleMode.GROS) " (gros)" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatMoney(line.lineTotal, currency),
                        style = MonoAmountStyle.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    CurrencyText(
                        amount = sale.totalAmount,
                        currency = currency,
                        fontSize = 16.sp
                    )
                    if (!isCancelled) {
                        Text(
                            text = "Bénéfice réel : +${formatMoney(sale.grossProfit, currency)}",
                            style = MonoAmountStyle.copy(fontSize = 12.sp),
                            color = ProfitGreen
                        )
                    }
                    if (sale.creditAmount > 0.0 && !isCancelled) {
                        Text(
                            text = "Reste dû : ${formatMoney(sale.creditAmount, currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (!isCancelled) {
                    TextButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.Rounded.Cancel,
                            contentDescription = "Annuler la vente",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Annuler", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutSheet(
    cart: List<CartItem>,
    customers: List<Customer>,
    currency: CurrencyCode,
    isBusy: Boolean,
    onUpdateCount: (String, SaleMode, Int) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (PaymentMethod, Customer?, Double, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var selectedCustomer by remember { mutableStateOf<Customer?>(customers.firstOrNull()) }
    var cashGivenText by remember { mutableStateOf("") }
    var creditAdvanceText by remember { mutableStateOf("0") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val totalAmount = cart.sumOf { it.lineTotal }
    val totalCost = cart.sumOf { it.lineCost }
    val grossProfit = totalAmount - totalCost
    val cashGiven = cashGivenText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val changeDue = (cashGiven - totalAmount).coerceAtLeast(0.0)
    val creditAdvance = creditAdvanceText.replace(",", ".").toDoubleOrNull() ?: 0.0

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Valider la vente", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onClear) {
                    Text("Vider", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(8.dp))

            cart.forEach { item ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.product.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (item.saleMode == SaleMode.GROS) {
                                    "${item.count} ${item.product.wholesaleUnit}(s) • ${item.quantityUnits} u."
                                } else {
                                    "${item.count} ${item.product.retailUnit}(s)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMoney(item.lineTotal, currency),
                                style = MonoAmountStyle.copy(fontSize = 13.sp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    onUpdateCount(item.product.id, item.saleMode, item.count - 1)
                                }
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Diminuer", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "${item.count}",
                                style = MonoAmountStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            )
                            IconButton(
                                onClick = {
                                    onUpdateCount(item.product.id, item.saleMode, item.count + 1)
                                }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Augmenter", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                color = ProfitGreenBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Total à encaisser", style = MaterialTheme.typography.titleMedium, color = ProfitGreen)
                        Text(
                            formatMoney(totalAmount, currency),
                            style = MonoAmountStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ProfitGreen)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Bénéfice réalisé", style = MaterialTheme.typography.bodySmall, color = ProfitGreen)
                        Text(
                            "+${formatMoney(grossProfit, currency)}",
                            style = MonoAmountStyle.copy(fontSize = 13.sp, color = ProfitGreen)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Mode de paiement", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method.label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (paymentMethod == PaymentMethod.CASH) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = cashGivenText,
                    onValueChange = { cashGivenText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = { Text("Montant reçu du client (optionnel)") },
                    placeholder = { Text(totalAmount.toLong().toString()) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (cashGiven > totalAmount) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Monnaie à rendre : ${formatMoney(changeDue, currency)}",
                        style = MonoAmountStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (paymentMethod == PaymentMethod.CREDIT) {
                Spacer(Modifier.height(10.dp))
                if (customers.isEmpty()) {
                    Text(
                        text = "Ajoutez d'abord un client dans Plus → Clients pour enregistrer une vente à crédit.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text("Choisir le client *", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    FilterChipRow(
                        options = customers.map { it.name },
                        selectedOption = selectedCustomer?.name ?: "",
                        onSelect = { chosen ->
                            selectedCustomer = customers.firstOrNull { it.name == chosen }
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = creditAdvanceText,
                        onValueChange = { creditAdvanceText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("Acompte payé maintenant (${currency.symbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val remaining = (totalAmount - creditAdvance).coerceAtLeast(0.0)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Reste à crédit : ${formatMoney(remaining, currency)}",
                        style = MonoAmountStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optionnel)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    if (paymentMethod == PaymentMethod.CREDIT && selectedCustomer == null) {
                        error = "Veuillez sélectionner un client."
                    } else {
                        error = null
                        onConfirm(
                            paymentMethod,
                            if (paymentMethod == PaymentMethod.CREDIT) selectedCustomer else null,
                            if (paymentMethod == PaymentMethod.CREDIT) creditAdvance else totalAmount,
                            note
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_sale_button")
            ) {
                Text("Confirmer la vente • ${formatMoney(totalAmount, currency)}")
            }
        }
    }
}
