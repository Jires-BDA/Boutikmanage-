package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import com.example.data.CurrencyCode
import com.example.data.DefaultProductCategories
import com.example.data.DefaultRetailUnits
import com.example.data.DefaultWholesaleUnits
import com.example.data.PriceHistoryEntry
import com.example.data.Product
import com.example.data.formatMoney
import com.example.data.formatShortDateTime
import com.example.ui.components.BoutiqBadge
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterChipRow
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg

@Composable
fun ProductsScreen(
    products: List<Product>,
    priceHistory: List<PriceHistoryEntry>,
    currency: CurrencyCode,
    isBusy: Boolean,
    openAddImmediately: Boolean = false,
    onConsumeOpenAdd: () -> Unit = {},
    onAddProduct: (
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
        onSuccess: () -> Unit
    ) -> Unit,
    onUpdateProduct: (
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
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteProduct: (String, () -> Unit) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tout") }
    var showFormSheet by remember { mutableStateOf(openAddImmediately) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var historyProduct by remember { mutableStateOf<Product?>(null) }
    var deletingProduct by remember { mutableStateOf<Product?>(null) }

    if (openAddImmediately) {
        onConsumeOpenAdd()
    }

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
                val matchesQuery = q.isEmpty() ||
                    p.name.contains(q, ignoreCase = true) ||
                    p.category.contains(q, ignoreCase = true)
                matchesCat && matchesQuery
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProduct = null
                    showFormSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_product_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Ajouter un produit")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = "Produits & prix",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${products.size} produit(s) • Conversion gros ↔ détail intégrée",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Rechercher un produit...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("products_search_input")
                )
                Spacer(Modifier.height(10.dp))
                FilterChipRow(
                    options = categories,
                    selectedOption = selectedCategory,
                    onSelect = { selectedCategory = it }
                )
            }

            if (filteredProducts.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = if (products.isEmpty()) "Aucun produit enregistré" else "Aucun résultat",
                        message = if (products.isEmpty()) {
                            "Ajoutez vos marchandises en précisant le prix du carton ou unitaire : BoutikManage calcule votre bénéfice automatiquement."
                        } else {
                            "Essayez un autre mot-clé ou changez de catégorie."
                        },
                        actionLabel = if (products.isEmpty()) "Ajouter un produit" else null,
                        onAction = if (products.isEmpty()) {
                            { editingProduct = null; showFormSheet = true }
                        } else null
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
                        ProductCard(
                            product = product,
                            currency = currency,
                            onEdit = {
                                editingProduct = product
                                showFormSheet = true
                            },
                            onHistory = { historyProduct = product },
                            onDelete = { deletingProduct = product }
                        )
                    }
                }
            }
        }
    }

    if (showFormSheet) {
        ProductFormSheet(
            existing = editingProduct,
            currency = currency,
            isBusy = isBusy,
            onDismiss = { showFormSheet = false },
            onSave = { name, cat, retailUnit, wholesaleUnit, unitsPerPack, buyPack, retailPrice, wholesalePrice, stockQty, threshold, note ->
                val target = editingProduct
                if (target == null) {
                    onAddProduct(
                        name, cat, retailUnit, wholesaleUnit, unitsPerPack,
                        buyPack, retailPrice, wholesalePrice, stockQty, threshold
                    ) { showFormSheet = false }
                } else {
                    onUpdateProduct(
                        target, name, cat, retailUnit, wholesaleUnit, unitsPerPack,
                        buyPack, retailPrice, wholesalePrice, threshold, note
                    ) { showFormSheet = false }
                }
            }
        )
    }

    historyProduct?.let { prod ->
        PriceHistorySheet(
            product = prod,
            entries = priceHistory.filter { it.productId == prod.id },
            currency = currency,
            onDismiss = { historyProduct = null }
        )
    }

    deletingProduct?.let { prod ->
        ConfirmDeleteDialog(
            title = "Supprimer « ${prod.name} » ?",
            message = "Le produit sera retiré de votre catalogue. Les ventes passées et l'historique des prix restent conservés.",
            onConfirm = {
                onDeleteProduct(prod.id) { deletingProduct = null }
            },
            onDismiss = { deletingProduct = null }
        )
    }
}

