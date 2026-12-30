package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CurrencyCode
import com.example.data.Customer
import com.example.data.DayTrendPoint
import com.example.data.PeriodFinancialSummary
import com.example.data.Product
import com.example.data.Sale
import com.example.data.SaleStatus
import com.example.data.formatMoney
import com.example.data.formatShortDateTime
import com.example.data.sync.SyncPhase
import com.example.ui.components.BoutiqBadge
import com.example.ui.components.CurrencyText
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricCard
import com.example.ui.components.SevenDayTrendChart
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg

@Composable
fun DashboardScreen(
    shopName: String,
    currency: CurrencyCode,
    todaySummary: PeriodFinancialSummary,
    trendPoints: List<DayTrendPoint>,
    products: List<Product>,
    recentSales: List<Sale>,
    customers: List<Customer>,
    isSignedIn: Boolean,
    syncPhase: SyncPhase,
    pendingSyncCount: Int,
    onRequestBackup: () -> Unit,
    onGoToSales: () -> Unit,
    onGoToProducts: () -> Unit,
    onGoToStock: () -> Unit,
    onGoToExpenses: () -> Unit,
    onGoToCustomers: () -> Unit,
    onGoToReports: () -> Unit,
    onGoToSettings: () -> Unit
) {
    var bannerDismissed by remember { mutableStateOf(false) }
    val availableCount = products.count { !it.isOutOfStock }
    val lowStockProducts = products.filter { it.isLowStock }
    val outOfStockProducts = products.filter { it.isOutOfStock }
    val totalCustomerDebt = customers.sumOf { it.balanceDue }
    val visibleAlerts = (outOfStockProducts + lowStockProducts).take(4)
    val completedRecent = recentSales.filter { it.statusEnum == SaleStatus.COMPLETED }.take(4)

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Welcome Header
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shopName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Résumé commercial du jour",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isSignedIn) {
                        val (chipIcon, chipLabel, chipBg, chipFg) = when (syncPhase) {
                            SyncPhase.SYNCING -> Quad(
                                Icons.Rounded.Sync,
                                "Synchro…",
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            SyncPhase.SYNCED -> Quad(
                                Icons.Rounded.CloudDone,
                                "Sauvegardé",
                                ProfitGreenBg,
                                ProfitGreen
                            )
                            SyncPhase.OFFLINE_PENDING -> Quad(
                                Icons.Rounded.CloudOff,
                                if (pendingSyncCount > 0) "En attente ($pendingSyncCount)" else "Hors ligne",
                                MaterialTheme.colorScheme.secondaryContainer,
                                MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            else -> Quad(
                                Icons.Rounded.CloudUpload,
                                "À synchro",
                                MaterialTheme.colorScheme.errorContainer,
                                MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Surface(
                            color = chipBg,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onGoToSettings)
                                .testTag("dashboard_sync_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = chipIcon,
                                    contentDescription = chipLabel,
                                    tint = chipFg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = chipFg,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    BoutiqBadge(
                        label = currency.symbol,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Subtle Backup Banner when not signed in (dismissible for the session)
        if (!isSignedIn && !bannerDismissed) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sauvegarde cloud inactive",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (pendingSyncCount > 0) {
                                    "$pendingSyncCount donnée(s) stockée(s) sur cet appareil"
                                } else {
                                    "Mode hors ligne actif"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = onRequestBackup,
                            modifier = Modifier.testTag("backup_banner_cta")
                        ) {
                            Text("Sauvegarder")
                        }
                        IconButton(
                            onClick = { bannerDismissed = true },
                            modifier = Modifier.testTag("backup_banner_dismiss")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Masquer le bandeau",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Hero Financial Card (Chiffre d'affaires + Bénéfice brut vs Bénéfice net)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .clickable(onClick = onGoToReports)
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Chiffre d'affaires du jour",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${todaySummary.salesCount} vente(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = formatMoney(todaySummary.revenue, currency),
                        style = MonoAmountStyle.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                        thickness = 1.dp
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HeroMiniStat(
                            label = "Bénéfice brut",
                            value = formatMoney(todaySummary.grossProfit, currency),
                            modifier = Modifier.weight(1f)
                        )
                        HeroMiniStat(
                            label = "Dépenses op.",
                            value = formatMoney(todaySummary.operatingExpenses, currency),
                            modifier = Modifier.weight(1f)
                        )
                        HeroMiniStat(
                            label = "Bénéfice net",
                            value = formatMoney(todaySummary.netProfit, currency),
                            highlight = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Quick Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Actions rapides",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickActionTile(
                        label = "Nouvelle vente",
                        icon = Icons.Rounded.AddShoppingCart,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onGoToSales,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_new_sale")
                    )
                    QuickActionTile(
                        label = "Produit",
                        icon = Icons.Rounded.AddBox,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = onGoToProducts,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_product")
                    )
                    QuickActionTile(
                        label = "Stock",
                        icon = Icons.Rounded.LocalShipping,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = onGoToStock,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "Dépense",
                        icon = Icons.Rounded.MoneyOff,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onGoToExpenses,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Key Inventory & Credit Metrics
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MetricCard(
                    label = "Produits dispo",
                    value = "$availableCount / ${products.size}",
                    subtitle = "${lowStockProducts.size} presque épuisé(s)",
                    icon = Icons.Rounded.Inventory2,
                    tint = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onGoToStock,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "Ruptures stock",
                    value = "${outOfStockProducts.size}",
                    subtitle = if (outOfStockProducts.isEmpty()) "Tout est en stock" else "À réapprovisionner",
                    icon = Icons.Rounded.WarningAmber,
                    tint = if (outOfStockProducts.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    containerColor = if (outOfStockProducts.isEmpty()) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                    onClick = onGoToStock,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MetricCard(
                    label = "Crédits clients",
                    value = formatMoney(totalCustomerDebt, currency),
                    subtitle = "${customers.count { it.balanceDue > 0 }} client(s) débiteur(s)",
                    icon = Icons.Rounded.ReceiptLong,
                    tint = MaterialTheme.colorScheme.secondary,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    onClick = onGoToCustomers,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "Marge du jour",
                    value = "${"%.0f".format(todaySummary.marginPercent)} %",
                    subtitle = "Achats stock: ${formatMoney(todaySummary.merchandisePurchases, currency)}",
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    tint = ProfitGreen,
                    containerColor = ProfitGreenBg,
                    onClick = onGoToReports,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7-day trend chart
        item {
            SevenDayTrendChart(points = trendPoints, currency = currency)
        }

        // Empty guidance if merchant hasn't added any products yet
        if (products.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Bienvenue dans votre boutique !",
                    message = "Commencez par enregistrer votre premier produit (avec prix d'achat et prix de vente) pour calculer vos bénéfices automatiquement.",
                    actionLabel = "Ajouter mon premier produit",
                    onAction = onGoToProducts
                )
            }
        }

        // Stock Alerts
        if (visibleAlerts.isNotEmpty()) {
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Alertes de stock",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onGoToStock) {
                        Text("Tout voir")
                    }
                }
            }
            items(visibleAlerts, key = { "alert_${it.id}" }) { product ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onGoToStock)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Reste : ${product.stockQty} ${product.retailUnit}(s) • Seuil : ${product.lowStockThreshold}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        BoutiqBadge(
                            label = if (product.isOutOfStock) "Rupture" else "Stock bas",
                            containerColor = if (product.isOutOfStock) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = if (product.isOutOfStock) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                    }
                }
            }
        }

        // Recent Sales
        if (completedRecent.isNotEmpty()) {
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Ventes récentes",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onGoToSales) {
                        Text("Ouvrir la caisse")
                    }
                }
            }
            items(completedRecent, key = { "recent_sale_${it.id}" }) { sale ->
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
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PointOfSale,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sale.items.firstOrNull()?.productName
                                    ?.let { if (sale.items.size > 1) "$it +${sale.items.size - 1}" else it }
                                    ?: "Vente",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${sale.paymentMethodEnum.label} • ${formatShortDateTime(sale.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            CurrencyText(
                                amount = sale.totalAmount,
                                currency = currency,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "+${formatMoney(sale.grossProfit, currency)}",
                                style = MonoAmountStyle.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoAmountStyle.copy(
                fontSize = 12.sp,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
                color = if (highlight) Color(0xFFFFE5B8) else MaterialTheme.colorScheme.onPrimary
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(containerColor)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
