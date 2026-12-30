package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

enum class CurrencyCode(val code: String, val symbol: String, val label: String) {
    XAF("XAF", "FCFA", "Franc CFA (FCFA)"),
    EUR("EUR", "€", "Euro (€)"),
    USD("USD", "$", "Dollar US ($)"),
    CDF("CDF", "FC", "Franc congolais (CDF)");

    companion object {
        fun fromCode(raw: String?): CurrencyCode =
            entries.firstOrNull { it.code == raw } ?: XAF
    }
}

enum class PriceChangeType(val label: String) {
    INITIAL("Prix initial"),
    RESTOCK("Approvisionnement"),
    PRICE_EDIT("Modification tarif")
}

enum class StockMovementType(val label: String) {
    IN_RESTOCK("Entrée • Approvisionnement"),
    OUT_SALE("Sortie • Vente"),
    IN_SALE_CANCEL("Entrée • Annulation vente"),
    ADJUSTMENT("Ajustement manuel")
}

enum class SaleMode(val label: String) {
    DETAIL("Détail"),
    GROS("Gros")
}

enum class PaymentMethod(val label: String) {
    CASH("Espèces"),
    MOBILE_MONEY("Mobile Money"),
    CARD("Carte"),
    CREDIT("À crédit")
}

enum class SaleStatus(val label: String) {
    COMPLETED("Validée"),
    CANCELLED("Annulée")
}

enum class ExpenseCategory(val label: String, val countsInNetProfit: Boolean) {
    MERCHANDISE("Achat de marchandises", false),
    TRANSPORT("Transport", true),
    RENT("Loyer", true),
    UTILITIES("Électricité / Eau", true),
    SALARY("Salaires", true),
    OTHER("Autres dépenses", true);

