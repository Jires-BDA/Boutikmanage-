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
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.example.data.Customer
import com.example.data.CustomerLedgerEntry
import com.example.data.CustomerLedgerType
import com.example.data.PaymentMethod
import com.example.data.formatMoney
import com.example.data.formatShortDateTime
import com.example.ui.components.BoutiqBadge
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CurrencyText
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg

@Composable
fun CustomersScreen(
    customers: List<Customer>,
    ledger: List<CustomerLedgerEntry>,
    currency: CurrencyCode,
    isBusy: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onAddCustomer: (String, String, String, Double, () -> Unit) -> Unit,
    onUpdateCustomer: (String, String, String, String, () -> Unit) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onRecordRepayment: (Customer, Double, PaymentMethod, String, () -> Unit) -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Customer?>(null) }
    var detailTarget by remember { mutableStateOf<Customer?>(null) }
    var repaymentTarget by remember { mutableStateOf<Customer?>(null) }
    var deleting by remember { mutableStateOf<Customer?>(null) }

    val totalDebt = remember(customers) { customers.sumOf { it.balanceDue } }
    val debtorsCount = remember(customers) { customers.count { it.balanceDue > 0 } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showForm = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Ajouter un client")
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
                    Text("Clients & crédits", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "$debtorsCount client(s) avec solde dû",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Total crédits restants dus",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    CurrencyText(
                        amount = totalDebt,
                        currency = currency,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (customers.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = "Aucun client enregistré",
                        message = "Enregistrez vos clients habituels pour suivre les ventes à crédit, les remboursements et les dettes restantes.",
                        actionLabel = "Ajouter un client",
                        onAction = { editing = null; showForm = true },
                        showIllustration = false
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(customers, key = { it.id }) { customer ->
                        CustomerCard(
                            customer = customer,
                            currency = currency,
                            onOpenDetail = { detailTarget = customer },
                            onRepay = { repaymentTarget = customer },
                            onEdit = { editing = customer; showForm = true },
                            onDelete = { deleting = customer }
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        CustomerFormSheet(
            existing = editing,
            currency = currency,
            isBusy = isBusy,
            onDismiss = { showForm = false },
            onSave = { name, phone, note, debt ->
                val target = editing
                if (target == null) {
                    onAddCustomer(name, phone, note, debt) { showForm = false }
                } else {
                    onUpdateCustomer(target.id, name, phone, note) { showForm = false }
                }
            }
        )
    }

    detailTarget?.let { cust ->
        CustomerLedgerSheet(
            customer = customers.firstOrNull { it.id == cust.id } ?: cust,
            entries = ledger.filter { it.customerId == cust.id },
            currency = currency,
            onRepay = {
                detailTarget = null
                repaymentTarget = customers.firstOrNull { it.id == cust.id } ?: cust
            },
            onDismiss = { detailTarget = null }
        )
    }

    repaymentTarget?.let { cust ->
        RepaymentSheet(
            customer = cust,
            currency = currency,
            isBusy = isBusy,
            onDismiss = { repaymentTarget = null },
            onConfirm = { amount, method, note ->
                onRecordRepayment(cust, amount, method, note) { repaymentTarget = null }
            }
        )
    }

    deleting?.let { cust ->
        ConfirmDeleteDialog(
            title = "Supprimer « ${cust.name} » ?",
            message = "Cette fiche client sera retirée de votre annuaire.",
            onConfirm = {
                onDeleteCustomer(cust.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun CustomerCard(
    customer: Customer,
    currency: CurrencyCode,
    onOpenDetail: () -> Unit,
    onRepay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val hasDebt = customer.balanceDue > 0.0
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenDetail)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(customer.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = customer.phone.ifBlank { "Aucun téléphone" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BoutiqBadge(
                    label = if (hasDebt) "Dû : ${formatMoney(customer.balanceDue, currency)}" else "Soldé",
                    containerColor = if (hasDebt) MaterialTheme.colorScheme.secondaryContainer else ProfitGreenBg,
                    contentColor = if (hasDebt) MaterialTheme.colorScheme.onSecondaryContainer else ProfitGreen
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Achats : ${formatMoney(customer.totalPurchased, currency)} • Payé : ${formatMoney(customer.totalPaid, currency)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (hasDebt) {
                    Button(
                        onClick = onRepay,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Rembourser")
                    }
                } else {
                    Spacer(Modifier.width(4.dp))
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Modifier", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerFormSheet(
    existing: Customer?,
    currency: CurrencyCode,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var initialDebtText by remember { mutableStateOf("") }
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
            Text(if (existing == null) "Nouveau client" else "Modifier client", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nom du client *") },
                placeholder = { Text("Ex. Maman Grace") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Téléphone (optionnel)") },
                placeholder = { Text("Ex. 06 600 00 00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (existing == null) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = initialDebtText,
                    onValueChange = { initialDebtText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = { Text("Dette existante à reporter (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                    if (name.isBlank()) {
                        error = "Veuillez saisir le nom du client."
                    } else {
                        error = null
                        onSave(name, phone, note, initialDebtText.replace(",", ".").toDoubleOrNull() ?: 0.0)
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(if (existing == null) "Enregistrer le client" else "Mettre à jour")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RepaymentSheet(
    customer: Customer,
    currency: CurrencyCode,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double, PaymentMethod, String) -> Unit
) {
    var amountText by remember { mutableStateOf(customer.balanceDue.toLong().toString()) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("Enregistrer un remboursement", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "${customer.name} • Dette restante : ${formatMoney(customer.balanceDue, currency)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                label = { Text("Montant remboursé (${currency.symbol}) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(PaymentMethod.CASH, PaymentMethod.MOBILE_MONEY, PaymentMethod.CARD).forEach { pm ->
                    FilterChip(
                        selected = method == pm,
                        onClick = { method = pm },
                        label = { Text(pm.label, maxLines = 1) }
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
                    val amount = amountText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    when {
                        amount <= 0.0 -> error = "Montant invalide."
                        amount > customer.balanceDue + 0.01 -> error = "Le montant dépasse la dette restante."
                        else -> {
                            error = null
                            onConfirm(amount, method, note)
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Valider le remboursement")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerLedgerSheet(
    customer: Customer,
    entries: List<CustomerLedgerEntry>,
    currency: CurrencyCode,
    onRepay: () -> Unit,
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
            Text(customer.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Dette restante : ${formatMoney(customer.balanceDue, currency)}",
                style = MonoAmountStyle.copy(fontSize = 14.sp),
                color = if (customer.balanceDue > 0) MaterialTheme.colorScheme.secondary else ProfitGreen
            )
            if (customer.balanceDue > 0) {
                Spacer(Modifier.height(10.dp))
                Button(onClick = onRepay, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Encaisser un remboursement")
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Historique des opérations", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            if (entries.isEmpty()) {
                Text(
                    "Aucune opération enregistrée pour ce client.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(entries, key = { it.id }) { entry ->
                        val isRepay = entry.typeEnum == CustomerLedgerType.REPAYMENT
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.typeEnum.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${entry.paymentMethodEnum.label} • ${formatShortDateTime(entry.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (entry.note.isNotBlank()) {
                                        Text(entry.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    text = (if (isRepay) "−" else "+") + formatMoney(entry.amount, currency),
                                    style = MonoAmountStyle.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isRepay) ProfitGreen else MaterialTheme.colorScheme.secondary
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
