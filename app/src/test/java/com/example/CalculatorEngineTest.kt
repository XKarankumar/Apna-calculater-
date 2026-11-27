package com.example

import com.example.data.calculator.CalculatorEngine
import com.example.data.calculator.CompoundingFrequency
import com.example.data.calculator.PercentageMode
import com.example.data.calculator.TapeEntry
import com.example.data.db.CustomUnitEntity
import com.example.data.db.UnitCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    @Test
    fun `standard calculator evaluates BODMAS and percentage correctly`() {
        assertEquals(14.0, CalculatorEngine.evaluateExpression("2+3×4").value!!, 1e-6)
        assertEquals(20.0, CalculatorEngine.evaluateExpression("(2+3)×4").value!!, 1e-6)
        assertEquals(220.0, CalculatorEngine.evaluateExpression("200+10%").value!!, 1e-6)
        assertEquals(180.0, CalculatorEngine.evaluateExpression("200−10%").value!!, 1e-6)
        assertEquals(20.0, CalculatorEngine.evaluateExpression("200×10%").value!!, 1e-6)
        assertTrue(CalculatorEngine.evaluateExpression("10÷0").isError)
    }

    @Test
    fun `percentage calculator covers all three modes`() {
        val r1 = CalculatorEngine.calculatePercentage(PercentageMode.PERCENT_OF, 18.0, 2500.0)
        assertEquals(450.0, r1.resultValue, 1e-6)

        val r2 = CalculatorEngine.calculatePercentage(PercentageMode.WHAT_PERCENT, 450.0, 2500.0)
        assertEquals(18.0, r2.resultValue, 1e-6)

        val r3 = CalculatorEngine.calculatePercentage(PercentageMode.PERCENT_CHANGE, 1000.0, 1250.0)
        assertEquals(25.0, r3.resultValue, 1e-6)
    }

    @Test
    fun `gst calculator computes exclusive, inclusive, CGST-SGST, and IGST accurately`() {
        val excl = CalculatorEngine.calculateGst(1000.0, 18.0, isInclusive = false, isInterState = false)
        assertEquals(1000.0, excl.baseAmount, 1e-6)
        assertEquals(90.0, excl.cgstAmount, 1e-6)
        assertEquals(90.0, excl.sgstAmount, 1e-6)
        assertEquals(180.0, excl.totalGst, 1e-6)
        assertEquals(1180.0, excl.totalAmount, 1e-6)

        val incl = CalculatorEngine.calculateGst(1180.0, 18.0, isInclusive = true, isInterState = true)
        assertEquals(1000.0, incl.baseAmount, 1e-4)
        assertEquals(180.0, incl.igstAmount, 1e-4)
        assertEquals(0.0, incl.cgstAmount, 1e-6)
    }

    @Test
    fun `discount calculator computes single and stacked discounts`() {
        val single = CalculatorEngine.calculateDiscount(1000.0, 20.0)
        assertEquals(200.0, single.totalSaved, 1e-6)
        assertEquals(800.0, single.finalPrice, 1e-6)

        val stacked = CalculatorEngine.calculateDiscount(1000.0, 20.0, 10.0)
        assertEquals(280.0, stacked.totalSaved, 1e-6)
        assertEquals(720.0, stacked.finalPrice, 1e-6)
        assertEquals(28.0, stacked.effectiveDiscountPercent, 1e-6)
    }

    @Test
    fun `profit and loss calculator handles profit, loss, and extra expenses`() {
        val profit = CalculatorEngine.calculateProfitLoss(500.0, 650.0, 2.0, 100.0)
        assertEquals(1100.0, profit.totalCost, 1e-6)
        assertEquals(1300.0, profit.totalRevenue, 1e-6)
        assertEquals(200.0, profit.netAmount, 1e-6)
        assertTrue(profit.isProfit)

        val loss = CalculatorEngine.calculateProfitLoss(500.0, 450.0, 1.0, 0.0)
        assertFalse(loss.isProfit)
        assertEquals(-50.0, loss.netAmount, 1e-6)
        assertEquals(10.0, loss.percentageOnCost, 1e-6)
    }

    @Test
    fun `emi calculator returns standard amortization math`() {
        val emi = CalculatorEngine.calculateEmi(100000.0, 12.0, 12)
        // Standard EMI for 100,000 @ 12% p.a. for 12 months is 8,884.88
        assertEquals(8884.88, emi.monthlyEmi, 0.05)
        assertEquals(12, emi.schedule.size)
        assertEquals(0.0, emi.schedule.last().closingBalance, 0.5)
    }

    @Test
    fun `interest calculator handles simple, compound, and monthly desi rates`() {
        val simpleMonthly = CalculatorEngine.calculateInterest(
            principal = 50000.0,
            ratePercent = 2.0,
            isMonthlyRate = true,
            years = 0.0,
            months = 6.0,
            days = 0.0,
            isCompound = false
        )
        assertEquals(6000.0, simpleMonthly.interestAmount, 1e-4)
        assertEquals(56000.0, simpleMonthly.totalAmount, 1e-4)

        val compoundAnnual = CalculatorEngine.calculateInterest(
            principal = 10000.0,
            ratePercent = 10.0,
            isMonthlyRate = false,
            years = 2.0,
            months = 0.0,
            days = 0.0,
            isCompound = true,
            compoundingFrequency = CompoundingFrequency.ANNUALLY
        )
        assertEquals(2100.0, compoundAnnual.interestAmount, 1e-4)
    }

    @Test
    fun `kg price calculator handles decimal quantities and unit scaling`() {
        val gm = CustomUnitEntity(id = 2, name = "Gram", symbol = "GM", category = UnitCategory.MASS.id, factorToBase = 0.001, isBuiltIn = true)
        val res = CalculatorEngine.calculateKgPrice(ratePerBaseUnit = 80.0, quantity = 750.0, selectedUnit = gm, baseUnitSymbol = "KG")
        assertEquals(0.75, res.convertedBaseQuantity, 1e-6)
        assertEquals(60.0, res.totalAmount, 1e-6)
    }

    @Test
    fun `unit converter enforces mass vs volume separation and rejects KL to KG`() {
        val kg = CustomUnitEntity(id = 1, name = "Kilogram", symbol = "KG", category = UnitCategory.MASS.id, factorToBase = 1.0, isBuiltIn = true)
        val gm = CustomUnitEntity(id = 2, name = "Gram", symbol = "GM", category = UnitCategory.MASS.id, factorToBase = 0.001, isBuiltIn = true)
        val kl = CustomUnitEntity(id = 7, name = "Kilolitre", symbol = "KL", category = UnitCategory.VOLUME.id, factorToBase = 1000.0, isBuiltIn = true)
        val ml = CustomUnitEntity(id = 6, name = "Millilitre", symbol = "ML", category = UnitCategory.VOLUME.id, factorToBase = 0.001, isBuiltIn = true)

        val massConv = CalculatorEngine.convertUnit(2.5, kg, gm)
        assertTrue(massConv.isValidCategoryMatch)
        assertEquals(2500.0, massConv.outputValue, 1e-6)

        val volConv = CalculatorEngine.convertUnit(1.0, kl, ml)
        assertTrue(volConv.isValidCategoryMatch)
        assertEquals(1_000_000.0, volConv.outputValue, 1e-3)

        val crossCategory = CalculatorEngine.convertUnit(1.0, kl, kg)
        assertFalse(crossCategory.isValidCategoryMatch)
    }

    @Test
    fun `add subtract tape computes additions, subtractions, and net total`() {
        val entries = listOf(
            TapeEntry(1, "Rice", 500.0, true),
            TapeEntry(2, "Sugar", 250.0, true),
            TapeEntry(3, "Return", 100.0, false)
        )
        val totals = CalculatorEngine.computeTapeTotals(entries)
        assertEquals(750.0, totals.addTotal, 1e-6)
        assertEquals(100.0, totals.subtractTotal, 1e-6)
        assertEquals(650.0, totals.netTotal, 1e-6)
    }
}
