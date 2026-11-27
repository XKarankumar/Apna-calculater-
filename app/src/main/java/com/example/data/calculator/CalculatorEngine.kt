package com.example.data.calculator

import com.example.data.db.CustomUnitEntity
import com.example.data.db.UnitCategory
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

data class ExpressionResult(
    val value: Double?,
    val formatted: String,
    val isError: Boolean = false,
    val errorReason: String = ""
)

enum class PercentageMode {
    PERCENT_OF,
    WHAT_PERCENT,
    PERCENT_CHANGE
}

data class PercentageResult(
    val resultValue: Double,
    val formulaLabel: String,
    val secondaryText: String
)

data class GstResult(
    val baseAmount: Double,
    val gstRate: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val igstAmount: Double,
    val totalGst: Double,
    val totalAmount: Double,
    val isInclusive: Boolean,
    val isInterState: Boolean
)

data class DiscountResult(
    val originalPrice: Double,
    val firstDiscountAmount: Double,
    val secondDiscountAmount: Double,
    val totalSaved: Double,
    val finalPrice: Double,
    val effectiveDiscountPercent: Double
)

data class ProfitLossResult(
    val totalCost: Double,
    val totalRevenue: Double,
    val netAmount: Double,
    val isProfit: Boolean,
    val percentageOnCost: Double,
    val marginOnRevenue: Double
)

data class EmiMonthRow(
    val month: Int,
    val emi: Double,
    val principalPaid: Double,
    val interestPaid: Double,
    val closingBalance: Double
)

data class EmiResult(
    val principal: Double,
    val annualRatePercent: Double,
    val tenureMonths: Int,
    val monthlyEmi: Double,
    val totalInterest: Double,
    val totalPayable: Double,
    val schedule: List<EmiMonthRow>
)

enum class CompoundingFrequency(val periodsPerYear: Int) {
    ANNUALLY(1),
    HALF_YEARLY(2),
    QUARTERLY(4),
    MONTHLY(12)
}

data class InterestResult(
    val principal: Double,
    val interestAmount: Double,
    val totalAmount: Double,
    val effectiveAnnualRate: Double,
    val durationYears: Double,
    val isCompound: Boolean
)

data class KgPriceResult(
    val quantityInSelectedUnit: Double,
    val selectedUnitSymbol: String,
    val baseUnitSymbol: String,
    val convertedBaseQuantity: Double,
    val ratePerBaseUnit: Double,
    val totalAmount: Double
)

data class UnitConversionResult(
    val inputValue: Double,
    val fromUnit: CustomUnitEntity,
    val toUnit: CustomUnitEntity,
    val outputValue: Double,
    val isValidCategoryMatch: Boolean,
    val errorReason: String = ""
)

data class TapeEntry(
    val id: Long,
    val label: String,
    val amount: Double,
    val isAddition: Boolean
)

data class TapeTotals(
    val addTotal: Double,
    val subtractTotal: Double,
    val netTotal: Double,
    val entryCount: Int
)

object CalculatorEngine {

    /**
     * Formats currency in Indian numbering format: ₹1,23,456.50
     */
    fun formatInr(amount: Double, showDecimalsIfWhole: Boolean = false): String {
        val negative = amount < -0.0001
        val absVal = abs(amount)
        val formattedNumber = formatIndianNumber(absVal, maxDecimals = 2, minDecimals = if (showDecimalsIfWhole) 2 else 0)
        return if (negative) "-₹$formattedNumber" else "₹$formattedNumber"
    }

    fun formatNumber(value: Double, maxDecimals: Int = 4): String {
        if (value.isNaN() || value.isInfinite()) return "0"
        val rounded = if (abs(value) < 1e-10) 0.0 else value
        val symbols = DecimalFormatSymbols(Locale.US)
        val pattern = buildString {
            append("#,##0")
            if (maxDecimals > 0) {
                append(".")
                repeat(maxDecimals) { append("#") }
            }
        }
        val df = DecimalFormat(pattern, symbols)
        return df.format(rounded)
    }

    fun formatIndianNumber(value: Double, maxDecimals: Int = 2, minDecimals: Int = 0): String {
        if (value.isNaN() || value.isInfinite()) return "0"
        val safeValue = if (abs(value) < 1e-9) 0.0 else value
        val factor = 10.0.pow(maxDecimals)
        val rounded = (safeValue * factor).roundToLong() / factor
        val negative = rounded < 0
        val absRounded = abs(rounded)

        val parts = String.format(Locale.US, "%.${maxDecimals}f", absRounded).split(".")
        val intPart = parts[0]
        var decPart = if (parts.size > 1) parts[1] else ""
        while (decPart.length > minDecimals && decPart.endsWith('0')) {
            decPart = decPart.dropLast(1)
        }

        val groupedInt = if (intPart.length <= 3) {
            intPart
        } else {
            val lastThree = intPart.takeLast(3)
            val rest = intPart.dropLast(3)
            val restGrouped = rest.reversed().chunked(2).joinToString(",").reversed()
            "$restGrouped,$lastThree"
        }

        val sign = if (negative) "-" else ""
        return if (decPart.isEmpty()) "$sign$groupedInt" else "$sign$groupedInt.$decPart"
    }

