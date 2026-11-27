package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PeopleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.calculator.CalculatorEngine
import com.example.data.db.AuditLogEntity
import com.example.data.db.CustomerEntity
import com.example.data.db.LedgerTransactionEntity
import com.example.data.db.SmsEventType
import com.example.data.db.SmsLogEntity
import com.example.data.db.TransactionType
import com.example.ui.CustomHisabViewModel
import com.example.ui.components.MonoChip
import com.example.ui.components.MonoEmptyState
import com.example.ui.components.MonoOutlinedButton
import com.example.ui.components.MonoPrimaryButton
import com.example.ui.components.MonoTextField
import com.example.ui.components.MonochromeCard
import com.example.ui.components.MonochromeTopBar
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoCanvas
import com.example.ui.theme.MonoCharcoal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MonoLightMuted
import com.example.ui.theme.MonoSlate
import com.example.ui.theme.MonoSoftGrey
import com.example.ui.theme.MonoWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class CustomerFilter { ALL, DUE, SETTLED, ADVANCE }

@Composable
fun CustomersListScreen(
    customers: List<CustomerEntity>,
    onOpenCustomer: (Long) -> Unit,
    onAddCustomer: (name: String, phone: String, address: String, openingBalance: Double, smsConsent: Boolean) -> Unit,
    onSendSmsToCustomer: (CustomerEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(CustomerFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(customers, searchQuery, filter) {
        customers.filter { c ->
            val matchesQuery = searchQuery.isBlank() ||
                c.name.contains(searchQuery, ignoreCase = true) ||
                c.phone.contains(searchQuery, ignoreCase = true) ||
                c.address.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (filter) {
                CustomerFilter.ALL -> true
                CustomerFilter.DUE -> c.currentBalance > 0.01
                CustomerFilter.SETTLED -> kotlin.math.abs(c.currentBalance) <= 0.01
                CustomerFilter.ADVANCE -> c.currentBalance < -0.01
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        containerColor = MonoCanvas,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MonoBlack,
                contentColor = MonoWhite,
                modifier = Modifier.testTag("fab_add_customer")
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.addCustomer)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            MonochromeTopBar(
                title = strings.navCustomers,
                subtitle = "${customers.size} ${strings.totalCustomers}"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonoTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = strings.searchPlaceholder,
                    prefix = { Icon(Icons.Filled.Search, contentDescription = null, tint = MonoSlate) }
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        MonoChip(
                            text = strings.all,
                            selected = filter == CustomerFilter.ALL,
                            onClick = { filter = CustomerFilter.ALL }
                        )
                    }
                    item {
                        MonoChip(
                            text = strings.dueOnly,
                            selected = filter == CustomerFilter.DUE,
                            onClick = { filter = CustomerFilter.DUE }
                        )
                    }
                    item {
                        MonoChip(
                            text = strings.settledOnly,
                            selected = filter == CustomerFilter.SETTLED,
                            onClick = { filter = CustomerFilter.SETTLED }
                        )
                    }
                    item {
                        MonoChip(
                            text = strings.advanceOnly,
                            selected = filter == CustomerFilter.ADVANCE,
                            onClick = { filter = CustomerFilter.ADVANCE }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    MonoEmptyState(
                        icon = Icons.Filled.PeopleOutline,
                        title = strings.noCustomersTitle,
                        body = strings.noCustomersBody,
                        actionLabel = strings.addCustomer,
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { customer ->
                        CustomerListCard(
                            customer = customer,
                            onClick = { onOpenCustomer(customer.id) },
                            onSmsClick = { onSendSmsToCustomer(customer) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        CustomerFormDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, addr, opening, consent ->
                onAddCustomer(name, phone, addr, opening, consent)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun CustomerListCard(
    customer: CustomerEntity,
    onClick: () -> Unit,
    onSmsClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val initial = customer.name.firstOrNull()?.uppercaseChar()?.toString() ?: "C"
    val balanceLabel = when {
        customer.currentBalance > 0.01 -> strings.baaki
        customer.currentBalance < -0.01 -> strings.advance
        else -> strings.settled
    }

    MonochromeCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("customer_card_${customer.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MonoBlack),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    color = MonoWhite
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MonoBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = customer.phone + if (customer.address.isNotBlank()) " • ${customer.address}" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MonoSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CalculatorEngine.formatInr(kotlin.math.abs(customer.currentBalance)),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                    color = MonoBlack
                )
                Text(
                    text = balanceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MonoSlate
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = onSmsClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.Sms, contentDescription = strings.sendSms, tint = MonoBlack, modifier = Modifier.size(20.dp))
            }
        }
    }
}

private enum class CustomerDetailTab { TRANSACTIONS, AUDIT_LOG, SMS_LOGS }

@Composable
fun CustomerDetailScreen(
    customer: CustomerEntity?,
    transactions: List<LedgerTransactionEntity>,
    auditLogs: List<AuditLogEntity>,
    smsLogs: List<SmsLogEntity>,
    onBack: () -> Unit,
    onUpdateCustomer: (name: String, phone: String, address: String, openingBalance: Double, smsConsent: Boolean) -> Unit,
    onUpdateSmsConsent: (Boolean) -> Unit,
    onArchiveCustomer: () -> Unit,
    onAddTransaction: (type: TransactionType, amount: Double, notes: String, invoice: String, product: String, timestamp: Long) -> Unit,
    onEditTransaction: (txId: Long, type: TransactionType, amount: Double, notes: String, invoice: String, product: String, timestamp: Long) -> Unit,
    onDeleteTransaction: (txId: Long) -> Unit,
    onSendSms: (SmsEventType) -> Unit,
    onScheduleReminder: (delayMinutes: Long, note: String) -> Unit,
    onExportStatement: (CustomHisabViewModel.ExportFormat) -> Unit,
    onShareStatementText: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val dateFormatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    var activeTab by remember { mutableStateOf(CustomerDetailTab.TRANSACTIONS) }
    var showAddTxDialog by remember { mutableStateOf<TransactionType?>(null) }
    var txToEdit by remember { mutableStateOf<LedgerTransactionEntity?>(null) }
    var txToDelete by remember { mutableStateOf<LedgerTransactionEntity?>(null) }
    var showEditCustomer by remember { mutableStateOf(false) }
    var showArchiveConfirm by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }

    if (customer == null) {
        Column(modifier = Modifier.fillMaxSize().background(MonoCanvas)) {
            MonochromeTopBar(title = strings.navCustomers, onBack = onBack)
            Box(modifier = Modifier.padding(16.dp)) {
                Text("Customer not found", color = MonoSlate)
            }
        }
        return
    }

    val totalUdhaar = transactions.filter { it.type == TransactionType.UDHAAR.id }.sumOf { it.amount } +
        (if (customer.openingBalance > 0) customer.openingBalance else 0.0)
    val totalJama = transactions.filter { it.type == TransactionType.JAMA.id }.sumOf { it.amount } +
        (if (customer.openingBalance < 0) -customer.openingBalance else 0.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MonoCanvas)
    ) {
        MonochromeTopBar(
            title = customer.name,
            subtitle = customer.phone,
            onBack = onBack,
            actions = {
                IconButton(onClick = { showEditCustomer = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Edit, contentDescription = strings.editCustomer, tint = MonoBlack)
                }
                IconButton(onClick = { showArchiveConfirm = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = strings.deleteCustomer, tint = MonoBlack)
                }
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Balance Hero Card
            item {
                MonochromeCard(containerColor = MonoBlack, borderColor = MonoCharcoal) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(strings.remainingBalance, style = MaterialTheme.typography.labelMedium, color = MonoLightMuted)
                            Text(
                                text = CalculatorEngine.formatInr(customer.currentBalance, true),
                                style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                color = MonoWhite
                            )
                        }
                        Surface(
                            color = MonoCharcoal,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = when {
                                    customer.currentBalance > 0.01 -> strings.baaki.uppercase()
                                    customer.currentBalance < -0.01 -> strings.advance.uppercase()
                                    else -> strings.settled.uppercase()
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MonoWhite
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${strings.udhaar}: ${CalculatorEngine.formatInr(totalUdhaar)}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily), color = MonoWhite)
                        Text("${strings.jama}: ${CalculatorEngine.formatInr(totalJama)}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily), color = MonoSoftGrey)
                    }
                    if (customer.address.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(customer.address, style = MaterialTheme.typography.bodyMedium, color = MonoLightMuted)
                    }
                }
            }

            // Primary Udhaar / Jama Entry Buttons
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MonoPrimaryButton(
                        text = "+ ${strings.udhaar}",
                        icon = Icons.Filled.ArrowUpward,
                        onClick = { showAddTxDialog = TransactionType.UDHAAR },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_add_udhaar")
                    )
                    MonoOutlinedButton(
                        text = "− ${strings.jama}",
                        icon = Icons.Filled.ArrowDownward,
                        onClick = { showAddTxDialog = TransactionType.JAMA },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_add_jama")
                    )
                }
            }

            // SMS Consent + Alert + Export Row
            item {
                MonochromeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.smsConsentLabel, style = MaterialTheme.typography.bodyMedium, color = MonoBlack, modifier = Modifier.weight(1f))
                        Switch(
                            checked = customer.smsConsent,
                            onCheckedChange = onUpdateSmsConsent,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MonoWhite,
                                checkedTrackColor = MonoBlack,
                                uncheckedThumbColor = MonoSlate,
                                uncheckedTrackColor = MonoSoftGrey
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MonoOutlinedButton(
                            text = strings.sendSms,
                            icon = Icons.Filled.Sms,
                            onClick = { onSendSms(SmsEventType.REMINDER) },
                            modifier = Modifier.weight(1f)
                        )
                        MonoOutlinedButton(
                            text = if (strings.isHindi) "रिमाइंडर" else "Remind",
                            icon = Icons.Filled.Alarm,
                            onClick = { showReminderDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        MonoChip(text = strings.exportPdf, selected = false, onClick = { onExportStatement(CustomHisabViewModel.ExportFormat.PDF) })
                        MonoChip(text = strings.exportCsv, selected = false, onClick = { onExportStatement(CustomHisabViewModel.ExportFormat.CSV) })
                        MonoChip(text = strings.exportExcel, selected = false, onClick = { onExportStatement(CustomHisabViewModel.ExportFormat.EXCEL) })
                        MonoChip(text = strings.shareStatement, selected = true, onClick = onShareStatementText)
                    }
                }
            }

            // Tabs
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoChip(
                        text = "${strings.transactions} (${transactions.size})",
                        selected = activeTab == CustomerDetailTab.TRANSACTIONS,
                        onClick = { activeTab = CustomerDetailTab.TRANSACTIONS }
                    )
                    MonoChip(
                        text = "${strings.auditLog} (${auditLogs.size})",
                        selected = activeTab == CustomerDetailTab.AUDIT_LOG,
                        onClick = { activeTab = CustomerDetailTab.AUDIT_LOG }
                    )
                    MonoChip(
                        text = "SMS (${smsLogs.size})",
                        selected = activeTab == CustomerDetailTab.SMS_LOGS,
                        onClick = { activeTab = CustomerDetailTab.SMS_LOGS }
                    )
                }
            }

            when (activeTab) {
                CustomerDetailTab.TRANSACTIONS -> {
                    if (transactions.isEmpty()) {
                        item {
                            MonoEmptyState(
                                icon = Icons.Filled.Share,
                                title = strings.noTransactionsTitle,
                                body = strings.noTransactionsBody
                            )
                        }
                    } else {
                        items(transactions, key = { it.id }) { tx ->
                            val isUdhaar = tx.type == TransactionType.UDHAAR.id
                            MonochromeCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                color = if (isUdhaar) MonoBlack else MonoSoftGrey,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (isUdhaar) strings.udhaar else strings.jama,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isUdhaar) MonoWhite else MonoBlack
                                                )
                                            }
                                            Text(
                                                text = dateFormatter.format(Date(tx.timestamp)),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MonoSlate
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = CalculatorEngine.formatInr(tx.amount, true),
                                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                            color = MonoBlack
                                        )
                                        Text(
                                            text = "${strings.baaki}: ${CalculatorEngine.formatInr(tx.balanceAfter, true)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            color = MonoSlate
                                        )
                                        if (tx.productName.isNotBlank() || tx.quantitySummary.isNotBlank()) {
                                            Text(
                                                text = listOf(tx.productName, tx.quantitySummary).filter { it.isNotBlank() }.joinToString(" • "),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MonoBlack
                                            )
                                        }
                                        if (tx.notes.isNotBlank() || tx.invoiceNumber.isNotBlank()) {
                                            Text(
                                                text = listOf(
                                                    if (tx.invoiceNumber.isNotBlank()) "Inv #${tx.invoiceNumber}" else "",
                                                    tx.notes
                                                ).filter { it.isNotBlank() }.joinToString(" • "),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MonoSlate
                                            )
                                        }
                                    }
                                    Column {
                                        IconButton(onClick = { txToEdit = tx }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Filled.Edit, contentDescription = strings.edit, tint = MonoBlack, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { txToDelete = tx }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = strings.delete, tint = MonoSlate, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                CustomerDetailTab.AUDIT_LOG -> {
                    items(auditLogs, key = { it.id }) { log ->
                        AuditLogCard(log = log, dateFormatter = dateFormatter)
                    }
                }

                CustomerDetailTab.SMS_LOGS -> {
                    items(smsLogs, key = { it.id }) { sms ->
                        SmsLogCard(sms = sms, dateFormatter = dateFormatter)
                    }
                }
            }
        }
    }

    showAddTxDialog?.let { initType ->
        TransactionFormDialog(
            initialType = initType,
            onDismiss = { showAddTxDialog = null },
            onSave = { type, amt, notes, inv, prod, ts ->
                onAddTransaction(type, amt, notes, inv, prod, ts)
                showAddTxDialog = null
            }
        )
    }

    txToEdit?.let { tx ->
        TransactionFormDialog(
            initialType = TransactionType.fromId(tx.type),
            existingTransaction = tx,
            onDismiss = { txToEdit = null },
            onSave = { type, amt, notes, inv, prod, ts ->
                onEditTransaction(tx.id, type, amt, notes, inv, prod, ts)
                txToEdit = null
            }
        )
    }

    txToDelete?.let { tx ->
        ConfirmDeleteDialog(
            title = strings.confirmDelete,
            body = strings.confirmDeleteBody,
            onDismiss = { txToDelete = null },
            onConfirm = {
                onDeleteTransaction(tx.id)
                txToDelete = null
            }
        )
    }

    if (showEditCustomer) {
        CustomerFormDialog(
            initialCustomer = customer,
            onDismiss = { showEditCustomer = false },
            onSave = { name, phone, addr, opening, consent ->
                onUpdateCustomer(name, phone, addr, opening, consent)
                showEditCustomer = false
            }
        )
    }

    if (showArchiveConfirm) {
        ConfirmDeleteDialog(
            title = strings.deleteCustomer,
            body = strings.confirmDeleteBody,
            onDismiss = { showArchiveConfirm = false },
            onConfirm = {
                showArchiveConfirm = false
                onArchiveCustomer()
                onBack()
            }
        )
    }

    if (showReminderDialog) {
        ScheduleReminderDialog(
            customer = customer,
            onDismiss = { showReminderDialog = false },
            onSchedule = { mins, note ->
                onScheduleReminder(mins, note)
                showReminderDialog = false
            }
        )
    }
}

@Composable
fun AuditLogCard(log: AuditLogEntity, dateFormatter: SimpleDateFormat) {
    MonochromeCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(color = MonoSoftGrey, shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, MonoBorder)) {
                Text(
                    text = "${log.entityType} • ${log.action}",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MonoBlack
                )
            }
            Text(
                text = dateFormatter.format(Date(log.timestamp)),
                style = MaterialTheme.typography.labelMedium,
                color = MonoSlate
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(log.summary, style = MaterialTheme.typography.bodyLarge, color = MonoBlack)
        if (log.previousSnapshotJson.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Previous: ${log.previousSnapshotJson}",
                style = MaterialTheme.typography.labelSmall,
                color = MonoSlate
            )
        }
    }
}

@Composable
fun SmsLogCard(sms: SmsLogEntity, dateFormatter: SimpleDateFormat) {
    MonochromeCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${sms.customerName} (${sms.phoneNumber})",
                style = MaterialTheme.typography.titleMedium,
                color = MonoBlack
            )
            Surface(color = MonoBlack, shape = RoundedCornerShape(6.dp)) {
                Text(
                    text = sms.deliveryStatus,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MonoWhite
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${sms.sendMethod} • ${sms.eventType} • ${dateFormatter.format(Date(sms.timestamp))}",
            style = MaterialTheme.typography.labelMedium,
            color = MonoSlate
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(sms.messageBody, style = MaterialTheme.typography.bodyMedium, color = MonoBlack)
        if (sms.errorMessage.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(sms.errorMessage, style = MaterialTheme.typography.labelMedium, color = MonoSlate)
        }
    }
}
