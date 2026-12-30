package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CurrencyCode
import com.example.data.Product
import com.example.data.StockMovement
import com.example.data.StockMovementType
import com.example.data.formatMoney
import com.example.data.formatShortDateTime
import com.example.ui.components.BoutiqBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterChipRow
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg

@Composable
fun StockScreen(
    products: List<Product>,
    movements: List<StockMovement>,
    currency: CurrencyCode,
    isBusy: Boolean,
    onRestock: (
        product: Product,
        isPackMode: Boolean,
        count: Int,
        totalPurchaseCost: Double,
        newRetailPrice: Double?,
        recordAsExpense: Boolean,
        note: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onAdjust: (
        product: Product,
        newStockQty: Int,
        note: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onGoToProducts: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var stockFilter by remember { mutableStateOf("Tout") }
    var restockTarget by remember { mutableStateOf<Product?>(null) }
    var adjustTarget by remember { mutableStateOf<Product?>(null) }

    val filteredProducts by remember(products, stockFilter) {
        derivedStateOf {
            when (stockFilter) {
                "Presque épuisés" -> products.filter { it.isLowStock }
                "En rupture" -> products.filter { it.isOutOfStock }
                else -> products.sortedBy { it.stockQty }
            }
        }
    }

    val totalStockValue = remember(products) { products.sumOf { it.stockValueAtCost } }
    val lowCount = remember(products) { products.count { it.isLowStock } }
    val outCount = remember(products) { products.count { it.isOutOfStock } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Stocks & mouvements",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Valeur au coût d'achat : ${formatMoney(totalStockValue, currency)}",
                style = MonoAmountStyle.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.primary
            )
        }

        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Niveaux (${products.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Mouvements (${movements.size})") }
            )
        }

        if (selectedTab == 0) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    BoutiqBadge(
                        label = "$lowCount bas",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    BoutiqBadge(
                        label = "$outCount rupture",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                FilterChipRow(
                    options = listOf("Tout", "Presque épuisés", "En rupture"),
                    selectedOption = stockFilter,
                    onSelect = { stockFilter = it },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(8.dp))
                if (filteredProducts.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            title = if (products.isEmpty()) "Aucun stock à suivre" else "Tout est en ordre !",
                            message = if (products.isEmpty()) {
                                "Ajoutez des produits dans l'onglet Produits pour suivre leurs quantités et alertes."
                            } else {
                                "Aucun produit ne correspond au filtre « $stockFilter »."
                            },
                            actionLabel = if (products.isEmpty()) "Ajouter un produit" else null,
                            onAction = if (products.isEmpty()) onGoToProducts else null,
                            showIllustration = products.isEmpty()
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredProducts, key = { it.id }) { product ->
                            StockLevelCard(
                                product = product,
                                currency = currency,
                                onRestock = { restockTarget = product },
                                onAdjust = { adjustTarget = product }
                            )
                        }
                        item { Spacer(Modifier.height(20.dp)) }
                    }
                }
            }
        } else {
            if (movements.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = "Aucun mouvement enregistré",
                        message = "Chaque vente, approvisionnement et ajustement apparaîtra ici automatiquement.",
                        showIllustration = false
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(movements, key = { it.id }) { mv ->
                        StockMovementRow(mv, currency)
                    }
                    item { Spacer(Modifier.height(20.dp)) }
                }
            }
        }
    }

    restockTarget?.let { prod ->
        RestockSheet(
            product = prod,
            currency = currency,
            isBusy = isBusy,
            onDismiss = { restockTarget = null },
            onConfirm = { isPack, count, totalCost, newRetail, logExp, note ->
                onRestock(prod, isPack, count, totalCost, newRetail, logExp, note) {
                    restockTarget = null
                }
            }
        )
    }

    adjustTarget?.let { prod ->
        AdjustStockSheet(
            product = prod,
            isBusy = isBusy,
            onDismiss = { adjustTarget = null },
            onConfirm = { newQty, note ->
                onAdjust(prod, newQty, note) { adjustTarget = null }
            }
        )
    }
}