    // 1. Standard Expression Evaluator (Recursive Descent with contextual % support)
    fun evaluateExpression(rawExpression: String): ExpressionResult {
        val cleaned = rawExpression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", "")
            .replace(" ", "")
        if (cleaned.isEmpty()) {
            return ExpressionResult(0.0, "0")
        }

        return try {
            val parser = ExpressionParser(cleaned)
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) {
                return ExpressionResult(null, "Error", isError = true, errorReason = "Invalid syntax")
            }
            if (result.isNaN() || result.isInfinite()) {
                return ExpressionResult(null, "Cannot divide by 0", isError = true, errorReason = "Divide by zero")
            }
            val cleanResult = if (abs(result) < 1e-12) 0.0 else result
            ExpressionResult(cleanResult, formatNumber(cleanResult, maxDecimals = 6))
        } catch (e: ArithmeticException) {
            ExpressionResult(null, "Cannot divide by 0", isError = true, errorReason = e.message ?: "Math error")
        } catch (_: Exception) {
            ExpressionResult(null, "Invalid expression", isError = true, errorReason = "Syntax error")
        }
    }

    private class ExpressionParser(private val input: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= input.length

        fun parseExpression(): Double {
            var left = parseTerm()
            while (!isAtEnd()) {
                when (input[pos]) {
                    '+' -> {
                        pos++
                        val term = parseTermWithBasePercent(left)
                        left += term
                    }
                    '-' -> {
                        pos++
                        val term = parseTermWithBasePercent(left)
                        left -= term
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseTermWithBasePercent(base: Double): Double {
            val startPos = pos
            val rawTerm = parseTerm()
            // Check if the term ended with a trailing '%' that was a standalone percentage in A + B%
            if (pos > startPos && pos <= input.length && input[pos - 1] == '%' && !hasOperatorSince(startPos)) {
                // parseFactor already divided by 100 (so 10% became 0.10), multiply by base!
                return base * rawTerm
            }
            return rawTerm
        }

        private fun hasOperatorSince(start: Int): Boolean {
            for (i in start until pos) {
                val c = input[i]
                if (c == '*' || c == '/') return true
            }
            return false
        }

        private fun parseTerm(): Double {
            var left = parseFactor()
            while (!isAtEnd()) {
                when (input[pos]) {
                    '*' -> {
                        pos++
                        left *= parseFactor()
                    }
                    '/' -> {
                        pos++
                        val right = parseFactor()
                        if (abs(right) < 1e-15) throw ArithmeticException("Division by zero")
                        left /= right
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseFactor(): Double {
            if (isAtEnd()) throw IllegalArgumentException("Unexpected end")
            val sign = when (input[pos]) {
                '+' -> { pos++; 1.0 }
                '-' -> { pos++; -1.0 }
                else -> 1.0
            }
            var value = if (!isAtEnd() && input[pos] == '(') {
                pos++
                val inner = parseExpression()
                if (!isAtEnd() && input[pos] == ')') pos++
                inner
            } else {
                parseNumber()
            }
            while (!isAtEnd() && input[pos] == '%') {
                pos++
                value /= 100.0
            }
            return sign * value
        }

        private fun parseNumber(): Double {
            val start = pos
            var dotSeen = false
            while (!isAtEnd()) {
                val ch = input[pos]
                if (ch.isDigit()) {
                    pos++
                } else if (ch == '.' && !dotSeen) {
                    dotSeen = true
                    pos++
                } else {
                    break
                }
            }
            if (start == pos) throw IllegalArgumentException("Expected number at $pos")
            return input.substring(start, pos).toDouble()
        }
    }

    // 2. Percentage Calculator
    fun calculatePercentage(mode: PercentageMode, x: Double, y: Double): PercentageResult {
        return when (mode) {
            PercentageMode.PERCENT_OF -> {
                val value = (x / 100.0) * y
                PercentageResult(
                    resultValue = value,
                    formulaLabel = "${formatNumber(x)}% × ${formatNumber(y)}",
                    secondaryText = "${formatNumber(x)}% of ${formatNumber(y)} = ${formatNumber(value)}"
                )
            }
            PercentageMode.WHAT_PERCENT -> {
                val value = if (abs(y) < 1e-12) 0.0 else (x / y) * 100.0
                PercentageResult(
                    resultValue = value,
                    formulaLabel = "(${formatNumber(x)} ÷ ${formatNumber(y)}) × 100",
                    secondaryText = "${formatNumber(value)}%"
                )
            }
            PercentageMode.PERCENT_CHANGE -> {
                val diff = y - x
                val value = if (abs(x) < 1e-12) 0.0 else (diff / x) * 100.0
                val prefix = if (value >= 0) "+" else ""
                PercentageResult(
                    resultValue = value,
                    formulaLabel = "((${formatNumber(y)} − ${formatNumber(x)}) ÷ ${formatNumber(x)}) × 100",
                    secondaryText = "$prefix${formatNumber(value)}% (${formatNumber(diff)})"
                )
            }
        }
    }

    // 3. GST Calculator
    fun calculateGst(
        amount: Double,
        gstRatePercent: Double,
        isInclusive: Boolean,
        isInterState: Boolean
    ): GstResult {
        val safeAmount = amount.coerceAtLeast(0.0)
        val safeRate = gstRatePercent.coerceAtLeast(0.0)
        val baseAmount: Double
        val totalGst: Double
        val totalAmount: Double

        if (isInclusive) {
            baseAmount = safeAmount / (1.0 + safeRate / 100.0)
            totalGst = safeAmount - baseAmount
            totalAmount = safeAmount
        } else {
            baseAmount = safeAmount
            totalGst = safeAmount * (safeRate / 100.0)
            totalAmount = safeAmount + totalGst
        }

        val cgst = if (isInterState) 0.0 else totalGst / 2.0
        val sgst = if (isInterState) 0.0 else totalGst / 2.0
        val igst = if (isInterState) totalGst else 0.0

        return GstResult(
            baseAmount = baseAmount,
            gstRate = safeRate,
            cgstAmount = cgst,
            sgstAmount = sgst,
            igstAmount = igst,
            totalGst = totalGst,
            totalAmount = totalAmount,
            isInclusive = isInclusive,
            isInterState = isInterState
        )
    }

    // 4. Discount Calculator (supports primary + optional stacked discount)
    fun calculateDiscount(
        originalPrice: Double,
        discount1Percent: Double,
        discount2Percent: Double = 0.0
    ): DiscountResult {
        val price = originalPrice.coerceAtLeast(0.0)
        val d1Pct = discount1Percent.coerceIn(0.0, 100.0)
        val d2Pct = discount2Percent.coerceIn(0.0, 100.0)

        val d1Amount = price * (d1Pct / 100.0)
        val afterD1 = price - d1Amount
        val d2Amount = afterD1 * (d2Pct / 100.0)
        val finalPrice = afterD1 - d2Amount
        val totalSaved = price - finalPrice
        val effectivePct = if (price > 0.0) (totalSaved / price) * 100.0 else 0.0

        return DiscountResult(
            originalPrice = price,
            firstDiscountAmount = d1Amount,
            secondDiscountAmount = d2Amount,
            totalSaved = totalSaved,
            finalPrice = finalPrice,
            effectiveDiscountPercent = effectivePct
        )
    }

    // 5. Profit & Loss Calculator
    fun calculateProfitLoss(
        costPricePerUnit: Double,
        sellingPricePerUnit: Double,
        quantity: Double = 1.0,
        extraExpense: Double = 0.0
    ): ProfitLossResult {
        val safeQty = quantity.coerceAtLeast(0.0)
        val totalCost = (costPricePerUnit.coerceAtLeast(0.0) * safeQty) + extraExpense.coerceAtLeast(0.0)
        val totalRevenue = sellingPricePerUnit.coerceAtLeast(0.0) * safeQty
        val net = totalRevenue - totalCost
        val isProfit = net >= 0.0
        val pctOnCost = if (totalCost > 0.0) (abs(net) / totalCost) * 100.0 else 0.0
        val marginOnRev = if (totalRevenue > 0.0) (abs(net) / totalRevenue) * 100.0 else 0.0

        return ProfitLossResult(
            totalCost = totalCost,
            totalRevenue = totalRevenue,
            netAmount = net,
            isProfit = isProfit,
            percentageOnCost = pctOnCost,
            marginOnRevenue = marginOnRev
        )
    }

    // 6. EMI Calculator
    fun calculateEmi(
        principal: Double,
        annualRatePercent: Double,
        tenureMonths: Int
    ): EmiResult {
        val p = principal.coerceAtLeast(0.0)
        val n = tenureMonths.coerceAtLeast(1)
        val monthlyRate = (annualRatePercent.coerceAtLeast(0.0) / 12.0) / 100.0

        val emi = if (monthlyRate == 0.0) {
            p / n
        } else {
            val factor = (1.0 + monthlyRate).pow(n)
            (p * monthlyRate * factor) / (factor - 1.0)
        }

        val totalPayable = emi * n
        val totalInterest = (totalPayable - p).coerceAtLeast(0.0)

        val schedule = mutableListOf<EmiMonthRow>()
        var balance = p
        val previewLimit = minOf(n, 360)
        for (month in 1..previewLimit) {
            val interestPaid = balance * monthlyRate
            val principalPaid = (emi - interestPaid).coerceAtMost(balance)
            balance = (balance - principalPaid).coerceAtLeast(0.0)
            schedule.add(
                EmiMonthRow(
                    month = month,
                    emi = emi,
                    principalPaid = principalPaid,
                    interestPaid = interestPaid,
                    closingBalance = balance
                )
            )
        }

        return EmiResult(
            principal = p,
            annualRatePercent = annualRatePercent,
            tenureMonths = n,
            monthlyEmi = emi,
            totalInterest = totalInterest,
            totalPayable = totalPayable,
            schedule = schedule
        )
    }

    // 7. Interest (Byaaj) Calculator
    fun calculateInterest(
        principal: Double,
        ratePercent: Double,
        isMonthlyRate: Boolean,
        years: Double,
        months: Double,
        days: Double,
        isCompound: Boolean,
        compoundingFrequency: CompoundingFrequency = CompoundingFrequency.ANNUALLY
    ): InterestResult {
        val p = principal.coerceAtLeast(0.0)
        val safeRate = ratePercent.coerceAtLeast(0.0)
        val totalYears = (years.coerceAtLeast(0.0)) +
            (months.coerceAtLeast(0.0) / 12.0) +
            (days.coerceAtLeast(0.0) / 365.0)
        val annualRate = if (isMonthlyRate) safeRate * 12.0 else safeRate

        val interest = if (!isCompound) {
            (p * annualRate * totalYears) / 100.0
        } else {
            val n = compoundingFrequency.periodsPerYear.toDouble()
            val amount = p * (1.0 + (annualRate / 100.0) / n).pow(n * totalYears)
            (amount - p).coerceAtLeast(0.0)
        }

        return InterestResult(
            principal = p,
            interestAmount = interest,
            totalAmount = p + interest,
            effectiveAnnualRate = annualRate,
            durationYears = totalYears,
            isCompound = isCompound
        )
    }

    // 8. KG Price Calculator (Quantity x Rate with decimal quantities & unit conversion within category)
    fun calculateKgPrice(
        ratePerBaseUnit: Double,
        quantity: Double,
        selectedUnit: CustomUnitEntity,
        baseUnitSymbol: String
    ): KgPriceResult {
        val safeRate = ratePerBaseUnit.coerceAtLeast(0.0)
        val safeQty = quantity.coerceAtLeast(0.0)
        val baseQuantity = safeQty * selectedUnit.factorToBase
        val total = baseQuantity * safeRate

        return KgPriceResult(
            quantityInSelectedUnit = safeQty,
            selectedUnitSymbol = selectedUnit.symbol,
            baseUnitSymbol = baseUnitSymbol,
            convertedBaseQuantity = baseQuantity,
            ratePerBaseUnit = safeRate,
            totalAmount = total
        )
    }

    fun calculateWeightFromBudget(
        ratePerBaseUnit: Double,
        budgetAmount: Double
    ): Double {
        if (ratePerBaseUnit <= 0.0 || budgetAmount <= 0.0) return 0.0
        return budgetAmount / ratePerBaseUnit
    }

    // 9. Unit Converter — strictly preserves Mass vs Volume vs Custom separation!
    fun convertUnit(
        value: Double,
        fromUnit: CustomUnitEntity,
        toUnit: CustomUnitEntity
    ): UnitConversionResult {
        if (fromUnit.category != toUnit.category) {
            return UnitConversionResult(
                inputValue = value,
                fromUnit = fromUnit,
                toUnit = toUnit,
                outputValue = 0.0,
                isValidCategoryMatch = false,
                errorReason = "Cannot convert ${fromUnit.category} (${fromUnit.symbol}) to ${toUnit.category} (${toUnit.symbol})"
            )
        }
        val baseValue = value * fromUnit.factorToBase
        val converted = if (toUnit.factorToBase == 0.0) 0.0 else baseValue / toUnit.factorToBase
        return UnitConversionResult(
            inputValue = value,
            fromUnit = fromUnit,
            toUnit = toUnit,
            outputValue = converted,
            isValidCategoryMatch = true
        )
    }

    // 10. Add-Subtract Running Tape
    fun computeTapeTotals(entries: List<TapeEntry>): TapeTotals {
        var addSum = 0.0
        var subSum = 0.0
        for (entry in entries) {
            if (entry.isAddition) addSum += entry.amount else subSum += entry.amount
        }
        return TapeTotals(
            addTotal = addSum,
            subtractTotal = subSum,
            netTotal = addSum - subSum,
            entryCount = entries.size
        )
    }
}
