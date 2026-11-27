package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.calculator.CalculatorEngine
import com.example.data.db.AuditLogEntity
import com.example.data.db.CalculatorHistoryEntity
import com.example.data.db.CustomerEntity
import com.example.data.db.LedgerTransactionEntity
import com.example.data.db.ReminderStatus
import com.example.data.db.ScheduledReminderEntity
import com.example.data.db.SmsLogEntity
import com.example.data.db.TransactionType
import com.example.ui.CustomHisabViewModel
import com.example.ui.components.MonoChip
import com.example.ui.components.MonoEmptyState
import com.example.ui.components.MonoTextField
import com.example.ui.components.MonochromeCard
import com.example.ui.components.MonochromeTopBar
import com.example.ui.components.ResultMetricRow
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoCanvas
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MonoLightMuted
import com.example.ui.theme.MonoSlate
import com.example.ui.theme.MonoSoftGrey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReportsMainTab { REPORTS, CALC_HISTORY, SMS_REMINDERS, AUDIT_LOG }
private enum class ReportPeriod { DAILY, WEEKLY, MONTHLY }

@Composable
fun ReportsHistoryScreen(
    customers: List<CustomerEntity>,
    transactions: List<LedgerTransactionEntity>,
    calculatorHistory: List<CalculatorHistoryEntity>,
    smsLogs: List<SmsLogEntity>,
    reminders: List<ScheduledReminderEntity>,
    auditLogs: List<AuditLogEntity>,
    initialTab: ReportsMainTab = ReportsMainTab.REPORTS,
    onDeleteCalculatorHistory: (Long) -> Unit,
    onCancelReminder: (Long) -> Unit,
    onExportReport: (CustomHisabViewModel.ExportFormat, String, String, List<LedgerTransactionEntity>) -> Unit
) {
    val strings = LocalAppStrings.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var period by remember { mutableStateOf(ReportPeriod.DAILY) }
    var searchQuery by remember { mutableStateOf("") }
    var historyToDelete by remember { mutableStateOf<CalculatorHistoryEntity?>(null) }

    val customerMap = remember(customers) { customers.associateBy { it.id } }
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    val periodStart = remember(period) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        when (period) {
            ReportPeriod.DAILY -> cal.timeInMillis
            ReportPeriod.WEEKLY -> {
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.timeInMillis
            }
            ReportPeriod.MONTHLY -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis
            }
        }
    }

    val filteredTransactions = remember(transactions, searchQuery, periodStart, customerMap) {
        transactions.filter { tx ->
            val inPeriod = tx.timestamp >= periodStart
            val cName = customerMap[tx.customerId]?.name ?: ""
            val matchesQuery = searchQuery.isBlank() ||
                cName.contains(searchQuery, ignoreCase = true) ||
                tx.notes.contains(searchQuery, ignoreCase = true) ||
                tx.invoiceNumber.contains(searchQuery, ignoreCase = true) ||
                tx.productName.contains(searchQuery, ignoreCase = true)
            inPeriod && matchesQuery
        }
    }

    val filteredHistory = remember(calculatorHistory, searchQuery) {
        calculatorHistory.filter { h ->
            searchQuery.isBlank() ||
                h.title.contains(searchQuery, ignoreCase = true) ||
                h.expressionSummary.contains(searchQuery, ignoreCase = true) ||
                h.productName.contains(searchQuery, ignoreCase = true) ||
                h.customerName.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MonoCanvas)) {
        MonochromeTopBar(
            title = strings.navReports,
            subtitle = if (strings.isHindi) "दैनिक, साप्ताहिक, मासिक व इतिहास" else "Daily, Weekly, Monthly & History"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    MonoChip(
                        text = strings.navReports,
                        selected = activeTab == ReportsMainTab.REPORTS,
                        onClick = { activeTab = ReportsMainTab.REPORTS }
                    )
                }
                item {
                    MonoChip(
                        text = "${strings.calculatorHistory} (${calculatorHistory.size})",
                        selected = activeTab == ReportsMainTab.CALC_HISTORY,
                        onClick = { activeTab = ReportsMainTab.CALC_HISTORY }
                    )
                }
                item {
                    MonoChip(
                        text = "${strings.smsLogsAndReminders} (${smsLogs.size})",
                        selected = activeTab == ReportsMainTab.SMS_REMINDERS,
                        onClick = { activeTab = ReportsMainTab.SMS_REMINDERS }
                    )
                }
                item {
                    MonoChip(
                        text = "${strings.auditLog} (${auditLogs.size})",
                        selected = activeTab == ReportsMainTab.AUDIT_LOG,
                        onClick = { activeTab = ReportsMainTab.AUDIT_LOG }
                    )
                }
            }

            MonoTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = strings.searchPlaceholder,
                prefix = { Icon(Icons.Filled.Search, contentDescription = null, tint = MonoSlate) }
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (activeTab) {
                ReportsMainTab.REPORTS -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MonoChip(strings.daily, period == ReportPeriod.DAILY, { period = ReportPeriod.DAILY })
                            MonoChip(strings.weekly, period == ReportPeriod.WEEKLY, { period = ReportPeriod.WEEKLY })
                            MonoChip(strings.monthly, period == ReportPeriod.MONTHLY, { period = ReportPeriod.MONTHLY })
                        }
                    }

                    val udhaarTotal = filteredTransactions.filter { it.type == TransactionType.UDHAAR.id }.sumOf { it.amount }
                    val jamaTotal = filteredTransactions.filter { it.type == TransactionType.JAMA.id }.sumOf { it.amount }

                    item {
                        MonochromeCard {
                            Text(
                                text = when (period) {
                                    ReportPeriod.DAILY -> if (strings.isHindi) "आज की रिपोर्ट" else "Daily Business Report"
                                    ReportPeriod.WEEKLY -> if (strings.isHindi) "7 दिनों की रिपोर्ट" else "Weekly (7-Day) Report"
                                    ReportPeriod.MONTHLY -> if (strings.isHindi) "मासिक रिपोर्ट" else "Monthly Report"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MonoBlack
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            ResultMetricRow(strings.totalUdhaar, CalculatorEngine.formatInr(udhaarTotal, true))
                            ResultMetricRow(strings.totalJama, CalculatorEngine.formatInr(jamaTotal, true))
                            ResultMetricRow(strings.remainingBalance, CalculatorEngine.formatInr(udhaarTotal - jamaTotal, true), bold = true)
                            Spacer(modifier = Modifier.height(10.dp))

                            // Monochrome Canvas Comparison Bar Chart
                            val maxVal = maxOf(udhaarTotal, jamaTotal, 1.0)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                            ) {
                                val barH = 18.dp.toPx()
                                val uWidth = (udhaarTotal / maxVal).toFloat() * size.width
                                val jWidth = (jamaTotal / maxVal).toFloat() * size.width
                                drawRoundRect(
                                    color = MonoSoftGrey,
                                    size = Size(size.width, barH),
                                    cornerRadius = CornerRadius(6.dp.toPx())
                                )
                                if (uWidth > 0f) {
                                    drawRoundRect(
                                        color = MonoBlack,
                                        size = Size(uWidth, barH),
                                        cornerRadius = CornerRadius(6.dp.toPx())
                                    )
                                }
                                val y2 = barH + 10.dp.toPx()
                                drawRoundRect(
                                    color = MonoSoftGrey,
                                    topLeft = Offset(0f, y2),
                                    size = Size(size.width, barH),
                                    cornerRadius = CornerRadius(6.dp.toPx())
                                )
                                if (jWidth > 0f) {
                                    drawRoundRect(
                                        color = MonoLightMuted,
                                        topLeft = Offset(0f, y2),
                                        size = Size(jWidth, barH),
                                        cornerRadius = CornerRadius(6.dp.toPx())
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MonoChip(strings.exportPdf, false, {
                                    onExportReport(CustomHisabViewModel.ExportFormat.PDF, "${period.name} Report", "${filteredTransactions.size} entries", filteredTransactions)
                                })
                                MonoChip(strings.exportCsv, false, {
                                    onExportReport(CustomHisabViewModel.ExportFormat.CSV, "${period.name} Report", "${filteredTransactions.size} entries", filteredTransactions)
                                })
                                MonoChip(strings.exportExcel, true, {
                                    onExportReport(CustomHisabViewModel.ExportFormat.EXCEL, "${period.name} Report", "${filteredTransactions.size} entries", filteredTransactions)
                                })
                            }
                        }
                    }

                    if (filteredTransactions.isEmpty()) {
                        item {
                            MonoEmptyState(
                                icon = Icons.Filled.History,
                                title = strings.noTransactionsTitle,
                                body = strings.noTransactionsBody
                            )
                        }
                    } else {
                        items(filteredTransactions, key = { it.id }) { tx ->
                            val cName = customerMap[tx.customerId]?.name ?: "Customer #${tx.customerId}"
                            MonochromeCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cName, style = MaterialTheme.typography.titleMedium, color = MonoBlack)
                                        Text(
                                            text = "${tx.type} • ${dateFormatter.format(Date(tx.timestamp))}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MonoSlate
                                        )
                                        if (tx.notes.isNotBlank()) {
                                            Text(tx.notes, style = MaterialTheme.typography.bodyMedium, color = MonoSlate)
                                        }
                                    }
                                    Text(
                                        text = CalculatorEngine.formatInr(tx.amount, true),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                        color = MonoBlack
                                    )
                                }
                            }
                        }
                    }
                }

                ReportsMainTab.CALC_HISTORY -> {
                    if (filteredHistory.isEmpty()) {
                        item {
                            MonoEmptyState(
                                icon = Icons.Filled.History,
                                title = strings.noHistoryTitle,
                                body = strings.noHistoryBody
                            )
                        }
                    } else {
                        items(filteredHistory, key = { it.id }) { item ->
                            MonochromeCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.title} • ${dateFormatter.format(Date(item.timestamp))}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MonoSlate
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(item.expressionSummary, style = MaterialTheme.typography.bodyMedium, color = MonoBlack)
                                        Text(
                                            text = item.resultText,
                                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                                            color = MonoBlack
                                        )
                                        if (item.productName.isNotBlank() || item.customerName.isNotBlank()) {
                                            Text(
                                                text = listOf(item.productName, item.customerName).filter { it.isNotBlank() }.joinToString(" • "),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MonoSlate
                                            )
                                        }
                                    }
                                    IconButton(onClick = { historyToDelete = item }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = strings.delete, tint = MonoSlate)
                                    }
                                }
                            }
                        }
                    }
                }

                ReportsMainTab.SMS_REMINDERS -> {
                    val activeReminders = reminders.filter { it.status == ReminderStatus.SCHEDULED.id }
                    if (activeReminders.isNotEmpty()) {
                        item {
                            Text(
                                text = if (strings.isHindi) "निर्धारित रिमाइंडर (${activeReminders.size})" else "Scheduled Reminders (${activeReminders.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MonoBlack
                            )
                        }
                        items(activeReminders, key = { "rem_${it.id}" }) { rem ->
                            MonochromeCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Filled.Alarm, contentDescription = null, tint = MonoBlack)
                                        Spacer(modifier = Modifier.size(10.dp))
                                        Column {
                                            Text("${rem.customerName} (${rem.phoneNumber})", style = MaterialTheme.typography.titleMedium, color = MonoBlack)
                                            Text("At: ${dateFormatter.format(Date(rem.scheduledAt))}", style = MaterialTheme.typography.labelMedium, color = MonoSlate)
                                        }
                                    }
                                    IconButton(onClick = { onCancelReminder(rem.id) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Filled.Cancel, contentDescription = strings.cancel, tint = MonoBlack)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = if (strings.isHindi) "SMS इतिहास (${smsLogs.size})" else "SMS Delivery History (${smsLogs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MonoBlack
                        )
                    }
                    if (smsLogs.isEmpty()) {
                        item {
                            MonoEmptyState(
                                icon = Icons.Filled.Sms,
                                title = if (strings.isHindi) "अभी कोई SMS नहीं भेजा गया" else "No SMS Logs Yet",
                                body = if (strings.isHindi) "ग्राहक खाते से भेजे गए सभी SMS यहाँ दिखेंगे।" else "Sent and fallback SMS alerts will appear here with status."
                            )
                        }
                    } else {
                        items(smsLogs, key = { "sms_${it.id}" }) { sms ->
                            SmsLogCard(sms = sms, dateFormatter = dateFormatter)
                        }
                    }
                }

                ReportsMainTab.AUDIT_LOG -> {
                    if (auditLogs.isEmpty()) {
                        item {
                            MonoEmptyState(
                                icon = Icons.Filled.History,
                                title = if (strings.isHindi) "कोई ऑडिट लॉग नहीं" else "No Audit Entries Yet",
                                body = if (strings.isHindi) "ग्राहक और लेन-देन बदलाव यहाँ सुरक्षित रहते हैं।" else "Every create, edit, and delete action is permanently recorded here."
                            )
                        }
                    } else {
                        items(auditLogs, key = { it.id }) { log ->
                            AuditLogCard(log = log, dateFormatter = dateFormatter)
                        }
                    }
                }
            }
        }
    }

    historyToDelete?.let { entry ->
        ConfirmDeleteDialog(
            title = strings.confirmDelete,
            body = entry.expressionSummary,
            onDismiss = { historyToDelete = null },
            onConfirm = {
                onDeleteCalculatorHistory(entry.id)
                historyToDelete = null
            }
        )
    }
}