@Composable
private fun StockLevelCard(
    product: Product,
    currency: CurrencyCode,
    onRestock: () -> Unit,
    onAdjust: () -> Unit
) {
    val maxRef = (product.lowStockThreshold * 4).coerceAtLeast(10)
    val ratio = (product.stockQty.toFloat() / maxRef.toFloat()).coerceIn(0f, 1f)
    val barColor = when {
        product.isOutOfStock -> MaterialTheme.colorScheme.error
        product.isLowStock -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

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
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (product.hasWholesale) {
                            "${product.fullPacksInStock} ${product.wholesaleUnit}(s) + ${product.looseUnitsInStock} ${product.retailUnit}(s) (${product.stockQty} total)"
                        } else {
                            "Disponible : ${product.stockQty} ${product.retailUnit}(s)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BoutiqBadge(
                    label = when {
                        product.isOutOfStock -> "Rupture"
                        product.isLowStock -> "Presque épuisé"
                        else -> "OK"
                    },
                    containerColor = when {
                        product.isOutOfStock -> MaterialTheme.colorScheme.errorContainer
                        product.isLowStock -> MaterialTheme.colorScheme.secondaryContainer
                        else -> ProfitGreenBg
                    },
                    contentColor = when {
                        product.isOutOfStock -> MaterialTheme.colorScheme.onErrorContainer
                        product.isLowStock -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> ProfitGreen
                    }
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { ratio },
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Coût moyen : ${formatMoney(product.unitCost, currency)} / ${product.retailUnit} • Valeur : ${formatMoney(product.stockValueAtCost, currency)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onRestock,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Approvisionner", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onAdjust,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Ajuster le stock", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun StockMovementRow(
    mv: StockMovement,
    currency: CurrencyCode
) {
    val isIn = mv.quantityDelta > 0
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isIn) ProfitGreenBg else MaterialTheme.colorScheme.secondaryContainer
                    )
            ) {
                Icon(
                    imageVector = if (isIn) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = if (isIn) ProfitGreen else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(mv.productName, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${mv.typeEnum.label} • ${formatShortDateTime(mv.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (mv.note.isNotBlank()) {
                    Text(
                        text = mv.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isIn) "+${mv.quantityDelta}" else "${mv.quantityDelta}",
                    style = MonoAmountStyle.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isIn) ProfitGreen else MaterialTheme.colorScheme.secondary
                    )
                )
                Text(
                    text = "Solde: ${mv.stockAfter}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RestockSheet(
    product: Product,
    currency: CurrencyCode,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        isPackMode: Boolean,
        count: Int,
        totalPurchaseCost: Double,
        newRetailPrice: Double?,
        recordAsExpense: Boolean,
        note: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isPackMode by remember { mutableStateOf(product.hasWholesale) }
    var countText by remember { mutableStateOf("1") }
    var totalCostText by remember {
        val defaultCost = if (product.hasWholesale) product.buyPricePack else product.unitCost
        mutableStateOf(if (defaultCost > 0) defaultCost.toLong().toString() else "")
    }
    var newRetailText by remember { mutableStateOf(product.retailPrice.toLong().toString()) }
    var recordExpense by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val count = countText.toIntOrNull() ?: 0
    val addedUnits = if (isPackMode && product.hasWholesale) count * product.unitsPerPack else count
    val totalCost = totalCostText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val batchUnitCost = if (addedUnits > 0) totalCost / addedUnits else 0.0
    val newStock = product.stockQty + addedUnits
    val newCmp = if (newStock > 0) {
        ((product.stockQty * product.unitCost) + (addedUnits * batchUnitCost)) / newStock
    } else 0.0

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("Approvisionner", style = MaterialTheme.typography.headlineSmall)
            Text(product.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))

            if (product.hasWholesale) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isPackMode,
                        onClick = { isPackMode = true },
                        label = { Text("Par ${product.wholesaleUnit} (×${product.unitsPerPack})") }
                    )
                    FilterChip(
                        selected = !isPackMode,
                        onClick = { isPackMode = false },
                        label = { Text("Par ${product.retailUnit}") }
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = countText,
                    onValueChange = { if (it.all(Char::isDigit)) countText = it },
                    label = {
                        Text(if (isPackMode && product.hasWholesale) "Nb ${product.wholesaleUnit}s" else "Nb ${product.retailUnit}s")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = totalCostText,
                    onValueChange = { totalCostText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = { Text("Coût total payé (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = newRetailText,
                onValueChange = { newRetailText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                label = { Text("Prix de vente / ${product.retailUnit} (${currency.symbol})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))
            Surface(
                color = ProfitGreenBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "+$addedUnits ${product.retailUnit}(s) → Nouveau stock : $newStock",
                        style = MaterialTheme.typography.titleSmall,
                        color = ProfitGreen
                    )
                    Text(
                        text = "Coût de ce lot : ${formatMoney(batchUnitCost, currency)}/u • Coût moyen (CMP) : ${formatMoney(newCmp, currency)}/u",
                        style = MonoAmountStyle.copy(fontSize = 12.sp),
                        color = ProfitGreen
                    )
                    Text(
                        text = "Ancien coût (${formatMoney(product.unitCost, currency)}) conservé dans l'historique.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ProfitGreen.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = recordExpense, onCheckedChange = { recordExpense = it })
                Text(
                    text = "Noter aussi dans Dépenses (Achat de marchandises)",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note fournisseur (optionnel)") },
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
                    if (count <= 0) {
                        error = "Veuillez saisir une quantité positive."
                    } else {
                        error = null
                        onConfirm(
                            isPackMode,
                            count,
                            totalCost,
                            newRetailText.replace(",", ".").toDoubleOrNull(),
                            recordExpense,
                            note
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Valider l'approvisionnement")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdjustStockSheet(
    product: Product,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int, String) -> Unit
) {
    var qtyText by remember { mutableStateOf(product.stockQty.toString()) }
    var note by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("Ajuster le stock", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "${product.name} • Actuel : ${product.stockQty} ${product.retailUnit}(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = qtyText,
                onValueChange = { if (it.all(Char::isDigit)) qtyText = it },
                label = { Text("Nouvelle quantité réelle (${product.retailUnit})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Motif (casse, perte, inventaire…)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onConfirm(qtyText.toIntOrNull() ?: product.stockQty, note) },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Enregistrer l'ajustement")
            }
        }
    }
}
