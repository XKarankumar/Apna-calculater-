package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class CalculatorModuleType(val id: String) {
    STANDARD("STANDARD"),
    PERCENTAGE("PERCENTAGE"),
    GST("GST"),
    DISCOUNT("DISCOUNT"),
    PROFIT_LOSS("PROFIT_LOSS"),
    EMI("EMI"),
    INTEREST("INTEREST"),
    KG_PRICE("KG_PRICE"),
    UNIT_CONVERTER("UNIT_CONVERTER"),
    ADD_SUBTRACT("ADD_SUBTRACT");

    companion object {
        fun fromId(id: String): CalculatorModuleType =
            entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

enum class TransactionType(val id: String) {
    UDHAAR("UDHAAR"),
    JAMA("JAMA");

    companion object {
        fun fromId(id: String): TransactionType =
            if (id == JAMA.id) JAMA else UDHAAR
    }
}

enum class UnitCategory(val id: String) {
    MASS("MASS"),
    VOLUME("VOLUME"),
    CUSTOM("CUSTOM");

    companion object {
        fun fromId(id: String): UnitCategory =
            entries.firstOrNull { it.id == id } ?: CUSTOM
    }
}

enum class SmsEventType(val id: String) {
    NEW_UDHAAR("NEW_UDHAAR"),
    PAYMENT_RECEIVED("PAYMENT_RECEIVED"),
    BALANCE_UPDATE("BALANCE_UPDATE"),
    REMINDER("REMINDER"),
    CUSTOM("CUSTOM");

    companion object {
        fun fromId(id: String): SmsEventType =
            entries.firstOrNull { it.id == id } ?: CUSTOM
    }
}

enum class SmsSendMode(val id: String) {
    INTENT_FALLBACK("INTENT_FALLBACK"),
    DIRECT_SMS("DIRECT_SMS");

    companion object {
        fun fromId(id: String): SmsSendMode =
            if (id == DIRECT_SMS.id) DIRECT_SMS else INTENT_FALLBACK
    }
}

enum class SmsDeliveryStatus(val id: String) {
    PENDING("PENDING"),
    SENT("SENT"),
    DELIVERED("DELIVERED"),
    FAILED("FAILED"),
    OPENED_SMS_APP("OPENED_SMS_APP"),
    CANCELLED_DUPLICATE("CANCELLED_DUPLICATE");

    companion object {
        fun fromId(id: String): SmsDeliveryStatus =
            entries.firstOrNull { it.id == id } ?: PENDING
    }
}

enum class ReminderStatus(val id: String) {
    SCHEDULED("SCHEDULED"),
    TRIGGERED("TRIGGERED"),
    CANCELLED("CANCELLED");

    companion object {
        fun fromId(id: String): ReminderStatus =
            entries.firstOrNull { it.id == id } ?: SCHEDULED
    }
}

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String,
    val address: String = "",
    val openingBalance: Double = 0.0,
    val currentBalance: Double = 0.0,
    val smsConsent: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false
)

@Entity(
    tableName = "ledger_transactions",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("customerId"), Index("timestamp")]
)
data class LedgerTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerId: Long,
    val type: String, // UDHAAR or JAMA
    val amount: Double,
    val balanceAfter: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String = "",
    val invoiceNumber: String = "",
    val productName: String = "",
    val quantitySummary: String = "",
    val isDeleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "audit_logs",
    indices = [Index("customerId"), Index("timestamp")]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val entityType: String, // CUSTOMER, TRANSACTION, CALCULATOR, UNIT, BACKUP
    val entityId: Long,
    val customerId: Long? = null,
    val action: String, // CREATE, UPDATE, DELETE, RESTORE
    val previousSnapshotJson: String = "",
    val newSnapshotJson: String = "",
    val summary: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "calculator_history",
    indices = [Index("moduleType"), Index("timestamp")]
)
data class CalculatorHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val moduleType: String,
    val title: String,
    val expressionSummary: String,
    val resultText: String,
    val resultValue: Double = 0.0,
    val productName: String = "",
    val customerName: String = "",
    val detailsJson: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_units",
    indices = [Index("category")]
)
data class CustomUnitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val symbol: String,
    val category: String, // MASS, VOLUME, CUSTOM
    val factorToBase: Double,
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sms_logs",
    indices = [Index("customerId"), Index("timestamp"), Index("dedupeKey")]
)
data class SmsLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerId: Long,
    val customerName: String,
    val phoneNumber: String,
    val eventType: String,
    val messageBody: String,
    val sendMethod: String, // DIRECT_SMS or INTENT_FALLBACK
    val deliveryStatus: String,
    val dedupeKey: String = "",
    val errorMessage: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "scheduled_reminders",
    indices = [Index("customerId"), Index("scheduledAt")]
)
data class ScheduledReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerId: Long,
    val customerName: String,
    val phoneNumber: String,
    val scheduledAt: Long,
    val messageBody: String,
    val status: String = ReminderStatus.SCHEDULED.id,
    val createdAt: Long = System.currentTimeMillis()
)
