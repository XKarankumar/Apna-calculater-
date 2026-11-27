package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.calculator.CalculatorEngine
import com.example.data.calculator.CompoundingFrequency
import com.example.data.calculator.TapeEntry
import com.example.data.db.CalculatorHistoryEntity
import com.example.data.db.CalculatorModuleType
import com.example.data.db.CustomUnitEntity
import com.example.data.db.CustomerEntity
import com.example.data.db.TransactionType
import com.example.data.db.UnitCategory
import com.example.ui.components.MonoChip
import com.example.ui.components.MonoOutlinedButton
import com.example.ui.components.MonoPrimaryButton
import com.example.ui.components.MonoTextField
import com.example.ui.components.MonochromeCard
import com.example.ui.components.MonochromeRatioBar
import com.example.ui.components.MonochromeTopBar
import com.example.ui.components.ResultMetricRow
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoCanvas
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MonoSlate
import com.example.ui.theme.MonoSoftGrey
import com.example.ui.theme.MonoWhite

// ==================== 6. EMI CALCULATOR ====================

@Composable
fun EmiCalculatorScreen(
    history: List<CalculatorHistoryEntity>,
    onBack: () -> Unit,
    onSaveHistory: (String, String, Double) -> Unit,
    onDeleteHistory: (Long) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    var principalInput by remember { mutableStateOf("100000") }
    var rateInput by remember { mutableStateOf("10") }
    var tenureInput by remember { mutableStateOf("12") }
    var isYears by remember { mutableStateOf(false) }
    var showSchedule by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }

    val principal = principalInput.toDoubleOrNull() ?: 0.0
    val rate = rateInput.toDoubleOrNull() ?: 0.0
    val rawTenure = tenureInput.toIntOrNull() ?: 1
    val months = if (isYears) (rawTenure * 12).coerceAtLeast(1) else rawTenure.coerceAtLeast(1)

    val result = remember(principal, rate, months) {
        CalculatorEngine.calculateEmi(principal, rate, months)
    }

    Column(modifier = Modifier.fillMaxSize().background(MonoCanvas)) {
        MonochromeTopBar(
            title = strings.moduleTitle(CalculatorModuleType.EMI),
            subtitle = strings.moduleSubtitle(CalculatorModuleType.EMI),
            onBack = onBack,
            actions = {
                IconButton(onClick = { showHistory = !showHistory }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.History, contentDescription = strings.calculatorHistory, tint = MonoBlack)
                }
            }
        )
        if (showHistory) {
            ModuleHistoryList(
                history = history.filter { it.moduleType == CalculatorModuleType.EMI.id },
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
                        value = principalInput,
                        onValueChange = { principalInput = it },
                        label = if (strings.isHindi) "ऋण राशि (Principal ₹)" else "Loan Amount (₹)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MonoTextField(
                        value = rateInput,
                        onValueChange = { rateInput = it },
                        label = if (strings.isHindi) "वार्षिक ब्याज दर (% p.a.)" else "Interest Rate (% p.a.)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonoTextField(
                            value = tenureInput,
                            onValueChange = { tenureInput = it },
                            label = if (strings.isHindi) "अवधि" else "Tenure",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        MonoChip(
                            text = if (strings.isHindi) "महीने" else "Months",
                            selected = !isYears,
                            onClick = { isYears = false }
                        )
                        MonoChip(
                            text = if (strings.isHindi) "साल" else "Years",
                            selected = isYears,
                            onClick = { isYears = true }
                        )
                    }
                }

                MonochromeCard {
                    ResultMetricRow(
                        label = if (strings.isHindi) "मासिक किस्त (Monthly EMI)" else "Monthly EMI",
                        value = CalculatorEngine.formatInr(result.monthlyEmi, true),
                        bold = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MonochromeRatioBar(
                        primaryLabel = if (strings.isHindi) "मूलधन" else "Principal",
                        primaryValueText = CalculatorEngine.formatInr(result.principal),
                        primaryAmount = result.principal,
                        secondaryLabel = if (strings.isHindi) "कुल ब्याज" else "Total Interest",
                        secondaryValueText = CalculatorEngine.formatInr(result.totalInterest),
                        secondaryAmount = result.totalInterest
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MonoBorder)
                    ResultMetricRow(
                        label = if (strings.isHindi) "कुल भुगतान" else "Total Payable ($months mo)",
                        value = CalculatorEngine.formatInr(result.totalPayable, true)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MonoOutlinedButton(
                            text = if (showSchedule) (if (strings.isHindi) "चार्ट छुपाएं" else "Hide Schedule")
                            else (if (strings.isHindi) "किस्त चार्ट" else "Schedule"),
                            onClick = { showSchedule = !showSchedule },
                            modifier = Modifier.weight(1f)
                        )
                        MonoPrimaryButton(
                            text = strings.saveToHistory,
                            icon = Icons.Filled.Save,
                            onClick = {
                                onSaveHistory(
                                    "${CalculatorEngine.formatInr(principal)} @ $rate% × $months mo",
                                    "EMI ${CalculatorEngine.formatInr(result.monthlyEmi, true)}/mo",
                                    result.monthlyEmi
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (showSchedule && result.schedule.isNotEmpty()) {
                    MonochromeCard {
                        Text(
                            text = if (strings.isHindi) "मासिक भुगतान विवरण" else "Monthly Amortization Schedule",
                            style = MaterialTheme.typography.titleMedium,
                            color = MonoBlack
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        result.schedule.take(60).forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("M${row.month}", style = MaterialTheme.typography.labelSmall, color = MonoSlate)
                                Text("P: ${CalculatorEngine.formatInr(row.principalPaid)}", style = MaterialTheme.typography.labelSmall, color = MonoBlack)
                                Text("I: ${CalculatorEngine.formatInr(row.interestPaid)}", style = MaterialTheme.typography.labelSmall, color = MonoSlate)
                                Text("Bal: ${CalculatorEngine.formatInr(row.closingBalance)}", style = MaterialTheme.typography.labelSmall, color = MonoBlack)
                            }
                            HorizontalDivider(color = MonoSoftGrey)
                        }
                    }
                }
            }
        }
    }
}

// ==================== 7. INTEREST (BYAAJ) CALCULATOR ====================

@Composable
fun InterestCalculatorScreen(
    history: List<CalculatorHistoryEntity>,
    customers: List<CustomerEntity>,
    onBack: () -> Unit,
    onSaveHistory: (String, String, Double) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onPostToKhata: (Long, TransactionType, Double, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    var principalInput by remember { mutableStateOf("50000") }
    var rateInput by remember { mutableStateOf("2") }
    var isMonthlyRate by remember { mutableStateOf(true) } // Indian village/shopkeeper style ₹2/month default!
    var yearsInput by remember { mutableStateOf("0") }
    var monthsInput by remember { mutableStateOf("6") }
    var daysInput by remember { mutableStateOf("0") }
    var isCompound by remember { mutableStateOf(false) }
    var compounding by remember { mutableStateOf(CompoundingFrequency.ANNUALLY) }
    var showHistory by remember { mutableStateOf(false) }
    var showPostDialog by remember { mutableStateOf(false) }

    val principal = principalInput.toDoubleOrNull() ?: 0.0
    val rate = rateInput.toDoubleOrNull() ?: 0.0
    val years = yearsInput.toDoubleOrNull() ?: 0.0
    val months = monthsInput.toDoubleOrNull() ?: 0.0
    val days = daysInput.toDoubleOrNull() ?: 0.0

    val result = remember(principal, rate, isMonthlyRate, years, months, days, isCompound, compounding) {
        CalculatorEngine.calculateInterest(principal, rate, isMonthlyRate, years, months, days, isCompound, compounding)
    }

    Column(modifier = Modifier.fillMaxSize().background(MonoCanvas)) {
        MonochromeTopBar(
            title = strings.moduleTitle(CalculatorModuleType.INTEREST),
            subtitle = strings.moduleSubtitle(CalculatorModuleType.INTEREST),
            onBack = onBack,
            actions = {
                IconButton(onClick = { showHistory = !showHistory }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.History, contentDescription = strings.calculatorHistory, tint = MonoBlack)
                }
            }
        )
        if (showHistory) {
            ModuleHistoryList(
                history = history.filter { it.moduleType == CalculatorModuleType.INTEREST.id },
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
                        text = if (strings.isHindi) "साधारण ब्याज" else "Simple Interest",
                        selected = !isCompound,
                        onClick = { isCompound = false }
                    )
                    MonoChip(
                        text = if (strings.isHindi) "चक्रवृद्धि ब्याज" else "Compound Interest",
                        selected = isCompound,
                        onClick = { isCompound = true }
                    )
                }

                MonochromeCard {
                    MonoTextField(
                        value = principalInput,
                        onValueChange = { principalInput = it },
                        label = if (strings.isHindi) "मूलधन (Principal ₹)" else "Principal Amount (₹)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MonoTextField(
                        value = rateInput,
                        onValueChange = { rateInput = it },
                        label = if (isMonthlyRate) {
                            if (strings.isHindi) "मासिक दर (% प्रति माह / ₹ सैकड़ा)" else "Monthly Rate (% per month)"
                        } else {
                            if (strings.isHindi) "वार्षिक दर (% प्रति वर्ष)" else "Annual Rate (% per annum)"
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonoChip(
                            text = if (strings.isHindi) "मासिक % (देसी)" else "Monthly %",
                            selected = isMonthlyRate,
                            onClick = { isMonthlyRate = true }
                        )
                        MonoChip(
                            text = if (strings.isHindi) "वार्षिक %" else "Annual %",
                            selected = !isMonthlyRate,
                            onClick = { isMonthlyRate = false }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonoTextField(
                            value = yearsInput,
                            onValueChange = { yearsInput = it },
                            label = if (strings.isHindi) "साल" else "Years",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        MonoTextField(
                            value = monthsInput,
                            onValueChange = { monthsInput = it },
                            label = if (strings.isHindi) "महीने" else "Months",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        MonoTextField(
                            value = daysInput,
                            onValueChange = { daysInput = it },
                            label = if (strings.isHindi) "दिन" else "Days",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (isCompound) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CompoundingFrequency.entries.forEach { freq ->
                                val label = when (freq) {
                                    CompoundingFrequency.ANNUALLY -> "1Y"
                                    CompoundingFrequency.HALF_YEARLY -> "6M"
                                    CompoundingFrequency.QUARTERLY -> "3M"
                                    CompoundingFrequency.MONTHLY -> "1M"
                                }
                                MonoChip(
                                    text = label,
                                    selected = compounding == freq,
                                    onClick = { compounding = freq }
                                )
                            }
                        }
                    }
                }

                MonochromeCard {
                    ResultMetricRow(
                        label = if (strings.isHindi) "मूलधन" else "Principal",
                        value = CalculatorEngine.formatInr(result.principal, true)
                    )
                    ResultMetricRow(
                        label = if (strings.isHindi) "कुल ब्याज (Byaaj)" else "Total Interest",
                        value = CalculatorEngine.formatInr(result.interestAmount, true)
                    )
                    ResultMetricRow(
                        label = if (strings.isHindi) "वार्षिक प्रभावी दर" else "Effective Annual Rate",
                        value = "${CalculatorEngine.formatNumber(result.effectiveAnnualRate, 2)}%"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MonoBorder)
                    ResultMetricRow(
                        label = if (strings.isHindi) "कुल राशि (मूल + ब्याज)" else "Total Maturity Amount",
                        value = CalculatorEngine.formatInr(result.totalAmount, true),
                        bold = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MonoOutlinedButton(
                            text = strings.saveToHistory,
                            icon = Icons.Filled.Save,
                            onClick = {
                                onSaveHistory(
                                    "${CalculatorEngine.formatInr(principal)} @ $rate% (${years}y ${months}m ${days}d)",
                                    "Interest ${CalculatorEngine.formatInr(result.interestAmount, true)} | Total ${CalculatorEngine.formatInr(result.totalAmount, true)}",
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
            defaultNote = "Byaaj: Principal ${CalculatorEngine.formatInr(principal)} + Interest ${CalculatorEngine.formatInr(result.interestAmount)}",
            onDismiss = { showPostDialog = false },
            onConfirm = { cid, type, amt, note ->
                onPostToKhata(cid, type, amt, note)
                showPostDialog = false
            }
        )
    }
}

// ==================== 8. KG PRICE CALCULATOR ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KgPriceCalculatorScreen(
    units: List<CustomUnitEntity>,
    history: List<CalculatorHistoryEntity>,
    customers: List<CustomerEntity>,
    onBack: () -> Unit,
    onManageUnits: () -> Unit,
    onSaveHistory: (expression: String, resultText: String, resultValue: Double, product: String, customer: String) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onPostToKhata: (customerId: Long, type: TransactionType, amount: Double, notes: String, productName: String, quantitySummary: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    var selectedCategory by remember { mutableStateOf(UnitCategory.MASS) }
    val categoryUnits = remember(units, selectedCategory) {
        units.filter { it.category == selectedCategory.id }
    }
    var selectedUnitId by remember { mutableStateOf<Long?>(null) }
    val activeUnit = remember(categoryUnits, selectedUnitId) {
        categoryUnits.firstOrNull { it.id == selectedUnitId } ?: categoryUnits.firstOrNull()
    }

    var rateInput by remember { mutableStateOf("80") }
    var quantityInput by remember { mutableStateOf("2.5") }
    var budgetInput by remember { mutableStateOf("100") }
    var isBudgetMode by remember { mutableStateOf(false) }
    var productNameInput by remember { mutableStateOf("") }
    var customerNameInput by remember { mutableStateOf("") }
    var showHistory by remember { mutableStateOf(false) }
    var showPostDialog by remember { mutableStateOf(false) }

    val baseSymbol = when (selectedCategory) {
        UnitCategory.MASS -> "KG"
        UnitCategory.VOLUME -> "L"
        UnitCategory.CUSTOM -> activeUnit?.symbol ?: "UNIT"
    }

    val rate = rateInput.toDoubleOrNull() ?: 0.0
    val qty = quantityInput.toDoubleOrNull() ?: 0.0
    val budget = budgetInput.toDoubleOrNull() ?: 0.0

    val result = remember(rate, qty, activeUnit, baseSymbol) {
        if (activeUnit != null) {
            CalculatorEngine.calculateKgPrice(rate, qty, activeUnit, baseSymbol)
        } else {
            null
        }
    }
    val budgetWeight = remember(rate, budget) {
        CalculatorEngine.calculateWeightFromBudget(rate, budget)
    }

    Column(modifier = Modifier.fillMaxSize().background(MonoCanvas)) {
        MonochromeTopBar(
            title = strings.moduleTitle(CalculatorModuleType.KG_PRICE),
            subtitle = strings.moduleSubtitle(CalculatorModuleType.KG_PRICE),
            onBack = onBack,
            actions = {
                IconButton(onClick = onManageUnits, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Settings, contentDescription = strings.customUnits, tint = MonoBlack)
                }
                IconButton(onClick = { showHistory = !showHistory }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.History, contentDescription = strings.calculatorHistory, tint = MonoBlack)
                }
            }
        )
        if (showHistory) {
            ModuleHistoryList(
                history = history.filter { it.moduleType == CalculatorModuleType.KG_PRICE.id },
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
                        text = if (strings.isHindi) "मात्रा × दर" else "Qty × Rate",
                        selected = !isBudgetMode,
                        onClick = { isBudgetMode = false }
                    )
                    MonoChip(
                        text = if (strings.isHindi) "रुपये से वजन" else "Budget → Weight",
                        selected = isBudgetMode,
                        onClick = { isBudgetMode = true }
                    )
                }

                // Category keeps Mass & Volume strictly separate!
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoChip(
                        text = if (strings.isHindi) "वजन (KG/GM/TON)" else "Mass (KG/GM/TON)",
                        selected = selectedCategory == UnitCategory.MASS,
                        onClick = {
                            selectedCategory = UnitCategory.MASS
                            selectedUnitId = null
                        }
                    )
                    MonoChip(
                        text = if (strings.isHindi) "लीटर (L/ML/KL)" else "Volume (L/ML/KL)",
                        selected = selectedCategory == UnitCategory.VOLUME,
                        onClick = {
                            selectedCategory = UnitCategory.VOLUME
                            selectedUnitId = null
                        }
                    )
                    if (units.any { it.category == UnitCategory.CUSTOM.id }) {
                        MonoChip(
                            text = if (strings.isHindi) "कस्टम" else "Custom",
                            selected = selectedCategory == UnitCategory.CUSTOM,
                            onClick = {
                                selectedCategory = UnitCategory.CUSTOM
                                selectedUnitId = null
                            }
                        )
                    }
                }

                MonochromeCard {
                    MonoTextField(
                        value = rateInput,
                        onValueChange = { rateInput = it },
                        label = if (strings.isHindi) "दर प्रति $baseSymbol (₹)" else "Rate per $baseSymbol (₹)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (!isBudgetMode) {
                        MonoTextField(
                            value = quantityInput,
                            onValueChange = { quantityInput = it },
                            label = if (strings.isHindi) "मात्रा (${activeUnit?.symbol ?: ""})" else "Quantity (${activeUnit?.symbol ?: ""})",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categoryUnits.forEach { unit ->
                                MonoChip(
                                    text = unit.symbol,
                                    selected = activeUnit?.id == unit.id,
                                    onClick = { selectedUnitId = unit.id }
                                )
                            }
                        }
                    } else {
                        MonoTextField(
                            value = budgetInput,
                            onValueChange = { budgetInput = it },
                            label = if (strings.isHindi) "ग्राहक की राशि (₹)" else "Customer Budget (₹)",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    MonoTextField(
                        value = productNameInput,
                        onValueChange = { productNameInput = it },
                        label = strings.productName
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MonoTextField(
                        value = customerNameInput,
                        onValueChange = { customerNameInput = it },
                        label = if (strings.isHindi) "ग्राहक नाम (वैकल्पिक)" else "Customer Name (Optional)"
                    )
                }

                MonochromeCard {
                    if (!isBudgetMode && result != null) {
                        ResultMetricRow(
                            label = if (strings.isHindi) "कुल $baseSymbol" else "Converted $baseSymbol",
                            value = "${CalculatorEngine.formatNumber(result.convertedBaseQuantity, 4)} $baseSymbol"
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MonoBorder)
                        ResultMetricRow(
                            label = if (strings.isHindi) "कुल राशि" else "Total Amount",
                            value = CalculatorEngine.formatInr(result.totalAmount, true),
                            bold = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MonoOutlinedButton(
                                text = strings.saveToHistory,
                                icon = Icons.Filled.Save,
                                onClick = {
                                    onSaveHistory(
                                        "${CalculatorEngine.formatNumber(qty)} ${result.selectedUnitSymbol} × ₹$rate/$baseSymbol",
                                        CalculatorEngine.formatInr(result.totalAmount, true),
                                        result.totalAmount,
                                        productNameInput,
                                        customerNameInput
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
                    } else {
                        ResultMetricRow(
                            label = if (strings.isHindi) "मिलेगा वजन / मात्रा ($baseSymbol)" else "Quantity in $baseSymbol",
                            value = "${CalculatorEngine.formatNumber(budgetWeight, 4)} $baseSymbol",
                            bold = true
                        )
                        if (selectedCategory == UnitCategory.MASS || selectedCategory == UnitCategory.VOLUME) {
                            val subUnit = if (selectedCategory == UnitCategory.MASS) "GM" else "ML"
                            ResultMetricRow(
                                label = subUnit,
                                value = "${CalculatorEngine.formatNumber(budgetWeight * 1000.0, 2)} $subUnit"
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        MonoPrimaryButton(
                            text = strings.saveToHistory,
                            icon = Icons.Filled.Save,
                            onClick = {
                                onSaveHistory(
                                    "₹$budget @ ₹$rate/$baseSymbol",
                                    "${CalculatorEngine.formatNumber(budgetWeight, 4)} $baseSymbol",
                                    budgetWeight,
                                    productNameInput,
                                    customerNameInput
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showPostDialog && result != null) {
        PostToKhataDialog(
            customers = customers,
            defaultAmount = result.totalAmount,
            defaultNote = listOf(productNameInput, "${CalculatorEngine.formatNumber(qty)} ${result.selectedUnitSymbol} × ₹$rate/$baseSymbol")
                .filter { it.isNotBlank() }
                .joinToString(" • "),
            onDismiss = { showPostDialog = false },
            onConfirm = { cid, type, amt, note ->
                onPostToKhata(
                    cid,
                    type,
                    amt,
                    note,
                    productNameInput,
                    "${CalculatorEngine.formatNumber(qty)} ${result.selectedUnitSymbol} × ₹$rate"
                )
                showPostDialog = false
            }
        )
    }
}

// ==================== 9. WEIGHT & UNIT CONVERTER CALCULATOR ====================

@Composable
fun UnitConverterCalculatorScreen(
    units: List<CustomUnitEntity>,
    history: List<CalculatorHistoryEntity>,
    onBack: () -> Unit,
    onManageUnits: () -> Unit,
    onSaveHistory: (String, String, Double) -> Unit,
    onDeleteHistory: (Long) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    var category by remember { mutableStateOf(UnitCategory.MASS) }
    val catUnits = remember(units, category) { units.filter { it.category == category.id } }

    var fromUnitId by remember { mutableStateOf<Long?>(null) }
    var toUnitId by remember { mutableStateOf<Long?>(null) }
    var valueInput by remember { mutableStateOf("1") }
    var fromMenuExpanded by remember { mutableStateOf(false) }
    var toMenuExpanded by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }

    val fromUnit = catUnits.firstOrNull { it.id == fromUnitId } ?: catUnits.firstOrNull()
    val toUnit = catUnits.firstOrNull { it.id == toUnitId } ?: catUnits.getOrNull(1) ?: catUnits.firstOrNull()
    val inputVal = valueInput.toDoubleOrNull() ?: 0.0

    val conversion = remember(inputVal, fromUnit, toUnit) {
        if (fromUnit != null && toUnit != null) {
            CalculatorEngine.convertUnit(inputVal, fromUnit, toUnit)
        } else null
    }

    Column(modifier = Modifier.fillMaxSize().background(MonoCanvas)) {
        MonochromeTopBar(
            title = strings.moduleTitle(CalculatorModuleType.UNIT_CONVERTER),
            subtitle = if (strings.isHindi) "वजन (Mass) व लीटर (Volume) अलग-अलग" else "Strict Mass vs Volume Separation",
            onBack = onBack,
            actions = {
                IconButton(onClick = onManageUnits, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Settings, contentDescription = strings.customUnits, tint = MonoBlack)
                }
                IconButton(onClick = { showHistory = !showHistory }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.History, contentDescription = strings.calculatorHistory, tint = MonoBlack)
                }
            }
        )
        if (showHistory) {
            ModuleHistoryList(
                history = history.filter { it.moduleType == CalculatorModuleType.UNIT_CONVERTER.id },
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
                        text = if (strings.isHindi) "वजन (Mass)" else "Mass (KG/GM/MG/TON)",
                        selected = category == UnitCategory.MASS,
                        onClick = {
                            category = UnitCategory.MASS
                            fromUnitId = null
                            toUnitId = null
                        }
                    )
                    MonoChip(
                        text = if (strings.isHindi) "आयतन (Volume)" else "Volume (L/ML/KL)",
                        selected = category == UnitCategory.VOLUME,
                        onClick = {
                            category = UnitCategory.VOLUME
                            fromUnitId = null
                            toUnitId = null
                        }
                    )
                    if (units.any { it.category == UnitCategory.CUSTOM.id }) {
                        MonoChip(
                            text = if (strings.isHindi) "कस्टम" else "Custom",
                            selected = category == UnitCategory.CUSTOM,
                            onClick = {
                                category = UnitCategory.CUSTOM
                                fromUnitId = null
                                toUnitId = null
                            }
                        )
                    }
                }

                MonochromeCard {
                    MonoTextField(
                        value = valueInput,
                        onValueChange = { valueInput = it },
                        label = if (strings.isHindi) "मात्रा दर्ज करें" else "Enter Value",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            MonoOutlinedButton(
                                text = fromUnit?.let { "${it.symbol} (${it.name})" } ?: "From",
                                onClick = { fromMenuExpanded = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(
                                expanded = fromMenuExpanded,
                                onDismissRequest = { fromMenuExpanded = false }
                            ) {
                                catUnits.forEach { u ->
                                    DropdownMenuItem(
                                        text = { Text("${u.name} (${u.symbol})") },
                                        onClick = {
                                            fromUnitId = u.id
                                            fromMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                val oldFrom = fromUnit?.id
                                fromUnitId = toUnit?.id
                                toUnitId = oldFrom
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.SwapVert, contentDescription = "Swap units", tint = MonoBlack)
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            MonoOutlinedButton(
                                text = toUnit?.let { "${it.symbol} (${it.name})" } ?: "To",
                                onClick = { toMenuExpanded = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(
                                expanded = toMenuExpanded,
                                onDismissRequest = { toMenuExpanded = false }
                            ) {
                                catUnits.forEach { u ->
                                    DropdownMenuItem(
                                        text = { Text("${u.name} (${u.symbol})") },
                                        onClick = {
                                            toUnitId = u.id
                                            toMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (conversion != null && conversion.isValidCategoryMatch) {
                    MonochromeCard {
                        Text(
                            text = "${CalculatorEngine.formatNumber(inputVal, 6)} ${conversion.fromUnit.symbol} =",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MonoSlate
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${CalculatorEngine.formatNumber(conversion.outputValue, 6)} ${conversion.toUnit.symbol}",
                            style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                            color = MonoBlack
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MonoBorder)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (strings.isHindi) "सभी समान श्रेणी इकाइयाँ (${category.id})" else "All ${category.id} Equivalents",
                            style = MaterialTheme.typography.labelLarge,
                            color = MonoSlate
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        catUnits.forEach { target ->
                            val rowRes = CalculatorEngine.convertUnit(inputVal, conversion.fromUnit, target)
                            ResultMetricRow(
                                label = "${target.name} (${target.symbol})",
                                value = CalculatorEngine.formatNumber(rowRes.outputValue, 6)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        MonoPrimaryButton(
                            text = strings.saveToHistory,
                            icon = Icons.Filled.Save,
                            onClick = {
                                onSaveHistory(
                                    "${CalculatorEngine.formatNumber(inputVal)} ${conversion.fromUnit.symbol} → ${conversion.toUnit.symbol}",
                                    "${CalculatorEngine.formatNumber(conversion.outputValue, 6)} ${conversion.toUnit.symbol}",
                                    conversion.outputValue
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

// ==================== 10. ADD-SUBTRACT RUNNING TAPE CALCULATOR ====================

@Composable
fun AddSubtractCalculatorScreen(
    history: List<CalculatorHistoryEntity>,
    customers: List<CustomerEntity>,
    onBack: () -> Unit,
    onSaveHistory: (String, String, Double) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onPostToKhata: (Long, TransactionType, Double, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    val entries = remember { mutableStateListOf<TapeEntry>() }
    var nextId by remember { mutableStateOf(1L) }
    var itemLabel by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var showHistory by remember { mutableStateOf(false) }
    var showPostDialog by remember { mutableStateOf(false) }

    val totals = CalculatorEngine.computeTapeTotals(entries)

    fun addTapeEntry(isAdd: Boolean) {
        val amt = amountInput.toDoubleOrNull() ?: return
        if (amt <= 0.0) return
        entries.add(
            0,
            TapeEntry(
                id = nextId++,
                label = itemLabel.trim().ifEmpty { if (isAdd) "Item #${entries.size + 1}" else "Deduction #${entries.size + 1}" },
                amount = amt,
                isAddition = isAdd
            )
        )
        amountInput = ""
        itemLabel = ""
    }

    Column(modifier = Modifier.fillMaxSize().background(MonoCanvas)) {
        MonochromeTopBar(
            title = strings.moduleTitle(CalculatorModuleType.ADD_SUBTRACT),
            subtitle = strings.moduleSubtitle(CalculatorModuleType.ADD_SUBTRACT),
            onBack = onBack,
            actions = {
                IconButton(onClick = { showHistory = !showHistory }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.History, contentDescription = strings.calculatorHistory, tint = MonoBlack)
                }
            }
        )
        if (showHistory) {
            ModuleHistoryList(
                history = history.filter { it.moduleType == CalculatorModuleType.ADD_SUBTRACT.id },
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MonochromeCard(containerColor = MonoBlack) {
                    Text(
                        text = if (strings.isHindi) "कुल शुद्ध जोड़ (Net Total)" else "Net Tape Total (${totals.entryCount} items)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MonoSoftGrey
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = CalculatorEngine.formatInr(totals.netTotal, true),
                        style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = MonoWhite
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "+ ${CalculatorEngine.formatInr(totals.addTotal)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = MonoWhite
                        )
                        Text(
                            text = "− ${CalculatorEngine.formatInr(totals.subtractTotal)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = MonoSoftGrey
                        )
                    }
                }

                MonochromeCard {
                    MonoTextField(
                        value = itemLabel,
                        onValueChange = { itemLabel = it },
                        label = if (strings.isHindi) "सामान / विवरण (वैकल्पिक)" else "Item Description (Optional)"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MonoTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = strings.amount,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.testTag("tape_amount_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MonoPrimaryButton(
                            text = if (strings.isHindi) "+ जोड़ें" else "+ Add",
                            icon = Icons.Filled.Add,
                            onClick = { addTapeEntry(true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tape_add_btn")
                        )
                        MonoOutlinedButton(
                            text = if (strings.isHindi) "− घटाएं" else "− Subtract",
                            icon = Icons.Filled.Remove,
                            onClick = { addTapeEntry(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tape_sub_btn")
                        )
                    }
                }

                if (entries.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MonoOutlinedButton(
                            text = strings.saveToHistory,
                            icon = Icons.Filled.Save,
                            onClick = {
                                val summary = entries.reversed().joinToString(" ") {
                                    (if (it.isAddition) "+" else "−") + CalculatorEngine.formatNumber(it.amount, 2)
                                }
                                onSaveHistory(summary.take(120), CalculatorEngine.formatInr(totals.netTotal, true), totals.netTotal)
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

                    MonochromeCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (strings.isHindi) "पर्चा सूची" else "Running Entries",
                                style = MaterialTheme.typography.titleMedium,
                                color = MonoBlack
                            )
                            Text(
                                text = if (strings.isHindi) "सब साफ करें" else "Clear All",
                                style = MaterialTheme.typography.labelLarge,
                                color = MonoSlate,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { entries.clear() }
                                    .padding(6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        entries.forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.label, style = MaterialTheme.typography.bodyLarge, color = MonoBlack)
                                }
                                Text(
                                    text = (if (entry.isAddition) "+ " else "− ") + CalculatorEngine.formatInr(entry.amount, true),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = MonoBlack
                                )
                                IconButton(onClick = { entries.remove(entry) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = strings.delete, tint = MonoSlate)
                                }
                            }
                            HorizontalDivider(color = MonoSoftGrey)
                        }
                    }
                }
            }
        }
    }

    if (showPostDialog) {
        PostToKhataDialog(
            customers = customers,
            defaultAmount = kotlin.math.abs(totals.netTotal),
            defaultNote = "Parchaa (${entries.size} items): Net ${CalculatorEngine.formatInr(totals.netTotal)}",
            onDismiss = { showPostDialog = false },
            onConfirm = { cid, type, amt, note ->
                onPostToKhata(cid, type, amt, note)
                showPostDialog = false
            }
        )
    }
}
