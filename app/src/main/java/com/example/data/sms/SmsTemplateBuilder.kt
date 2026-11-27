package com.example.data.sms

import com.example.data.calculator.CalculatorEngine
import com.example.data.db.SmsEventType

object SmsTemplateBuilder {

    fun buildMessage(
        customerName: String,
        eventType: SmsEventType,
        transactionAmount: Double,
        totalUdhaar: Double,
        totalJama: Double,
        remainingBalance: Double,
        businessSignature: String,
        notes: String = "",
        customMessage: String = ""
    ): String {
        val signature = businessSignature.trim().ifEmpty { "CUSTOM HISAB" }
        val cleanName = customerName.trim().ifEmpty { "Customer" }

        if (eventType == SmsEventType.CUSTOM && customMessage.isNotBlank()) {
            return buildString {
                appendLine("Namaste $cleanName Ji,")
                appendLine()
                appendLine(customMessage.trim())
                appendLine()
                append("Thank you – $signature")
            }
        }

        val headerLine = when (eventType) {
            SmsEventType.NEW_UDHAAR -> "Naya Udhaar: ${CalculatorEngine.formatInr(transactionAmount)}"
            SmsEventType.PAYMENT_RECEIVED -> "Payment Prapt (Jama): ${CalculatorEngine.formatInr(transactionAmount)}"
            SmsEventType.REMINDER -> "Payment Reminder: Kripya baaki rashi jama karein."
            SmsEventType.BALANCE_UPDATE -> "Aapke khate ka vivaran:"
            SmsEventType.CUSTOM -> "Aapke khate ka vivaran:"
        }

        return buildString {
            appendLine("Namaste $cleanName Ji,")
            appendLine()
            if (eventType == SmsEventType.NEW_UDHAAR || eventType == SmsEventType.PAYMENT_RECEIVED) {
                appendLine(headerLine)
                if (notes.isNotBlank()) {
                    appendLine("Vivaran: ${notes.trim()}")
                }
                appendLine()
            } else {
                appendLine(headerLine)
                appendLine()
            }
            appendLine("Aapke khate ka vivaran:")
            appendLine()
            appendLine("Udhaar: ${CalculatorEngine.formatInr(totalUdhaar)}")
            appendLine("Jama: ${CalculatorEngine.formatInr(totalJama)}")
            appendLine("Baaki: ${CalculatorEngine.formatInr(remainingBalance)}")
            appendLine()
            append("Thank you – $signature")
        }
    }
}