    companion object {
        fun fromName(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class CustomerLedgerType(val label: String) {
    CREDIT_SALE("Vente à crédit"),
    REPAYMENT("Remboursement")
}

val DefaultProductCategories = listOf(
    "Boissons",
    "Alimentation",
    "Hygiène",
    "Cosmétique",
    "Électronique",
    "Vêtements",
    "Ménage",
    "Autres"
)

val DefaultRetailUnits = listOf(
    "pièce",
    "bouteille",
    "sachet",
    "kg",
    "litre",
    "boîte",
    "unité"
)

val DefaultWholesaleUnits = listOf(
    "",
    "carton",
    "paquet",
    "sac",
    "casier",
    "lot",
    "douzaine"
)

@Keep
@IgnoreExtraProperties
data class Shop(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "Ma Boutique",
    val currency: String = "XAF",
    val phone: String = "",
    val address: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val currencyEnum: CurrencyCode get() = CurrencyCode.fromCode(currency)
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val category: String = "Autres",
    val retailUnit: String = "pièce",
    val wholesaleUnit: String = "",
    val unitsPerPack: Int = 1,
    val buyPricePack: Double = 0.0,
    val unitCost: Double = 0.0,
    val retailPrice: Double = 0.0,
    val wholesalePrice: Double = 0.0,
    val stockQty: Int = 0,
    val lowStockThreshold: Int = 5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasWholesale: Boolean get() = unitsPerPack > 1 && wholesaleUnit.isNotBlank()
    val unitProfit: Double get() = retailPrice - unitCost
    val packPotentialProfit: Double get() = unitProfit * unitsPerPack
    val effectiveWholesalePrice: Double
        get() = if (wholesalePrice > 0.0) wholesalePrice else retailPrice * unitsPerPack
    val wholesaleProfit: Double get() = effectiveWholesalePrice - (unitCost * unitsPerPack)
    val isOutOfStock: Boolean get() = stockQty <= 0
    val isLowStock: Boolean get() = stockQty in 1..lowStockThreshold
    val stockValueAtCost: Double get() = stockQty * unitCost
    val stockValueAtSale: Double get() = stockQty * retailPrice
    val fullPacksInStock: Int get() = if (unitsPerPack > 1) stockQty / unitsPerPack else 0
    val looseUnitsInStock: Int get() = if (unitsPerPack > 1) stockQty % unitsPerPack else stockQty
}

@Keep
@IgnoreExtraProperties
data class PriceHistoryEntry(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val productId: String = "",
    val productName: String = "",
    val changeType: String = PriceChangeType.INITIAL.name,
    val packQty: Int = 0,
    val buyPricePack: Double = 0.0,
    val unitCost: Double = 0.0,
    val retailPrice: Double = 0.0,
    val wholesalePrice: Double = 0.0,
    val previousUnitCost: Double = 0.0,
    val previousRetailPrice: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val changeTypeEnum: PriceChangeType
        get() = PriceChangeType.entries.firstOrNull { it.name == changeType } ?: PriceChangeType.INITIAL
}

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val productId: String = "",
    val productName: String = "",
    val type: String = StockMovementType.ADJUSTMENT.name,
    val quantityDelta: Int = 0,
    val stockAfter: Int = 0,
    val unitCost: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val typeEnum: StockMovementType
        get() = StockMovementType.entries.firstOrNull { it.name == type } ?: StockMovementType.ADJUSTMENT
}

@Keep
@IgnoreExtraProperties
data class SaleLineItem(
    val productId: String = "",
    val productName: String = "",
    val saleMode: String = SaleMode.DETAIL.name,
    val quantityUnits: Int = 1,
    val packCount: Int = 0,
    val unitPriceSnapshot: Double = 0.0,
    val unitCostSnapshot: Double = 0.0,
    val lineTotal: Double = 0.0,
    val lineProfit: Double = 0.0
) {
    val saleModeEnum: SaleMode
        get() = SaleMode.entries.firstOrNull { it.name == saleMode } ?: SaleMode.DETAIL
}

@Keep
@IgnoreExtraProperties
data class Sale(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val items: List<SaleLineItem> = emptyList(),
    val totalAmount: Double = 0.0,
    val totalCost: Double = 0.0,
    val grossProfit: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val amountPaid: Double = 0.0,
    val creditAmount: Double = 0.0,
    val customerId: String = "",
    val customerName: String = "",
    val status: String = SaleStatus.COMPLETED.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val paymentMethodEnum: PaymentMethod
        get() = PaymentMethod.entries.firstOrNull { it.name == paymentMethod } ?: PaymentMethod.CASH
    val statusEnum: SaleStatus
        get() = SaleStatus.entries.firstOrNull { it.name == status } ?: SaleStatus.COMPLETED
}

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val category: String = ExpenseCategory.OTHER.name,
    val amount: Double = 0.0,
    val description: String = "",
    val expenseDate: String = todayIsoDate(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ExpenseCategory get() = ExpenseCategory.fromName(category)
}

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val phone: String = "",
    val note: String = "",
    val totalPurchased: Double = 0.0,
    val totalPaid: Double = 0.0,
    val balanceDue: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerLedgerEntry(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val type: String = CustomerLedgerType.REPAYMENT.name,
    val amount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val saleId: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val typeEnum: CustomerLedgerType
        get() = CustomerLedgerType.entries.firstOrNull { it.name == type } ?: CustomerLedgerType.REPAYMENT
    val paymentMethodEnum: PaymentMethod
        get() = PaymentMethod.entries.firstOrNull { it.name == paymentMethod } ?: PaymentMethod.CASH
}

data class CartItem(
    val product: Product,
    val saleMode: SaleMode = SaleMode.DETAIL,
    val count: Int = 1 // packs if GROS, units if DETAIL
) {
    val quantityUnits: Int
        get() = if (saleMode == SaleMode.GROS && product.hasWholesale) {
            count * product.unitsPerPack
        } else {
            count
        }

    val effectiveUnitPrice: Double
        get() = if (saleMode == SaleMode.GROS && product.hasWholesale) {
            product.effectiveWholesalePrice / product.unitsPerPack
        } else {
            product.retailPrice
        }

    val lineTotal: Double
        get() = if (saleMode == SaleMode.GROS && product.hasWholesale) {
            count * product.effectiveWholesalePrice
        } else {
            count * product.retailPrice
        }

    val lineCost: Double get() = quantityUnits * product.unitCost
    val lineProfit: Double get() = lineTotal - lineCost
}

enum class ReportPeriod(val label: String) {
    TODAY("Aujourd'hui"),
    WEEK("7 jours"),
    MONTH("Ce mois")
}

data class DayTrendPoint(
    val label: String,
    val dateKey: String,
    val revenue: Double,
    val grossProfit: Double,
    val operatingExpenses: Double
) {
    val netProfit: Double get() = grossProfit - operatingExpenses
}

data class ProductProfitRank(
    val productName: String,
    val unitsSold: Int,
    val revenue: Double,
    val profit: Double
)

data class PeriodFinancialSummary(
    val revenue: Double = 0.0,
    val costOfGoodsSold: Double = 0.0,
    val grossProfit: Double = 0.0,
    val operatingExpenses: Double = 0.0,
    val merchandisePurchases: Double = 0.0,
    val salesCount: Int = 0,
    val paymentBreakdown: Map<PaymentMethod, Double> = emptyMap(),
    val topProducts: List<ProductProfitRank> = emptyList()
) {
    val netProfit: Double get() = grossProfit - operatingExpenses
    val marginPercent: Double get() = if (revenue > 0) (grossProfit / revenue) * 100.0 else 0.0
}

// --- Formatting & Date Helpers ---
private val spaceSymbols = DecimalFormatSymbols(Locale.FRANCE).apply {
    groupingSeparator = ' '
    decimalSeparator = ','
}

private val intFormatter = DecimalFormat("#,##0", spaceSymbols)
private val decFormatter = DecimalFormat("#,##0.##", spaceSymbols)

fun formatMoney(amount: Double, currency: CurrencyCode = CurrencyCode.XAF): String {
    val absRounded = kotlin.math.abs(amount).roundToLong()
    val sign = if (amount < 0 && absRounded > 0) "−" else ""
    return when (currency) {
        CurrencyCode.XAF -> "$sign${intFormatter.format(absRounded)} FCFA"
        CurrencyCode.CDF -> "$sign${intFormatter.format(absRounded)} FC"
        CurrencyCode.EUR -> "$sign${decFormatter.format(kotlin.math.abs(amount))} €"
        CurrencyCode.USD -> "$sign${decFormatter.format(kotlin.math.abs(amount))} $"
    }
}

fun formatNumber(value: Double): String {
    val rounded = value.roundToLong()
    return if (kotlin.math.abs(value - rounded) < 0.01) {
        intFormatter.format(rounded)
    } else {
        decFormatter.format(value)
    }
}

fun todayIsoDate(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun timestampToIsoDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return todayIsoDate()
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
}

fun formatShortDateTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "À l'instant"
    return SimpleDateFormat("dd/MM à HH:mm", Locale.FRANCE).format(date)
}

fun formatIsoDateDisplay(iso: String): String {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso) ?: return iso
        SimpleDateFormat("dd MMM yyyy", Locale.FRANCE).format(parsed)
    } catch (_: Exception) {
        iso
    }
}

fun startOfDayMillis(daysAgo: Int = 0): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
    return cal.timeInMillis
}

fun startOfMonthMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

fun isoDateDaysAgo(daysAgo: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

fun startOfMonthIsoDate(): String {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

fun dayShortLabel(daysAgo: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
    return SimpleDateFormat("EEE", Locale.FRANCE)
        .format(cal.time)
        .replace(".", "")
        .replaceFirstChar { it.uppercase() }
}
