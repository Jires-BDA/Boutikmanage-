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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CurrencyCode
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.formatIsoDateDisplay
import com.example.data.formatMoney
import com.example.data.todayIsoDate
import com.example.ui.components.BoutiqBadge
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CurrencyText
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterChipRow
import com.example.ui.components.MetricCard
import com.example.ui.theme.MonoAmountStyle

@Composable
fun ExpensesScreen(
    expenses: List<Expense>,
    currency: CurrencyCode,
    isBusy: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onAddExpense: (ExpenseCategory, Double, String, String, () -> Unit) -> Unit,
    onUpdateExpense: (String, ExpenseCategory, Double, String, String, () -> Unit) -> Unit,
    onDeleteExpense: (String) -> Unit
) {
    var selectedCategoryLabel by remember { mutableStateOf("Tout") }
    var showSheet by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Expense?>(null) }
    var deleting by remember { mutableStateOf<Expense?>(null) }

    val filterOptions = listOf("Tout") + ExpenseCategory.entries.map { it.label }
    val filtered by remember(expenses, selectedCategoryLabel) {
        derivedStateOf {
            expenses.filter {
                selectedCategoryLabel == "Tout" || it.categoryEnum.label == selectedCategoryLabel
            }
        }
    }

    val totalOperating = remember(expenses) {
        expenses.filter { it.categoryEnum.countsInNetProfit }.sumOf { it.amount }
    }
    val totalMerchandise = remember(expenses) {
        expenses.filter { !it.categoryEnum.countsInNetProfit }.sumOf { it.amount }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editing = null
                    showSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Ajouter une dépense")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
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
                    Text(
                        text = "Dépenses",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Charges d'exploitation séparées des achats de stock",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                MetricCard(
                    label = "Charges opér.",
                    value = formatMoney(totalOperating, currency),
                    subtitle = "Déduites du bénéfice net",
                    icon = Icons.Rounded.MoneyOff,
                    tint = MaterialTheme.colorScheme.error,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "Achats stock",
                    value = formatMoney(totalMerchandise, currency),
                    subtitle = "Marchandises reçues",
                    icon = Icons.Rounded.MoneyOff,
                    tint = MaterialTheme.colorScheme.secondary,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))
            FilterChipRow(
                options = filterOptions,
                selectedOption = selectedCategoryLabel,
                onSelect = { selectedCategoryLabel = it },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = "Aucune dépense enregistrée",
                        message = "Notez le transport, le loyer, l'électricité, les salaires ou vos achats de marchandises pour connaître votre vrai résultat net.",
                        actionLabel = "Ajouter une dépense",
                        onAction = { editing = null; showSheet = true },
                        showIllustration = false
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { exp ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    editing = exp
                                    showSheet = true
                                }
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
                                        .background(
                                            if (exp.categoryEnum.countsInNetProfit) {
                                                MaterialTheme.colorScheme.errorContainer
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            }
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoneyOff,
                                        contentDescription = null,
                                        tint = if (exp.categoryEnum.countsInNetProfit) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exp.description, style = MaterialTheme.typography.titleSmall)
                                    Spacer(Modifier.height(2.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        BoutiqBadge(
                                            label = exp.categoryEnum.label,
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = formatIsoDateDisplay(exp.expenseDate),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    CurrencyText(
                                        amount = exp.amount,
                                        currency = currency,
                                        fontSize = 14.sp,
                                        color = if (exp.categoryEnum.countsInNetProfit) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Row {
                                        IconButton(onClick = { editing = exp; showSheet = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Modifier", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { deleting = exp }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSheet) {
        ExpenseFormSheet(
            existing = editing,
            currency = currency,
            isBusy = isBusy,
            onDismiss = { showSheet = false },
            onSave = { cat, amount, desc, date ->
                val target = editing
                if (target == null) {
                    onAddExpense(cat, amount, desc, date) { showSheet = false }
                } else {
                    onUpdateExpense(target.id, cat, amount, desc, date) { showSheet = false }
                }
            }
        )
    }

    deleting?.let { exp ->
        ConfirmDeleteDialog(
            title = "Supprimer cette dépense ?",
            message = "« ${exp.description} » (${formatMoney(exp.amount, currency)}) sera supprimée définitivement.",
            onConfirm = {
                onDeleteExpense(exp.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseFormSheet(
    existing: Expense?,
    currency: CurrencyCode,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (ExpenseCategory, Double, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf(existing?.categoryEnum ?: ExpenseCategory.TRANSPORT) }
    var amountText by remember { mutableStateOf(existing?.amount?.toLong()?.toString() ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var dateText by remember { mutableStateOf(existing?.expenseDate ?: todayIsoDate()) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = if (existing == null) "Nouvelle dépense" else "Modifier la dépense",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(12.dp))
            Text("Catégorie", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            FilterChipRow(
                options = ExpenseCategory.entries.map { it.label },
                selectedOption = category.label,
                onSelect = { chosen ->
                    category = ExpenseCategory.entries.first { it.label == chosen }
                }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (category.countsInNetProfit) {
                    "Déduite du bénéfice net de la boutique."
                } else {
                    "Suivie en trésorerie sans double comptage dans le bénéfice net (le coût des articles vendus est déjà compté)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                label = { Text("Montant (${currency.symbol}) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description *") },
                placeholder = { Text("Ex. Taxi marchandises marché Total") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text("Date (AAAA-MM-JJ)") },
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
                    val amount = amountText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    when {
                        amount <= 0.0 -> error = "Veuillez saisir un montant supérieur à 0."
                        description.isBlank() -> error = "Veuillez saisir une description."
                        !Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateText.trim()) ->
                            error = "Format de date attendu : AAAA-MM-JJ."
                        else -> {
                            error = null
                            onSave(category, amount, description, dateText.trim())
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(if (existing == null) "Enregistrer la dépense" else "Mettre à jour")
            }
        }
    }
}