@Composable
private fun ProductCard(
    product: Product,
    currency: CurrencyCode,
    onEdit: () -> Unit,
    onHistory: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onEdit)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (product.hasWholesale) {
                            "${product.category} • 1 ${product.wholesaleUnit} = ${product.unitsPerPack} ${product.retailUnit}(s)"
                        } else {
                            "${product.category} • Unité : ${product.retailUnit}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BoutiqBadge(
                    label = when {
                        product.isOutOfStock -> "Rupture"
                        product.isLowStock -> "${product.stockQty} ${product.retailUnit}"
                        else -> "${product.stockQty} ${product.retailUnit}"
                    },
                    containerColor = when {
                        product.isOutOfStock -> MaterialTheme.colorScheme.errorContainer
                        product.isLowStock -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = when {
                        product.isOutOfStock -> MaterialTheme.colorScheme.onErrorContainer
                        product.isLowStock -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }

            Spacer(Modifier.height(10.dp))

            // Price & Profit strip
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    PriceColumn("Coût unit.", formatMoney(product.unitCost, currency))
                    PriceColumn("Vente unit.", formatMoney(product.retailPrice, currency))
                    PriceColumn(
                        label = "Bénéfice/u.",
                        value = "+${formatMoney(product.unitProfit, currency)}",
                        isProfit = product.unitProfit >= 0
                    )
                }
            }

            if (product.hasWholesale) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Lot (${product.wholesaleUnit}) : achat ${formatMoney(product.buyPricePack, currency)} • bénéfice potentiel +${formatMoney(product.packPotentialProfit, currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ProfitGreen
                )
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onHistory) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Historique des prix",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Modifier le produit",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Supprimer le produit",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PriceColumn(
    label: String,
    value: String,
    isProfit: Boolean = false
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoAmountStyle.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isProfit) ProfitGreen else MaterialTheme.colorScheme.onSurface
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductFormSheet(
    existing: Product?,
    currency: CurrencyCode,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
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
        priceChangeNote: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: DefaultProductCategories.first()) }
    var retailUnit by remember { mutableStateOf(existing?.retailUnit ?: "bouteille") }
    var buyInBulk by remember { mutableStateOf(existing?.hasWholesale ?: true) }
    var wholesaleUnit by remember {
        mutableStateOf(existing?.wholesaleUnit?.ifBlank { "carton" } ?: "carton")
    }
    var unitsPerPackText by remember {
        mutableStateOf(existing?.unitsPerPack?.takeIf { it > 1 }?.toString() ?: "12")
    }
    var buyPricePackText by remember {
        mutableStateOf(
            existing?.buyPricePack?.takeIf { it > 0 }?.let { stripTrailingZero(it) } ?: ""
        )
    }
    var retailPriceText by remember {
        mutableStateOf(
            existing?.retailPrice?.takeIf { it > 0 }?.let { stripTrailingZero(it) } ?: ""
        )
    }
    var wholesalePriceText by remember {
        mutableStateOf(
            existing?.wholesalePrice?.takeIf { it > 0 }?.let { stripTrailingZero(it) } ?: ""
        )
    }
    var initialStockText by remember {
        mutableStateOf(existing?.stockQty?.toString() ?: "12")
    }
    var thresholdText by remember {
        mutableStateOf(existing?.lowStockThreshold?.toString() ?: "5")
    }
    var changeNote by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val unitsPerPack = if (buyInBulk) (unitsPerPackText.toIntOrNull() ?: 1).coerceAtLeast(1) else 1
    val buyPricePack = buyPricePackText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val retailPrice = retailPriceText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val wholesalePrice = wholesalePriceText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val computedUnitCost = buyPricePack / unitsPerPack
    val computedUnitProfit = retailPrice - computedUnitCost
    val computedPackProfit = computedUnitProfit * unitsPerPack

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = if (existing == null) "Nouveau produit" else "Modifier le produit",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (existing == null) {
                    "Saisissez un achat en gros (ex. carton de 12 à 4 200 FCFA) ou à l'unité."
                } else {
                    "Toute modification de prix est automatiquement archivée dans l'historique."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nom du produit *") },
                placeholder = { Text("Ex. Jus de mangue 50cl") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input")
            )
            Spacer(Modifier.height(10.dp))

            Text("Catégorie", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            FilterChipRow(
                options = DefaultProductCategories,
                selectedOption = category,
                onSelect = { category = it }
            )

            Spacer(Modifier.height(12.dp))
            Text("Unité de vente au détail", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            FilterChipRow(
                options = DefaultRetailUnits,
                selectedOption = retailUnit,
                onSelect = { retailUnit = it }
            )

            Spacer(Modifier.height(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Acheté en gros (carton, paquet, sac…)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Calcul automatique du coût et du bénéfice par $retailUnit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = buyInBulk, onCheckedChange = { buyInBulk = it })
                }
            }

            AnimatedVisibility(visible = buyInBulk) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Text("Unité de gros", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    FilterChipRow(
                        options = DefaultWholesaleUnits.filter { it.isNotBlank() },
                        selectedOption = wholesaleUnit,
                        onSelect = { wholesaleUnit = it }
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = unitsPerPackText,
                        onValueChange = { if (it.all(Char::isDigit)) unitsPerPackText = it },
                        label = { Text("Nombre de ${retailUnit}(s) par $wholesaleUnit *") },
                        placeholder = { Text("Ex. 12") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("product_units_per_pack_input")
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = buyPricePackText,
                    onValueChange = { buyPricePackText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = {
                        Text(
                            if (buyInBulk) "Prix d'achat $wholesaleUnit *"
                            else "Prix d'achat / $retailUnit *"
                        )
                    },
                    placeholder = { Text(if (buyInBulk) "4200" else "350") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_buy_price_input")
                )
                OutlinedTextField(
                    value = retailPriceText,
                    onValueChange = { retailPriceText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = { Text("Prix vente / $retailUnit *") },
                    placeholder = { Text("500") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_retail_price_input")
                )
            }

            // Live Automatic Profit Calculator Preview
            if (buyPricePack > 0.0 || retailPrice > 0.0) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = ProfitGreenBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = null,
                                tint = ProfitGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Calcul automatique des bénéfices",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ProfitGreen
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        CalcPreviewRow(
                            "Coût d'achat d'une $retailUnit",
                            formatMoney(computedUnitCost, currency)
                        )
                        CalcPreviewRow(
                            "Bénéfice par $retailUnit",
                            formatMoney(computedUnitProfit, currency),
                            highlight = true
                        )
                        if (buyInBulk) {
                            CalcPreviewRow(
                                "Bénéfice potentiel du $wholesaleUnit ($unitsPerPack)",
                                formatMoney(computedPackProfit, currency),
                                highlight = true
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = buyInBulk) {
                OutlinedTextField(
                    value = wholesalePriceText,
                    onValueChange = { wholesalePriceText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = { Text("Prix de revente $wholesaleUnit (optionnel)") },
                    placeholder = { Text("Ex. 5600") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (existing == null) {
                    OutlinedTextField(
                        value = initialStockText,
                        onValueChange = { if (it.all(Char::isDigit)) initialStockText = it },
                        label = { Text("Stock initial ($retailUnit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { if (it.all(Char::isDigit)) thresholdText = it },
                    label = { Text("Seuil alerte stock bas") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (existing != null) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = changeNote,
                    onValueChange = { changeNote = it },
                    label = { Text("Motif modification tarif (optionnel)") },
                    placeholder = { Text("Ex. Hausse prix fournisseur") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            localError?.let { err ->
                Spacer(Modifier.height(10.dp))
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    when {
                        name.isBlank() -> localError = "Veuillez saisir le nom du produit."
                        retailPrice <= 0.0 -> localError = "Veuillez saisir un prix de vente valide."
                        else -> {
                            localError = null
                            onSave(
                                name,
                                category,
                                retailUnit,
                                if (buyInBulk) wholesaleUnit else "",
                                unitsPerPack,
                                buyPricePack,
                                retailPrice,
                                if (buyInBulk) wholesalePrice else 0.0,
                                initialStockText.toIntOrNull() ?: 0,
                                thresholdText.toIntOrNull() ?: 5,
                                changeNote
                            )
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_product_button")
            ) {
                Text(if (existing == null) "Enregistrer le produit" else "Enregistrer les modifications")
            }
        }
    }
}

@Composable
private fun CalcPreviewRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ProfitGreen.copy(alpha = 0.9f),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MonoAmountStyle.copy(
                fontSize = if (highlight) 14.sp else 13.sp,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
                color = ProfitGreen
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PriceHistorySheet(
    product: Product,
    entries: List<PriceHistoryEntry>,
    currency: CurrencyCode,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Historique des prix",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = product.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            if (entries.isEmpty()) {
                Text(
                    text = "Aucun historique enregistré pour ce produit.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(entries, key = { it.id }) { entry ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    BoutiqBadge(
                                        label = entry.changeTypeEnum.label,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = formatShortDateTime(entry.createdAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Coût unit. : ${formatMoney(entry.previousUnitCost, currency)} → ${formatMoney(entry.unitCost, currency)}",
                                    style = MonoAmountStyle.copy(fontSize = 12.sp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Vente unit. : ${formatMoney(entry.previousRetailPrice, currency)} → ${formatMoney(entry.retailPrice, currency)}",
                                    style = MonoAmountStyle.copy(fontSize = 12.sp),
                                    color = ProfitGreen
                                )
                                if (entry.note.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = entry.note,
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
}

private fun stripTrailingZero(value: Double): String {
    val asLong = value.toLong()
    return if (kotlin.math.abs(value - asLong) < 0.001) asLong.toString() else value.toString()
}
