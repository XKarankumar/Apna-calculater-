package com.example

import com.example.data.calculator.CalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun formatInr_formatsIndianNumberingSystem() {
        assertEquals("₹1,23,456", CalculatorEngine.formatInr(123456.0))
        assertEquals("₹1,000.5", CalculatorEngine.formatInr(1000.50))
    }
}
