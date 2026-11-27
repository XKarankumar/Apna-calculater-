package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.db.AuditLogEntity
import com.example.data.db.CalculatorHistoryEntity
import com.example.data.db.CalculatorModuleType
import com.example.data.db.CustomUnitEntity
import com.example.data.db.CustomerEntity
import com.example.data.db.HisabDatabase
import com.example.data.db.LedgerTransactionEntity
import com.example.data.db.ReminderStatus
import com.example.data.db.ScheduledReminderEntity
import com.example.data.db.SmsDeliveryStatus
import com.example.data.db.SmsLogEntity
import com.example.data.db.TransactionType
import com.example.data.db.UnitCategory
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

data class CustomerTotalsSummary(
    val totalUdhaar: Double,
    val totalJama: Double,
    val remainingBalance: Double
)

class HisabRepository(private val db: HisabDatabase) {

    private val customerDao = db.customerDao()
    private val txDao = db.ledgerTransactionDao()
    private val auditDao = db.auditLogDao()
    private val historyDao = db.calculatorHistoryDao()
    private val unitDao = db.customUnitDao()
    private val smsDao = db.smsLogDao()
    private val reminderDao = db.scheduledReminderDao()

    val activeCustomers: Flow<List<CustomerEntity>> = customerDao.observeActiveCustomers()
    val allActiveTransactions: Flow<List<LedgerTransactionEntity>> = txDao.observeAllActiveTransactions()
    val allAuditLogs: Flow<List<AuditLogEntity>> = auditDao.observeAllAuditLogs()
    val allCalculatorHistory: Flow<List<CalculatorHistoryEntity>> = historyDao.observeAllHistory()
    val allUnits: Flow<List<CustomUnitEntity>> = unitDao.observeAllUnits()
    val allSmsLogs: Flow<List<SmsLogEntity>> = smsDao.observeAllSmsLogs()
    val allReminders: Flow<List<ScheduledReminderEntity>> = reminderDao.observeAllReminders()

    fun observeCustomer(customerId: Long): Flow<CustomerEntity?> =
        customerDao.observeCustomerById(customerId)

    fun observeCustomerTransactions(customerId: Long): Flow<List<LedgerTransactionEntity>> =
        txDao.observeActiveCustomerTransactions(customerId)

    fun observeCustomerAuditLogs(customerId: Long): Flow<List<AuditLogEntity>> =
        auditDao.observeCustomerAuditLogs(customerId)

    fun observeCustomerSmsLogs(customerId: Long): Flow<List<SmsLogEntity>> =
        smsDao.observeCustomerSmsLogs(customerId)

    suspend fun ensureBuiltInUnits() {
        HisabDatabase.ensureBuiltInUnits(db)
    }

