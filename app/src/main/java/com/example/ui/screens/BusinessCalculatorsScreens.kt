package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.calculator.CalculatorEngine
import com.example.data.calculator.PercentageMode
import com.example.data.db.CalculatorHistoryEntity
import com.example.data.db.CalculatorModuleType
import com.example.data.db.CustomerEntity
import com.example.data.db.TransactionType
import com.example.ui.components.MonoChip
import com.example.ui.components.MonoOutlinedButton
import com.example.ui.components.MonoPrimaryButton
import com.example.ui.components.MonoTextField
import com.example.ui.components.MonochromeCard
import com.example.ui.components.MonochromeTopBar
import com.example.ui.components.ResultMetricRow
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoCanvas
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MonoSlate

// ==================== 2. PERCENTAGE CALCULATOR ====================

@Composable
fun PercentageCalculatorScreen(
    history: List<CalculatorHistoryEntity>,
    onBack: () -> Unit,
    onSaveHistory: (String, String, Double) -> Unit,
    onDeleteHistory: (Long) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    var mode by remember { mutableStateOf(PercentageMode.PERCENT_OF) }
    var xInput by remember { mutableStateOf("18") }
    var yInput by remember { mutableStateOf("2500") }
    var showHistory by remember { mutableStateOf(false) }

    val x = xInput.toDoubleOrNull() ?: 0.0
    val y = yInput.toDoubleOrNull() ?: 0.0
    val result = remember(mode, x, y) { CalculatorEngine.calculatePercentage(mode, x, y) }

    Column(modifier = Modifier.fillMaxSize().background(MonoCanvas)) {
        MonochromeTopBar(
            title = strings.moduleTitle(CalculatorModuleType.PERCENTAGE),
            subtitle = strings.moduleSubtitle(CalculatorModuleType.PERCENTAGE),
            onBack = onBack,
            actions = {
                IconButton(onClick = { showHistory = !showHistory }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.History, contentDescription = strings.calculatorHistory, tint = MonoBlack)
                }
            }
        )
        if (showHistory) {
            ModuleHistoryList(
                history = history.filter { it.moduleType == CalculatorModuleType.PERCENTAGE.id },
                onSelect = { showHistory = false },
                onDelete = onDeleteHistory,
                modifier = Modifier.weight(1f)
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoChip(
                        text = if (strings.isHindi) "Y का X%" else "X% of Y",
                        selected = mode == PercentageMode.PERCENT_OF,
                        onClick = { mode = PercentageMode.PERCENT_OF }
                    )
                    MonoChip(
                        text = if (strings.isHindi) "X, Y का %?" else "X is % of Y",
                        selected = mode == PercentageMode.WHAT_PERCENT,
                        onClick = { mode = PercentageMode.WHAT_PERCENT }
                    )
                    MonoChip(
                        text = if (strings.isHindi) "% बदलाव" else "% Change",
                        selected = mode == PercentageMode.PERCENT_CHANGE,
                        onClick = { mode = PercentageMode.PERCENT_CHANGE }
                    )
                }

                MonochromeCard {
                    MonoTextField(
                        value = xInput,
                        onValueChange = { xInput = it },
                        label = when (mode) {
                            PercentageMode.PERCENT_OF -> if (strings.isHindi) "प्रतिशत (X %)" else "Percentage (X %)"
                            PercentageMode.WHAT_PERCENT -> if (strings.isHindi) "मान (X)" else "Part Value (X)"
                            PercentageMode.PERCENT_CHANGE -> if (strings.isHindi) "पुरानी कीमत (X)" else "Original Value (X)"
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    MonoTextField(
                        value = yInput,
                        onValueChange = { yInput = it },
                        label = when (mode) {
                            PercentageMode.PERCENT_OF -> if (strings.isHindi) "राशि (Y)" else "Base Value (Y)"
                            PercentageMode.WHAT_PERCENT -> if (strings.isHindi) "कुल मान (Y)" else "Total Value (Y)"
                            PercentageMode.PERCENT_CHANGE -> if (strings.isHindi) "नई कीमत (Y)" else "New Value (Y)"
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }

                MonochromeCard {
                    Text(
                        text = result.formulaLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MonoSlate
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (mode == PercentageMode.PERCENT_OF) {
                            CalculatorEngine.formatNumber(result.resultValue)
                        } else {
                            "${CalculatorEngine.formatNumber(result.resultValue)}%"
                        },
                        style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = MonoBlack
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(result.secondaryText, style = MaterialTheme.typography.bodyMedium, color = MonoSlate)
                    Spacer(modifier = Modifier.height(14.dp))
                    MonoPrimaryButton(
                        text = strings.saveToHistory,
                        icon = Icons.Filled.Save,
                        onClick = {
                            onSaveHistory(
                                result.formulaLabel,
                                result.secondaryText,
                                result.resultValue
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

// ==================== 3. GST CALCULATOR ====================

@Composable
fun GstCalculatorScreen(
    history: List<CalculatorHistoryEntity>,
    customers: List<CustomerEntity>,
    onBack: () -> Unit,
    onSaveHistory: (String, String, Double) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onPostToKhata: (Long, TransactionType, Double, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    var amountInput by remember { mutableStateOf("1000") }
    var rateInput by remember { mutableStateOf("18") }
    var isInclusive by remember { mutableStateOf(false) }
    var isInterState by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showPostDialog by remember { mutableStateOf(false) }

    val amount = amountInput.toDoubleOrNull() ?: 0.0
    val rate = rateInput.toDoubleOrNull() ?: 0.0
    val result = remember(amount, rate, isInclusive, isInterState) {
        CalculatorEngine.calculateGst(amount, rate, isInclusive, isInterState)
    }

    Column(modifier = Modifier.fillMaxSize().background(MonoCanvas)) {
        MonochromeTopBar(
            title = strings.moduleTitle(CalculatorModuleType.GST),
            subtitle = strings.moduleSubtitle(CalculatorModuleType.GST),
            onBack = onBack,
            actions = {
                IconButton(onClick = { showHistory = !showHistory }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.History, contentDescription = strings.calculatorHistory, tint = MonoBlack)
                }
            }
        )
        if (showHistory) {
            ModuleHistoryList(
                history = history.filter { it.moduleType == CalculatorModuleType.GST.id },
                onSelect = { showHistory = false },
                onDelete = onDeleteHistory,
                modifier = Modifier.weight(1f)
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MonochromeCard {
                    MonoTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = strings.amount,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (strings.isHindi) "GST दर (%)" else "GST Slab (%)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MonoSlate
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("3", "5", "12", "18", "28").forEach { slab ->
                            MonoChip(
                                text = "$slab%",
                                selected = rateInput == slab,
                                onClick = { rateInput = slab }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    MonoTextField(
                        value = rateInput,
                        onValueChange = { rateInput = it },
                        label = if (strings.isHindi) "कस्टम GST %" else "Custom GST %",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonoChip(
                            text = if (strings.isHindi) "+GST (Exclusive)" else "Exclusive (+GST)",
                            selected = !isInclusive,
                            onClick = { isInclusive = false }
                        )
                        MonoChip(
                            text = if (strings.isHindi) "GST शामिल (Inclusive)" else "Inclusive (Pre-Tax)",
                            selected = isInclusive,
                            onClick = { isInclusive = true }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonoChip(
                            text = "CGST + SGST",
                            selected = !isInterState,
                            onClick = { isInterState = false }
                        )
                        MonoChip(
                            text = "IGST",
                            selected = isInterState,
                            onClick = { isInterState = true }
                        )
                    }
                }

                MonochromeCard {
                    ResultMetricRow(
                        label = if (strings.isHindi) "मूल राशि (Base)" else "Base Amount",
                        value = CalculatorEngine.formatInr(result.baseAmount, true)
                    )
                    if (isInterState) {
                        ResultMetricRow(
                            label = "IGST (${CalculatorEngine.formatNumber(rate)}%)",
                            value = CalculatorEngine.formatInr(result.igstAmount, true)
                        )
                    } else {
                        ResultMetricRow(
                            label = "CGST (${CalculatorEngine.formatNumber(rate / 2)}%)",
                            value = CalculatorEngine.formatInr(result.cgstAmount, true)
                        )
                        ResultMetricRow(
                            label = "SGST (${CalculatorEngine.formatNumber(rate / 2)}%)",
                            value = CalculatorEngine.formatInr(result.sgstAmount, true)
                        )
                    }
                    ResultMetricRow(
                        label = if (strings.isHindi) "कुल GST" else "Total GST",
                        value = CalculatorEngine.formatInr(result.totalGst, true)
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MonoBorder)
                    ResultMetricRow(
                        label = if (strings.isHindi) "कुल बिल राशि" else "Total Invoice Amount",
                        value = CalculatorEngine.formatInr(result.totalAmount, true),
                        bold = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MonoOutlinedButton(
                            text = strings.saveToHistory,
                            icon = Icons.Filled.Save,
                            onClick = {
                                val modeTag = if (isInclusive) "Incl" else "Excl"
                                onSaveHistory(
                                    "${CalculatorEngine.formatInr(amount)} @ $rate% ($modeTag)",
                                    CalculatorEngine.formatInr(result.totalAmount, true),
                                    result.totalAmount
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MonoPrimaryButton(
                            text = strings.addToLedger,
                            icon = Icons.Filled.AccountBalanceWallet,
                            onClick = { showPostDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showPostDialog) {
        PostToKhataDialog(
            customers = customers,
            defaultAmount = result.totalAmount,
            defaultNote = "GST Invoice ($rate%): Base ${CalculatorEngine.formatInr(result.baseAmount)}",
            onDismiss = { showPostDialog = false },
            onConfirm = { cid, type, amt, note ->
                onPostToKhata(cid, type, amt, note)
                showPostDialog = false
            }
        )
    }
}

// ==================== 4. DISCOUNT CALCULATOR ====================

@Composable
fun DiscountCalculatorScreen(
    history: List<CalculatorHistoryEntity>,
    customers: List<CustomerEntity>,
    onBack: () -> Unit,
    onSaveHistory: (String, String, Double) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onPostToKhata: (Long, TransactionType, Double, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    var mrpInput by remember { mutableStateOf("1500") }
    var d1Input by remember { mutableStateOf("20") }
    var d2Input by remember { mutableStateOf("0") }
    var showHistory by remember { mutableStateOf(false) }
    var showPostDialog by remember { mutableStateOf(false) }

    val mrp = mrpInput.toDoubleOrNull() ?: 0.0
    val d1 = d1Input.toDoubleOrNull() ?: 0.0
    val d2 = d2Input.toDoubleOrNull() ?: 0.0
    val result = remember(mrp, d1, d2) { CalculatorEngine.calculateDiscount(mrp, d1, d2) }

    Column(modifier = Modifier.fillMaxSize().background(MonoCanvas)) {
        MonochromeTopBar(
            title = strings.moduleTitle(CalculatorModuleType.DISCOUNT),
            subtitle = strings.moduleSubtitle(CalculatorModuleType.DISCOUNT),
            onBack = onBack,
            actions = {
                IconButton(onClick = { showHistory = !showHistory }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.History, contentDescription = strings.calculatorHistory, tint = MonoBlack)
                }
            }
        )
        if (showHistory) {
            ModuleHistoryList(
                history = history.filter { it.moduleType == CalculatorModuleType.DISCOUNT.id },
                onSelect = { showHistory = false },
                onDelete = onDeleteHistory,
                modifier = Modifier.weight(1f)
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MonochromeCard {
                    MonoTextField(
                        value = mrpInput,
                        onValueChange = { mrpInput = it },
                        label = if (strings.isHindi) "असली कीमत / MRP (₹)" else "Original Price / MRP (₹)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    MonoTextField(
                        value = d1Input,
                        onValueChange = { d1Input = it },
                        label = if (strings.isHindi) "छूट प्रतिशत (%)" else "Discount (%)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    MonoTextField(
                        value = d2Input,
                        onValueChange = { d2Input = it },
                        label = if (strings.isHindi) "अतिरिक्त छूट % (वैकल्पिक)" else "Extra Discount % (Optional)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }

                MonochromeCard {
                    ResultMetricRow(
                        label = if (strings.isHindi) "आपकी बचत" else "You Save",
                        value = CalculatorEngine.formatInr(result.totalSaved, true)
                    )
                    ResultMetricRow(
                        label = if (strings.isHindi) "प्रभावी छूट %" else "Effective Discount",
                        value = "${CalculatorEngine.formatNumber(result.effectiveDiscountPercent, 2)}%"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MonoBorder)
                    ResultMetricRow(
                        label = if (strings.isHindi) "देय अंतिम मूल्य" else "Final Payable Price",
                        value = CalculatorEngine.formatInr(result.finalPrice, true),
                        bold = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MonoOutlinedButton(
                            text = strings.saveToHistory,
                            icon = Icons.Filled.Save,
                            onClick = {
                                onSaveHistory(
                                    "${CalculatorEngine.formatInr(mrp)} − $d1%" + if (d2 > 0) " − $d2%" else "",
                                    CalculatorEngine.formatInr(result.finalPrice, true),
                                    result.finalPrice
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MonoPrimaryButton(
                            text = strings.addToLedger,
                            icon = Icons.Filled.AccountBalanceWallet,
                            onClick = { showPostDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showPostDialog) {
        PostToKhataDialog(
            customers = customers,
            defaultAmount = result.finalPrice,
            defaultNote = "Discounted Price (MRP ${CalculatorEngine.formatInr(mrp)}, Saved ${CalculatorEngine.formatInr(result.totalSaved)})",
            onDismiss = { showPostDialog = false },
            onConfirm = { cid, type, amt, note ->
                onPostToKhata(cid, type, amt, note)
                showPostDialog = false
            }
        )
    }
}

// ==================== 5. PROFIT & LOSS CALCULATOR ====================

@Composable
fun ProfitLossCalculatorScreen(
    history: List<CalculatorHistoryEntity>,
    onBack: () -> Unit,
    onSaveHistory: (String, String, Double) -> Unit,
    onDeleteHistory: (Long) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    var cpInput by remember { mutableStateOf("500") }
    var spInput by remember { mutableStateOf("650") }
    var qtyInput by remember { mutableStateOf("1") }
    var expenseInput by remember { mutableStateOf("0") }
    var showHistory by remember { mutableStateOf(false) }

    val cp = cpInput.toDoubleOrNull() ?: 0.0
    val sp = spInput.toDoubleOrNull() ?: 0.0
    val qty = qtyInput.toDoubleOrNull() ?: 1.0
    val exp = expenseInput.toDoubleOrNull() ?: 0.0
    val result = remember(cp, sp, qty, exp) {
        CalculatorEngine.calculateProfitLoss(cp, sp, qty, exp)
    }

    Column(modifier = Modifier.fillMaxSize().background(MonoCanvas)) {
        MonochromeTopBar(
            title = strings.moduleTitle(CalculatorModuleType.PROFIT_LOSS),
            subtitle = strings.moduleSubtitle(CalculatorModuleType.PROFIT_LOSS),
            onBack = onBack,
            actions = {
                IconButton(onClick = { showHistory = !showHistory }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.History, contentDescription = strings.calculatorHistory, tint = MonoBlack)
                }
            }
        )
        if (showHistory) {
            ModuleHistoryList(
                history = history.filter { it.moduleType == CalculatorModuleType.PROFIT_LOSS.id },
                onSelect = { showHistory = false },
                onDelete = onDeleteHistory,
                modifier = Modifier.weight(1f)
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MonochromeCard {
                    MonoTextField(
                        value = cpInput,
                        onValueChange = { cpInput = it },
                        label = if (strings.isHindi) "खरीद मूल्य (Cost Price ₹)" else "Cost Price per unit (₹)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MonoTextField(
                        value = spInput,
                        onValueChange = { spInput = it },
                        label = if (strings.isHindi) "बिक्री मूल्य (Selling Price ₹)" else "Selling Price per unit (₹)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MonoTextField(
                            value = qtyInput,
                            onValueChange = { qtyInput = it },
                            label = if (strings.isHindi) "मात्रा (Qty)" else "Quantity",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        MonoTextField(
                            value = expenseInput,
                            onValueChange = { expenseInput = it },
                            label = if (strings.isHindi) "अतिरिक्त खर्च (₹)" else "Extra Expense (₹)",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                MonochromeCard {
                    ResultMetricRow(
                        label = if (strings.isHindi) "कुल लागत" else "Total Cost",
                        value = CalculatorEngine.formatInr(result.totalCost, true)
                    )
                    ResultMetricRow(
                        label = if (strings.isHindi) "कुल बिक्री" else "Total Revenue",
                        value = CalculatorEngine.formatInr(result.totalRevenue, true)
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MonoBorder)
                    val statusLabel = if (result.isProfit) {
                        if (strings.isHindi) "कुल लाभ (Profit)" else "Net Profit"
                    } else {
                        if (strings.isHindi) "कुल हानि (Loss)" else "Net Loss"
                    }
                    ResultMetricRow(
                        label = statusLabel,
                        value = CalculatorEngine.formatInr(kotlin.math.abs(result.netAmount), true),
                        bold = true
                    )
                    ResultMetricRow(
                        label = if (result.isProfit) {
                            if (strings.isHindi) "लाभ %" else "Profit %"
                        } else {
                            if (strings.isHindi) "हानि %" else "Loss %"
                        },
                        value = "${CalculatorEngine.formatNumber(result.percentageOnCost, 2)}%"
                    )
                    ResultMetricRow(
                        label = if (strings.isHindi) "मार्जिन %" else "Margin %",
                        value = "${CalculatorEngine.formatNumber(result.marginOnRevenue, 2)}%"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    MonoPrimaryButton(
                        text = strings.saveToHistory,
                        icon = Icons.Filled.Save,
                        onClick = {
                            val tag = if (result.isProfit) "Profit" else "Loss"
                            onSaveHistory(
                                "CP ₹$cp → SP ₹$sp (Qty $qty)",
                                "$tag ${CalculatorEngine.formatInr(kotlin.math.abs(result.netAmount))} (${CalculatorEngine.formatNumber(result.percentageOnCost, 1)}%)",
                                result.netAmount
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
