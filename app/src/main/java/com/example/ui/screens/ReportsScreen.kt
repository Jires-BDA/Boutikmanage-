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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CurrencyCode
import com.example.data.DayTrendPoint
import com.example.data.PeriodFinancialSummary
import com.example.data.ReportPeriod
import com.example.data.formatMoney
import com.example.ui.components.SevenDayTrendChart
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg

@Composable
fun ReportsScreen(
    todaySummary: PeriodFinancialSummary,
    weekSummary: PeriodFinancialSummary,
    monthSummary: PeriodFinancialSummary,
    trendPoints: List<DayTrendPoint>,
    currency: CurrencyCode,
    showBackButton: Boolean,
    onBack: () -> Unit
) {
    var period by remember { mutableStateOf(ReportPeriod.TODAY) }
    val summary = when (period) {
        ReportPeriod.TODAY -> todaySummary
        ReportPeriod.WEEK -> weekSummary
        ReportPeriod.MONTH -> monthSummary
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            if (showBackButton) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
            Column {
                Text("Rapports & bénéfices", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Calculés sur vos ventes et dépenses réelles",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            ReportPeriod.entries.forEach { p ->
                FilterChip(
                    selected = period == p,
                    onClick = { period = p },
                    label = { Text(p.label, maxLines = 1) }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Net profit breakdown card (CA -> COGS -> Brut -> Charges op -> Net)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Compte de résultat • ${period.label}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(12.dp))
                        ReportLine(
                            label = "Chiffre d'affaires (${summary.salesCount} ventes)",
                            value = formatMoney(summary.revenue, currency),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        ReportLine(
                            label = "− Coût réel marchandises vendues",
                            value = formatMoney(summary.costOfGoodsSold, currency),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        ReportLine(
                            label = "= Bénéfice brut (${"%.1f".format(summary.marginPercent)} %)",
                            value = formatMoney(summary.grossProfit, currency),
                            color = ProfitGreen,
                            bold = true
                        )
                        ReportLine(
                            label = "− Charges d'exploitation (loyer, transport…)",
                            value = formatMoney(summary.operatingExpenses, currency),
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = if (summary.netProfit >= 0) ProfitGreenBg else MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = "Bénéfice net réel",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (summary.netProfit >= 0) ProfitGreen else MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = formatMoney(summary.netProfit, currency),
                                    style = MonoAmountStyle.copy(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (summary.netProfit >= 0) ProfitGreen else MaterialTheme.colorScheme.onErrorContainer
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Informational note on stock purchases vs operating expenses
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Achats de marchandises sur la période : ${formatMoney(summary.merchandisePurchases, currency)}. Ils sont suivis séparément pour ne pas fausser votre bénéfice net (le coût de chaque article est déjà déduit au moment de la vente).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 7-day trend chart
            item {
                SevenDayTrendChart(points = trendPoints, currency = currency)
            }

            // Payment Breakdown
            if (summary.paymentBreakdown.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Répartition par paiement", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            summary.paymentBreakdown.forEach { (method, amount) ->
                                ReportLine(
                                    label = method.label,
                                    value = formatMoney(amount, currency),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Top profitable products
            if (summary.topProducts.isNotEmpty()) {
                item {
                    Text(
                        text = "Produits les plus rentables",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(summary.topProducts, key = { it.productName }) { rank ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rank.productName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${rank.unitsSold} vendu(s) • CA : ${formatMoney(rank.revenue, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "+${formatMoney(rank.profit, currency)}",
                                style = MonoAmountStyle.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ProfitGreen
                                )
                            )
                        }
                    }
                }
            } else {
                item {
                    Box(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = "Enregistrez des ventes sur cette période pour voir vos produits les plus rentables.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun ReportLine(
    label: String,
    value: String,
    color: Color,
    bold: Boolean = false
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (bold) color else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MonoAmountStyle.copy(
                fontSize = if (bold) 15.sp else 14.sp,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                color = color
            )
        )
    }
}