    suspend fun addCustomer(
        name: String,
        phone: String,
        address: String,
        openingBalance: Double,
        smsConsent: Boolean
    ): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val entity = CustomerEntity(
            name = name.trim(),
            phone = normalizePhone(phone),
            address = address.trim(),
            openingBalance = openingBalance,
            currentBalance = openingBalance,
            smsConsent = smsConsent,
            createdAt = now,
            updatedAt = now
        )
        val id = customerDao.insertCustomer(entity)
        val saved = entity.copy(id = id)
        auditDao.insertAuditLog(
            AuditLogEntity(
                entityType = "CUSTOMER",
                entityId = id,
                customerId = id,
                action = "CREATE",
                previousSnapshotJson = "",
                newSnapshotJson = customerToJson(saved),
                summary = "Created customer ${saved.name} (Opening: ₹${saved.openingBalance})",
                timestamp = now
            )
        )
        id
    }

    suspend fun updateCustomer(
        customerId: Long,
        name: String,
        phone: String,
        address: String,
        openingBalance: Double,
        smsConsent: Boolean
    ) = db.withTransaction {
        val existing = customerDao.getCustomerById(customerId) ?: return@withTransaction
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            name = name.trim(),
            phone = normalizePhone(phone),
            address = address.trim(),
            openingBalance = openingBalance,
            smsConsent = smsConsent,
            updatedAt = now
        )
        customerDao.updateCustomer(updated)
        recalculateCustomerLedgerInternal(customerId, now)
        val finalCustomer = customerDao.getCustomerById(customerId) ?: updated
        auditDao.insertAuditLog(
            AuditLogEntity(
                entityType = "CUSTOMER",
                entityId = customerId,
                customerId = customerId,
                action = "UPDATE",
                previousSnapshotJson = customerToJson(existing),
                newSnapshotJson = customerToJson(finalCustomer),
                summary = "Updated customer ${finalCustomer.name}",
                timestamp = now
            )
        )
    }

    suspend fun updateCustomerSmsConsent(customerId: Long, consent: Boolean) = db.withTransaction {
        val existing = customerDao.getCustomerById(customerId) ?: return@withTransaction
        val now = System.currentTimeMillis()
        val updated = existing.copy(smsConsent = consent, updatedAt = now)
        customerDao.updateCustomer(updated)
        auditDao.insertAuditLog(
            AuditLogEntity(
                entityType = "CUSTOMER",
                entityId = customerId,
                customerId = customerId,
                action = "UPDATE",
                previousSnapshotJson = customerToJson(existing),
                newSnapshotJson = customerToJson(updated),
                summary = "SMS consent for ${updated.name} set to $consent",
                timestamp = now
            )
        )
    }

    suspend fun archiveCustomer(customerId: Long) = db.withTransaction {
        val existing = customerDao.getCustomerById(customerId) ?: return@withTransaction
        val now = System.currentTimeMillis()
        val archived = existing.copy(isArchived = true, updatedAt = now)
        customerDao.updateCustomer(archived)
        auditDao.insertAuditLog(
            AuditLogEntity(
                entityType = "CUSTOMER",
                entityId = customerId,
                customerId = customerId,
                action = "DELETE",
                previousSnapshotJson = customerToJson(existing),
                newSnapshotJson = customerToJson(archived),
                summary = "Archived customer ${existing.name} (Balance: ₹${existing.currentBalance})",
                timestamp = now
            )
        )
    }

    suspend fun addTransaction(
        customerId: Long,
        type: TransactionType,
        amount: Double,
        notes: String = "",
        invoiceNumber: String = "",
        productName: String = "",
        quantitySummary: String = "",
        timestamp: Long = System.currentTimeMillis()
    ): Long = db.withTransaction {
        val cleanAmount = amount.coerceAtLeast(0.0)
        val now = System.currentTimeMillis()
        val insertedId = txDao.insertTransaction(
            LedgerTransactionEntity(
                customerId = customerId,
                type = type.id,
                amount = cleanAmount,
                balanceAfter = 0.0,
                timestamp = timestamp,
                notes = notes.trim(),
                invoiceNumber = invoiceNumber.trim(),
                productName = productName.trim(),
                quantitySummary = quantitySummary.trim(),
                isDeleted = false,
                updatedAt = now
            )
        )
        recalculateCustomerLedgerInternal(customerId, now)
        val savedTx = txDao.getTransactionById(insertedId)
        val customer = customerDao.getCustomerById(customerId)
        auditDao.insertAuditLog(
            AuditLogEntity(
                entityType = "TRANSACTION",
                entityId = insertedId,
                customerId = customerId,
                action = "CREATE",
                previousSnapshotJson = "",
                newSnapshotJson = savedTx?.let { txToJson(it) } ?: "",
                summary = "${type.id} ₹$cleanAmount for ${customer?.name ?: "Customer #$customerId"} -> Baaki ₹${customer?.currentBalance ?: 0.0}",
                timestamp = now
            )
        )
        insertedId
    }

    suspend fun updateTransaction(
        transactionId: Long,
        type: TransactionType,
        amount: Double,
        notes: String,
        invoiceNumber: String,
        productName: String = "",
        quantitySummary: String = "",
        timestamp: Long
    ) = db.withTransaction {
        val existing = txDao.getTransactionById(transactionId) ?: return@withTransaction
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            type = type.id,
            amount = amount.coerceAtLeast(0.0),
            notes = notes.trim(),
            invoiceNumber = invoiceNumber.trim(),
            productName = productName.trim(),
            quantitySummary = quantitySummary.trim(),
            timestamp = timestamp,
            updatedAt = now
        )
        txDao.updateTransaction(updated)
        recalculateCustomerLedgerInternal(existing.customerId, now)
        val refreshed = txDao.getTransactionById(transactionId) ?: updated
        val customer = customerDao.getCustomerById(existing.customerId)
        auditDao.insertAuditLog(
            AuditLogEntity(
                entityType = "TRANSACTION",
                entityId = transactionId,
                customerId = existing.customerId,
                action = "UPDATE",
                previousSnapshotJson = txToJson(existing),
                newSnapshotJson = txToJson(refreshed),
                summary = "Edited ${existing.type} ₹${existing.amount} -> ${refreshed.type} ₹${refreshed.amount} (${customer?.name ?: ""})",
                timestamp = now
            )
        )
    }

    /**
     * Soft-deletes a transaction and preserves its complete previous state in the Audit Log
     * while deterministically recalculating all remaining transaction balances.
     */
    suspend fun softDeleteTransaction(transactionId: Long) = db.withTransaction {
        val existing = txDao.getTransactionById(transactionId) ?: return@withTransaction
        if (existing.isDeleted) return@withTransaction
        val now = System.currentTimeMillis()
        val softDeleted = existing.copy(isDeleted = true, updatedAt = now)
        txDao.updateTransaction(softDeleted)
        recalculateCustomerLedgerInternal(existing.customerId, now)
        val customer = customerDao.getCustomerById(existing.customerId)
        auditDao.insertAuditLog(
            AuditLogEntity(
                entityType = "TRANSACTION",
                entityId = transactionId,
                customerId = existing.customerId,
                action = "DELETE",
                previousSnapshotJson = txToJson(existing),
                newSnapshotJson = txToJson(softDeleted),
                summary = "Deleted ${existing.type} ₹${existing.amount} for ${customer?.name ?: "Customer"} (audit preserved)",
                timestamp = now
            )
        )
    }

    private suspend fun recalculateCustomerLedgerInternal(customerId: Long, now: Long) {
        val customer = customerDao.getCustomerById(customerId) ?: return
        val activeTxs = txDao.getActiveCustomerTransactionsAsc(customerId)
        var runningBalance = customer.openingBalance
        for (tx in activeTxs) {
            runningBalance = if (tx.type == TransactionType.UDHAAR.id) {
                runningBalance + tx.amount
            } else {
                runningBalance - tx.amount
            }
            if (tx.balanceAfter != runningBalance) {
                txDao.updateTransaction(tx.copy(balanceAfter = runningBalance))
            }
        }
        customerDao.updateCustomer(
            customer.copy(
                currentBalance = runningBalance,
                updatedAt = now
            )
        )
    }

    suspend fun getCustomerTotalsSummary(customerId: Long): CustomerTotalsSummary {
        val customer = customerDao.getCustomerById(customerId)
        val activeTxs = txDao.getActiveCustomerTransactionsAsc(customerId)
        val opening = customer?.openingBalance ?: 0.0
        val udhaarSum = activeTxs.filter { it.type == TransactionType.UDHAAR.id }.sumOf { it.amount } +
            (if (opening > 0) opening else 0.0)
        val jamaSum = activeTxs.filter { it.type == TransactionType.JAMA.id }.sumOf { it.amount } +
            (if (opening < 0) -opening else 0.0)
        val remaining = customer?.currentBalance ?: (udhaarSum - jamaSum)
        return CustomerTotalsSummary(
            totalUdhaar = udhaarSum,
            totalJama = jamaSum,
            remainingBalance = remaining
        )
    }

    // Calculator History
    suspend fun addCalculatorHistory(
        moduleType: CalculatorModuleType,
        title: String,
        expressionSummary: String,
        resultText: String,
        resultValue: Double,
        productName: String = "",
        customerName: String = "",
        detailsJson: String = ""
    ): Long {
        return historyDao.insertHistory(
            CalculatorHistoryEntity(
                moduleType = moduleType.id,
                title = title,
                expressionSummary = expressionSummary,
                resultText = resultText,
                resultValue = resultValue,
                productName = productName.trim(),
                customerName = customerName.trim(),
                detailsJson = detailsJson,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCalculatorHistory(id: Long) {
        historyDao.deleteHistoryById(id)
    }

    // Custom Units
    suspend fun addCustomUnit(
        name: String,
        symbol: String,
        category: UnitCategory,
        factorToBase: Double
    ): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val unit = CustomUnitEntity(
            name = name.trim(),
            symbol = symbol.trim().uppercase(),
            category = category.id,
            factorToBase = factorToBase.coerceAtLeast(0.000001),
            isBuiltIn = false,
            createdAt = now
        )
        val id = unitDao.insertUnit(unit)
        auditDao.insertAuditLog(
            AuditLogEntity(
                entityType = "UNIT",
                entityId = id,
                action = "CREATE",
                newSnapshotJson = unitToJson(unit.copy(id = id)),
                summary = "Added custom unit ${unit.symbol} (${unit.name}) = ${unit.factorToBase} base [${unit.category}]",
                timestamp = now
            )
        )
        id
    }

    suspend fun updateCustomUnit(
        unit: CustomUnitEntity,
        name: String,
        symbol: String,
        category: UnitCategory,
        factorToBase: Double
    ) = db.withTransaction {
        if (unit.isBuiltIn) return@withTransaction
        val now = System.currentTimeMillis()
        val updated = unit.copy(
            name = name.trim(),
            symbol = symbol.trim().uppercase(),
            category = category.id,
            factorToBase = factorToBase.coerceAtLeast(0.000001)
        )
        unitDao.updateUnit(updated)
        auditDao.insertAuditLog(
            AuditLogEntity(
                entityType = "UNIT",
                entityId = unit.id,
                action = "UPDATE",
                previousSnapshotJson = unitToJson(unit),
                newSnapshotJson = unitToJson(updated),
                summary = "Updated custom unit ${updated.symbol} = ${updated.factorToBase} [${updated.category}]",
                timestamp = now
            )
        )
    }

    suspend fun deleteCustomUnit(unit: CustomUnitEntity) = db.withTransaction {
        if (unit.isBuiltIn) return@withTransaction
        unitDao.deleteCustomUnitById(unit.id)
        auditDao.insertAuditLog(
            AuditLogEntity(
                entityType = "UNIT",
                entityId = unit.id,
                action = "DELETE",
                previousSnapshotJson = unitToJson(unit),
                summary = "Deleted custom unit ${unit.symbol} (${unit.name})",
                timestamp = System.currentTimeMillis()
            )
        )
    }

    // SMS Logs & Dedupe
    suspend fun hasRecentDuplicateSms(dedupeKey: String, windowMillis: Long = 5 * 60 * 1000L): Boolean {
        if (dedupeKey.isBlank()) return false
        val since = System.currentTimeMillis() - windowMillis
        return smsDao.countRecentByDedupeKey(dedupeKey, since) > 0
    }

    suspend fun insertSmsLog(log: SmsLogEntity): Long = smsDao.insertSmsLog(log)

    suspend fun updateSmsDeliveryStatus(id: Long, status: SmsDeliveryStatus, errorMessage: String = "") {
        smsDao.updateDeliveryStatus(id, status.id, errorMessage)
    }

    // Scheduled Reminders
    suspend fun insertReminder(reminder: ScheduledReminderEntity): Long =
        reminderDao.insertReminder(reminder)

    suspend fun getReminderById(id: Long): ScheduledReminderEntity? =
        reminderDao.getReminderById(id)

    suspend fun updateReminderStatus(id: Long, status: ReminderStatus) {
        reminderDao.updateReminderStatus(id, status.id)
    }

    suspend fun deleteReminder(id: Long) {
        reminderDao.deleteReminderById(id)
    }

    suspend fun getCustomerById(id: Long): CustomerEntity? = customerDao.getCustomerById(id)

    // Backup snapshot helpers
    suspend fun getAllCustomersOnce() = customerDao.getAllCustomersOnce()
    suspend fun getAllTransactionsOnce() = txDao.getAllTransactionsOnce()
    suspend fun getAllAuditLogsOnce() = auditDao.getAllAuditLogsOnce()
    suspend fun getAllCalculatorHistoryOnce() = historyDao.getAllHistoryOnce()
    suspend fun getAllUnitsOnce() = unitDao.getAllUnitsOnce()
    suspend fun getAllSmsLogsOnce() = smsDao.getAllSmsLogsOnce()
    suspend fun getAllRemindersOnce() = reminderDao.getAllRemindersOnce()

    suspend fun replaceAllDataFromBackup(
        customers: List<CustomerEntity>,
        transactions: List<LedgerTransactionEntity>,
        auditLogs: List<AuditLogEntity>,
        calculatorHistory: List<CalculatorHistoryEntity>,
        customUnits: List<CustomUnitEntity>,
        smsLogs: List<SmsLogEntity>,
        reminders: List<ScheduledReminderEntity>
    ) = db.withTransaction {
        reminderDao.deleteAllReminders()
        smsDao.deleteAllSmsLogs()
        txDao.deleteAllTransactions()
        auditDao.deleteAllAuditLogs()
        historyDao.deleteAllHistory()
        customerDao.deleteAllCustomers()
        unitDao.deleteAllUnits()

        if (customUnits.isEmpty()) {
            unitDao.insertUnits(HisabDatabase.BUILT_IN_UNITS)
        } else {
            unitDao.insertUnits(customUnits)
        }
        if (customers.isNotEmpty()) customerDao.insertCustomers(customers)
        if (transactions.isNotEmpty()) txDao.insertTransactions(transactions)
        if (auditLogs.isNotEmpty()) auditDao.insertAuditLogs(auditLogs)
        if (calculatorHistory.isNotEmpty()) historyDao.insertAllHistory(calculatorHistory)
        if (smsLogs.isNotEmpty()) smsDao.insertSmsLogs(smsLogs)
        if (reminders.isNotEmpty()) reminderDao.insertReminders(reminders)

        auditDao.insertAuditLog(
            AuditLogEntity(
                entityType = "BACKUP",
                entityId = 0L,
                action = "RESTORE",
                summary = "Restored backup (${customers.size} customers, ${transactions.size} transactions)",
                timestamp = System.currentTimeMillis()
            )
        )
    }

    companion object {
        fun normalizePhone(raw: String): String {
            return raw.trim().replace(Regex("[\\s()-]"), "")
        }

        private fun customerToJson(c: CustomerEntity): String = JSONObject().apply {
            put("id", c.id)
            put("name", c.name)
            put("phone", c.phone)
            put("address", c.address)
            put("openingBalance", c.openingBalance)
            put("currentBalance", c.currentBalance)
            put("smsConsent", c.smsConsent)
            put("isArchived", c.isArchived)
        }.toString()

        private fun txToJson(t: LedgerTransactionEntity): String = JSONObject().apply {
            put("id", t.id)
            put("customerId", t.customerId)
            put("type", t.type)
            put("amount", t.amount)
            put("balanceAfter", t.balanceAfter)
            put("timestamp", t.timestamp)
            put("notes", t.notes)
            put("invoiceNumber", t.invoiceNumber)
            put("productName", t.productName)
            put("quantitySummary", t.quantitySummary)
            put("isDeleted", t.isDeleted)
        }.toString()

        private fun unitToJson(u: CustomUnitEntity): String = JSONObject().apply {
            put("id", u.id)
            put("name", u.name)
            put("symbol", u.symbol)
            put("category", u.category)
            put("factorToBase", u.factorToBase)
        }.toString()
    }
}
