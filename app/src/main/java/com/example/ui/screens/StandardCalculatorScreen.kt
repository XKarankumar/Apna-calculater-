package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.calculator.CalculatorEngine
import com.example.data.db.CalculatorHistoryEntity
import com.example.data.db.CalculatorModuleType
import com.example.data.db.CustomerEntity
import com.example.data.db.TransactionType
import com.example.ui.components.MonoOutlinedButton
import com.example.ui.components.MonoPrimaryButton
import com.example.ui.components.MonochromeCard
import com.example.ui.components.MonochromeTopBar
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

@Composable
fun StandardCalculatorScreen(
    history: List<CalculatorHistoryEntity>,
    customers: List<CustomerEntity>,
    onBack: () -> Unit,
    onSaveHistory: (expression: String, resultText: String, resultValue: Double) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onPostToKhata: (customerId: Long, type: TransactionType, amount: Double, notes: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    var expression by remember { mutableStateOf("") }
    var evaluatedText by remember { mutableStateOf("0") }
    var evaluatedValue by remember { mutableStateOf(0.0) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showPostDialog by remember { mutableStateOf(false) }

    val livePreview = remember(expression) {
        if (expression.isBlank()) null else CalculatorEngine.evaluateExpression(expression)
    }

    fun appendToken(token: String) {
        val operators = setOf("+", "−", "×", "÷")
        if (token in operators) {
            if (expression.isEmpty()) {
                if (token == "−") expression = "−"
                return
            }
            val last = expression.last().toString()
            if (last in operators) {
                expression = expression.dropLast(1) + token
                return
            }
        }
        if (token == ".") {
            val lastSegment = expression.split('+', '−', '×', '÷', '(', ')').lastOrNull() ?: ""
            if (lastSegment.contains('.')) return
            if (lastSegment.isEmpty()) {
                expression += "0."
                return
            }
        }
        expression += token
    }

    fun toggleParen() {
        val openCount = expression.count { it == '(' }
        val closeCount = expression.count { it == ')' }
        val last = expression.lastOrNull()
        expression += if (openCount > closeCount && last != null && (last.isDigit() || last == ')' || last == '%')) {
            ")"
        } else {
            if (last != null && (last.isDigit() || last == ')' || last == '%')) "×(" else "("
        }
    }

    fun evaluateNow() {
        if (expression.isBlank()) return
        val res = CalculatorEngine.evaluateExpression(expression)
        evaluatedText = res.formatted
        if (!res.isError && res.value != null) {
            evaluatedValue = res.value
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MonoCanvas)
    ) {
        MonochromeTopBar(
            title = strings.moduleTitle(CalculatorModuleType.STANDARD),
            subtitle = strings.moduleSubtitle(CalculatorModuleType.STANDARD),
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = { showHistorySheet = !showHistorySheet },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Filled.History, contentDescription = strings.calculatorHistory, tint = MonoBlack)
                }
            }
        )

        if (showHistorySheet) {
            ModuleHistoryList(
                history = history.filter { it.moduleType == CalculatorModuleType.STANDARD.id },
                onSelect = { item ->
                    expression = item.expressionSummary
                    evaluatedText = item.resultText
                    evaluatedValue = item.resultValue
                    showHistorySheet = false
                },
                onDelete = onDeleteHistory,
                modifier = Modifier.weight(1f)
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Monochrome Display Panel
                MonochromeCard(
                    containerColor = MonoWhite,
                    borderColor = MonoBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (expression.isEmpty()) "0" else expression,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("std_calc_expression"),
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 24.sp
                        ),
                        color = MonoSlate,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val displayMain = if (livePreview != null && !livePreview.isError) {
                        livePreview.formatted
                    } else {
                        evaluatedText
                    }
                    Text(
                        text = displayMain,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("std_calc_result"),
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MonoBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonoOutlinedButton(
                            text = strings.saveToHistory,
                            icon = Icons.Filled.Save,
                            onClick = {
                                evaluateNow()
                                val res = CalculatorEngine.evaluateExpression(expression)
                                if (!res.isError && res.value != null) {
                                    onSaveHistory(expression.ifBlank { "0" }, res.formatted, res.value)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MonoPrimaryButton(
                            text = strings.addToLedger,
                            icon = Icons.Filled.AccountBalanceWallet,
                            onClick = {
                                evaluateNow()
                                showPostDialog = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Monochrome Tactile Keypad
                val rows = listOf(
                    listOf("AC", "( )", "%", "÷"),
                    listOf("7", "8", "9", "×"),
                    listOf("4", "5", "6", "−"),
                    listOf("1", "2", "3", "+"),
                    listOf("DEL", "0", ".", "=")
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            row.forEach { key ->
                                val isEquals = key == "="
                                val isOperator = key in setOf("÷", "×", "−", "+", "%", "( )")
                                val isClear = key == "AC"
                                val bgColor = when {
                                    isEquals -> MonoBlack
                                    isClear -> MonoDarkGrey
                                    isOperator -> MonoSoftGrey
                                    else -> MonoWhite
                                }
                                val fgColor = when {
                                    isEquals || isClear -> MonoWhite
                                    else -> MonoBlack
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(58.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            when (key) {
                                                "AC" -> {
                                                    expression = ""
                                                    evaluatedText = "0"
                                                    evaluatedValue = 0.0
                                                }
                                                "DEL" -> {
                                                    if (expression.isNotEmpty()) {
                                                        expression = expression.dropLast(1)
                                                    }
                                                }
                                                "( )" -> toggleParen()
                                                "=" -> {
                                                    evaluateNow()
                                                    val res = CalculatorEngine.evaluateExpression(expression)
                                                    if (!res.isError && res.value != null) {
                                                        expression = res.value.let {
                                                            if (it == it.toLong().toDouble()) it.toLong().toString() else it.toString()
                                                        }
                                                    }
                                                }
                                                else -> appendToken(key)
                                            }
                                        }
                                        .testTag("std_key_$key"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = bgColor,
                                    border = BorderStroke(1.dp, if (isEquals || isClear) MonoCharcoal else MonoBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (key == "DEL") {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = "Backspace",
                                                tint = fgColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        } else {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = fgColor
                                            )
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

    if (showPostDialog) {
        val currentVal = livePreview?.value ?: evaluatedValue
        PostToKhataDialog(
            customers = customers,
            defaultAmount = kotlin.math.abs(currentVal),
            defaultNote = "Calc: ${expression.ifBlank { evaluatedText }}",
            onDismiss = { showPostDialog = false },
            onConfirm = { customerId, type, amount, note ->
                onPostToKhata(customerId, type, amount, note)
                showPostDialog = false
            }
        )
    }
}

@Composable
fun ModuleHistoryList(
    history: List<CalculatorHistoryEntity>,
    onSelect: (CalculatorHistoryEntity) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    if (history.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = strings.noHistoryTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MonoSlate
            )
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(history, key = { it.id }) { item ->
                MonochromeCard(
                    onClick = { onSelect(item) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.expressionSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MonoSlate
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.resultText,
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                                color = MonoBlack
                            )
                            if (item.productName.isNotBlank() || item.customerName.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = listOf(item.productName, item.customerName)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MonoLightMuted
                                )
                            }
                        }
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = strings.delete, tint = MonoSlate)
                        }
                    }
                }
            }
        }
    }
}
