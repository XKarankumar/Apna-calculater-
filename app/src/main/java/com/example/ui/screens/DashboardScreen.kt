package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.calculator.CalculatorEngine
import com.example.data.db.CalculatorModuleType
import com.example.data.db.CustomerEntity
import com.example.data.db.LedgerTransactionEntity
import com.example.data.db.TransactionType
import com.example.data.preferences.UserPreferences
import com.example.ui.DashboardSummary
import com.example.ui.components.MonoEmptyState
import com.example.ui.components.MonoOutlinedButton
import com.example.ui.components.MonoPrimaryButton
import com.example.ui.components.MonochromeCard
import com.example.ui.components.MonochromeRatioBar
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoCanvas
import com.example.ui.theme.MonoCharcoal
import com.example.ui.theme.MonoDarkGrey
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MonoLightMuted
import com.example.ui.theme.MonoSlate
import com.example.ui.theme.MonoSoftGrey
import com.example.ui.theme.MonoWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    summary: DashboardSummary,
    preferences: UserPreferences,
    customers: List<CustomerEntity>,
    recentTransactions: List<LedgerTransactionEntity>,
    onToggleLanguage: () -> Unit,
    onLockApp: () -> Unit,
    onOpenCalculator: (CalculatorModuleType) -> Unit,
    onOpenCustomer: (Long) -> Unit,
    onAddCustomerClick: () -> Unit,
    onNavigateToCustomers: () -> Unit,
    onNavigateToReports: () -> Unit
) {
    val strings = LocalAppStrings.current
    val customerMap = customers.associateBy { it.id }
    val timeFormatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())

    val quickModules = listOf(
        CalculatorModuleType.STANDARD,
        CalculatorModuleType.KG_PRICE,
        CalculatorModuleType.GST,
        CalculatorModuleType.ADD_SUBTRACT,
        CalculatorModuleType.INTEREST,
        CalculatorModuleType.UNIT_CONVERTER
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MonoCanvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preferences.businessName.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MonoBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${preferences.ownerName} • INR ₹",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MonoSlate
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onToggleLanguage)
                            .testTag("dashboard_lang_toggle"),
                        color = MonoWhite,
                        border = BorderStroke(1.dp, MonoBorder)
                    ) {
                        Text(
                            text = if (strings.isHindi) "हिं / EN" else "EN / हिं",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MonoBlack
                        )
                    }
                    if (preferences.pinEnabled) {
                        IconButton(onClick = onLockApp, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.Lock, contentDescription = strings.appLockPin, tint = MonoBlack)
                        }
                    }
                }
            }
        }

        // Hero Monochrome Ledger Balance Card
        item {
            MonochromeCard(
                containerColor = MonoBlack,
                borderColor = MonoCharcoal,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_hero_card")
            ) {
                Text(
                    text = strings.remainingBalance.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MonoLightMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = CalculatorEngine.formatInr(summary.remainingBalance, true),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MonoWhite
                )
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MonoDarkGrey)
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.totalUdhaar, style = MaterialTheme.typography.labelMedium, color = MonoLightMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CalculatorEngine.formatInr(summary.totalUdhaar),
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                            color = MonoWhite
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.totalJama, style = MaterialTheme.typography.labelMedium, color = MonoLightMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CalculatorEngine.formatInr(summary.totalJama),
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                            color = MonoSoftGrey
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = MonoCharcoal,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onNavigateToCustomers)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(strings.totalCustomers, style = MaterialTheme.typography.labelMedium, color = MonoLightMuted)
                            Text(
                                text = "${summary.totalCustomers}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                color = MonoWhite
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        color = MonoCharcoal,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onNavigateToReports)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(strings.todaysTransactions, style = MaterialTheme.typography.labelMedium, color = MonoLightMuted)
                            Text(
                                text = "${summary.todaysTransactionsCount}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                color = MonoWhite
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonoPrimaryButton(
                    text = strings.addCustomer,
                    icon = Icons.Filled.PersonAdd,
                    onClick = onAddCustomerClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_add_customer_btn")
                )
                MonoOutlinedButton(
                    text = strings.moduleTitle(CalculatorModuleType.STANDARD).split(" ").first(),
                    icon = Icons.Filled.Add,
                    onClick = { onOpenCalculator(CalculatorModuleType.STANDARD) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Calculators Carousel
        item {
            Column {
                Text(
                    text = strings.quickCalculators,
                    style = MaterialTheme.typography.titleMedium,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(quickModules) { module ->
                        Surface(
                            modifier = Modifier
                                .width(136.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenCalculator(module) },
                            shape = RoundedCornerShape(16.dp),
                            color = MonoWhite,
                            border = BorderStroke(1.dp, MonoBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Icon(
                                    imageVector = iconForModule(module),
                                    contentDescription = null,
                                    tint = MonoBlack,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = strings.moduleTitle(module),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MonoBlack,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Monthly Business Summary
        item {
            MonochromeCard(onClick = onNavigateToReports) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.monthlySummary, style = MaterialTheme.typography.titleMedium, color = MonoBlack)
                    Text(
                        text = "${summary.monthlyTransactionsCount} ${strings.transactions}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MonoSlate
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                MonochromeRatioBar(
                    primaryLabel = strings.udhaar,
                    primaryValueText = CalculatorEngine.formatInr(summary.monthlyUdhaar),
                    primaryAmount = summary.monthlyUdhaar,
                    secondaryLabel = strings.jama,
                    secondaryValueText = CalculatorEngine.formatInr(summary.monthlyJama),
                    secondaryAmount = summary.monthlyJama
                )
            }
        }

        // Today's & Recent Entries
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.recentTransactions, style = MaterialTheme.typography.titleMedium, color = MonoBlack)
                if (recentTransactions.isNotEmpty()) {
                    Text(
                        text = strings.viewAll,
                        style = MaterialTheme.typography.labelLarge,
                        color = MonoSlate,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onNavigateToReports)
                            .padding(6.dp)
                    )
                }
            }
        }

        if (recentTransactions.isEmpty()) {
            item {
                MonoEmptyState(
                    icon = Icons.Filled.ReceiptLong,
                    title = strings.noTransactionsTitle,
                    body = strings.noTransactionsBody
                )
            }
        } else {
            items(recentTransactions.take(8), key = { it.id }) { tx ->
                val customerName = customerMap[tx.customerId]?.name ?: "Customer #${tx.customerId}"
                val isUdhaar = tx.type == TransactionType.UDHAAR.id
                MonochromeCard(
                    onClick = { onOpenCustomer(tx.customerId) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isUdhaar) MonoBlack else MonoSoftGrey),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isUdhaar) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                    contentDescription = tx.type,
                                    tint = if (isUdhaar) MonoWhite else MonoBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = customerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MonoBlack,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = timeFormatter.format(Date(tx.timestamp)) +
                                        if (tx.notes.isNotBlank()) " • ${tx.notes}" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MonoSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = (if (isUdhaar) "+" else "−") + CalculatorEngine.formatInr(tx.amount),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                color = MonoBlack
                            )
                            Text(
                                text = if (isUdhaar) strings.udhaar else strings.jama,
                                style = MaterialTheme.typography.labelSmall,
                                color = MonoSlate
                            )
                        }
                    }
                }
            }
        }
    }
}
