package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.CustomHisabApp
import com.example.data.calculator.CalculatorEngine
import com.example.data.db.AuditLogEntity
import com.example.data.db.CalculatorHistoryEntity
import com.example.data.db.CalculatorModuleType
import com.example.data.db.CustomUnitEntity
import com.example.data.db.CustomerEntity
import com.example.data.db.LedgerTransactionEntity
import com.example.data.db.ScheduledReminderEntity
import com.example.data.db.SmsEventType
import com.example.data.db.SmsLogEntity
import com.example.data.db.SmsSendMode
import com.example.data.db.TransactionType
import com.example.data.db.UnitCategory
import com.example.data.export.ExportAndBackupManager
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.UserPreferences
import com.example.data.sms.SmsDispatchResult
import com.example.data.sms.SmsTemplateBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

data class DashboardSummary(
    val totalUdhaar: Double = 0.0,
    val totalJama: Double = 0.0,
    val remainingBalance: Double = 0.0,
    val totalCustomers: Int = 0,
    val todaysTransactionsCount: Int = 0,
    val todaysUdhaar: Double = 0.0,
    val todaysJama: Double = 0.0,
    val monthlyUdhaar: Double = 0.0,
    val monthlyJama: Double = 0.0,
    val monthlyTransactionsCount: Int = 0
)

data class SmsPreviewRequest(
    val customer: CustomerEntity,
    val eventType: SmsEventType,
    val messageBody: String,
    val dedupeKey: String
)

class CustomHisabViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CustomHisabApp
    private val repo = app.repository
    private val prefsRepo = app.preferencesRepository
    private val smsDispatcher = app.smsDispatcher
    private val exportManager = app.exportAndBackupManager

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val customers: StateFlow<List<CustomerEntity>> = repo.activeCustomers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<LedgerTransactionEntity>> = repo.allActiveTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repo.allAuditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calculatorHistory: StateFlow<List<CalculatorHistoryEntity>> = repo.allCalculatorHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val units: StateFlow<List<CustomUnitEntity>> = repo.allUnits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val smsLogs: StateFlow<List<SmsLogEntity>> = repo.allSmsLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ScheduledReminderEntity>> = repo.allReminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardSummary: StateFlow<DashboardSummary> = combine(customers, transactions) { custList, txList ->
        val startOfDay = startOfTodayMillis()
        val startOfMonth = startOfMonthMillis()

        val activeCustomerIds = custList.map { it.id }.toHashSet()
        val activeTxs = txList.filter { it.customerId in activeCustomerIds }

        val openingPositive = custList.filter { it.openingBalance > 0 }.sumOf { it.openingBalance }
        val openingNegative = custList.filter { it.openingBalance < 0 }.sumOf { -it.openingBalance }

        val txUdhaar = activeTxs.filter { it.type == TransactionType.UDHAAR.id }.sumOf { it.amount }
        val txJama = activeTxs.filter { it.type == TransactionType.JAMA.id }.sumOf { it.amount }

        val totalUdhaar = openingPositive + txUdhaar
        val totalJama = openingNegative + txJama
        val remaining = custList.sumOf { it.currentBalance }

        val todaysTxs = activeTxs.filter { it.timestamp >= startOfDay }
        val monthlyTxs = activeTxs.filter { it.timestamp >= startOfMonth }

        DashboardSummary(
            totalUdhaar = totalUdhaar,
            totalJama = totalJama,
            remainingBalance = remaining,
            totalCustomers = custList.size,
            todaysTransactionsCount = todaysTxs.size,
            todaysUdhaar = todaysTxs.filter { it.type == TransactionType.UDHAAR.id }.sumOf { it.amount },
            todaysJama = todaysTxs.filter { it.type == TransactionType.JAMA.id }.sumOf { it.amount },
            monthlyUdhaar = monthlyTxs.filter { it.type == TransactionType.UDHAAR.id }.sumOf { it.amount },
            monthlyJama = monthlyTxs.filter { it.type == TransactionType.JAMA.id }.sumOf { it.amount },
            monthlyTransactionsCount = monthlyTxs.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _smsPreviewRequest = MutableStateFlow<SmsPreviewRequest?>(null)
    val smsPreviewRequest: StateFlow<SmsPreviewRequest?> = _smsPreviewRequest.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var pinCheckedOnLaunch = false

    init {
        viewModelScope.launch {
            repo.ensureBuiltInUnits()
            val prefs = prefsRepo.preferencesFlow.first()
            if (!pinCheckedOnLaunch) {
                pinCheckedOnLaunch = true
                if (prefs.pinEnabled && prefs.pinHash.isNotBlank()) {
                    _isLocked.value = true
                }
            }
        }
    }

    fun unlockWithPin(enteredPin: String): Boolean {
        val storedHash = preferences.value.pinHash
        val ok = prefsRepo.verifyPin(enteredPin, storedHash)
        if (ok) {
            _isLocked.value = false
        }
        return ok
    }

    fun lockNow() {
        if (preferences.value.pinEnabled && preferences.value.pinHash.isNotBlank()) {
            _isLocked.value = true
        }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            prefsRepo.setPin(pin)
            emitMessage("App Lock PIN enabled")
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            prefsRepo.disablePin()
            _isLocked.value = false
            emitMessage("App Lock PIN disabled")
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (preferences.value.language == AppLanguage.ENGLISH) {
                AppLanguage.HINDI
            } else {
                AppLanguage.ENGLISH
            }
            prefsRepo.setLanguage(next)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
        }
    }

    fun updateProfile(ownerName: String, businessName: String) {
        viewModelScope.launch {
            prefsRepo.updateProfile(ownerName, businessName)
            emitMessage("Profile saved")
        }
    }

    fun updateSmsSettings(
        autoSmsEnabled: Boolean,
        sendMode: SmsSendMode,
        onNewUdhaar: Boolean,
        onPaymentReceived: Boolean,
        onBalanceUpdate: Boolean,
        signature: String
    ) {
        viewModelScope.launch {
            prefsRepo.updateSmsSettings(
                autoSmsEnabled = autoSmsEnabled,
                sendMode = sendMode,
                onNewUdhaar = onNewUdhaar,
                onPaymentReceived = onPaymentReceived,
                onBalanceUpdate = onBalanceUpdate,
                signature = signature
            )
            emitMessage("SMS settings updated")
        }
    }

    // ==================== CUSTOMER & LEDGER ACTIONS ====================

    fun addCustomer(
        name: String,
        phone: String,
        address: String,
        openingBalance: Double,
        smsConsent: Boolean
    ) {
        viewModelScope.launch {
            if (name.isBlank() || phone.trim().length < 7) {
                emitMessage("Enter valid customer name and mobile number")
                return@launch
            }
            repo.addCustomer(name, phone, address, openingBalance, smsConsent)
            emitMessage("Customer $name added")
        }
    }

    fun updateCustomer(
        customerId: Long,
        name: String,
        phone: String,
        address: String,
        openingBalance: Double,
        smsConsent: Boolean
    ) {
        viewModelScope.launch {
            if (name.isBlank() || phone.trim().length < 7) {
                emitMessage("Enter valid customer name and mobile number")
                return@launch
            }
            repo.updateCustomer(customerId, name, phone, address, openingBalance, smsConsent)
            emitMessage("Customer updated")
        }
    }

    fun updateCustomerSmsConsent(customerId: Long, consent: Boolean) {
        viewModelScope.launch {
            repo.updateCustomerSmsConsent(customerId, consent)
        }
    }

    fun archiveCustomer(customerId: Long) {
        viewModelScope.launch {
            repo.archiveCustomer(customerId)
            emitMessage("Customer archived (Audit log preserved)")
        }
    }

    fun addLedgerTransaction(
        customerId: Long,
        type: TransactionType,
        amount: Double,
        notes: String = "",
        invoiceNumber: String = "",
        productName: String = "",
        quantitySummary: String = "",
        timestamp: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            if (amount <= 0.0) {
                emitMessage("Enter amount greater than ₹0")
                return@launch
            }
            val txId = repo.addTransaction(
                customerId = customerId,
                type = type,
                amount = amount,
                notes = notes,
                invoiceNumber = invoiceNumber,
                productName = productName,
                quantitySummary = quantitySummary,
                timestamp = timestamp
            )
            emitMessage("${type.id} ${CalculatorEngine.formatInr(amount)} saved")
            handleAutomaticSmsAfterTransaction(customerId, txId, type, amount, notes)
        }
    }

    fun updateLedgerTransaction(
        transactionId: Long,
        type: TransactionType,
        amount: Double,
        notes: String,
        invoiceNumber: String,
        productName: String = "",
        quantitySummary: String = "",
        timestamp: Long
    ) {
        viewModelScope.launch {
            if (amount <= 0.0) {
                emitMessage("Enter amount greater than ₹0")
                return@launch
            }
            repo.updateTransaction(
                transactionId = transactionId,
                type = type,
                amount = amount,
                notes = notes,
                invoiceNumber = invoiceNumber,
                productName = productName,
                quantitySummary = quantitySummary,
                timestamp = timestamp
            )
            emitMessage("Transaction updated (Audit log saved)")
        }
    }

    fun deleteLedgerTransaction(transactionId: Long) {
        viewModelScope.launch {
            repo.softDeleteTransaction(transactionId)
            emitMessage("Transaction deleted (Audit log preserved)")
        }
    }

    private suspend fun handleAutomaticSmsAfterTransaction(
        customerId: Long,
        txId: Long,
        type: TransactionType,
        amount: Double,
        notes: String
    ) {
        val prefs = preferences.value
        if (!prefs.autoSmsEnabled) return
        val customer = repo.getCustomerById(customerId) ?: return
        if (!customer.smsConsent) return

        val eventType = if (type == TransactionType.UDHAAR) {
            if (!prefs.smsOnNewUdhaar) return
            SmsEventType.NEW_UDHAAR
        } else {
            if (!prefs.smsOnPaymentReceived) return
            SmsEventType.PAYMENT_RECEIVED
        }

        val totals = repo.getCustomerTotalsSummary(customerId)
        val messageBody = SmsTemplateBuilder.buildMessage(
            customerName = customer.name,
            eventType = eventType,
            transactionAmount = amount,
            totalUdhaar = totals.totalUdhaar,
            totalJama = totals.totalJama,
            remainingBalance = totals.remainingBalance,
            businessSignature = prefs.smsSignature,
            notes = notes
        )
        val dedupeKey = "TX_${txId}_${eventType.id}"

        if (prefs.smsSendMode == SmsSendMode.DIRECT_SMS && smsDispatcher.hasSendSmsPermission()) {
            when (val res = smsDispatcher.dispatchDirectSms(
                customerId = customer.id,
                customerName = customer.name,
                phoneNumber = customer.phone,
                eventType = eventType,
                messageBody = messageBody,
                dedupeKey = dedupeKey
            )) {
                is SmsDispatchResult.DispatchedDirectly -> emitMessage("SMS alert queued for ${customer.name}")
                is SmsDispatchResult.SkippedDuplicate -> emitMessage("Duplicate SMS prevented")
                is SmsDispatchResult.NeedsPermissionOrFallback,
                is SmsDispatchResult.Failed -> {
                    _smsPreviewRequest.value = SmsPreviewRequest(customer, eventType, messageBody, dedupeKey)
                }
                else -> Unit
            }
        } else {
            _smsPreviewRequest.value = SmsPreviewRequest(customer, eventType, messageBody, dedupeKey)
        }
    }

    // ==================== SMS & REMINDERS ====================

    fun openSmsPreviewForCustomer(
        customer: CustomerEntity,
        eventType: SmsEventType = SmsEventType.REMINDER,
        customText: String = ""
    ) {
        viewModelScope.launch {
            val prefs = preferences.value
            val totals = repo.getCustomerTotalsSummary(customer.id)
            val msg = SmsTemplateBuilder.buildMessage(
                customerName = customer.name,
                eventType = eventType,
                transactionAmount = 0.0,
                totalUdhaar = totals.totalUdhaar,
                totalJama = totals.totalJama,
                remainingBalance = totals.remainingBalance,
                businessSignature = prefs.smsSignature,
                customMessage = customText
            )
            _smsPreviewRequest.value = SmsPreviewRequest(
                customer = customer,
                eventType = eventType,
                messageBody = msg,
                dedupeKey = "MANUAL_${customer.id}_${eventType.id}_${System.currentTimeMillis() / 60000L}"
            )
        }
    }

    fun dismissSmsPreview() {
        _smsPreviewRequest.value = null
    }

    fun sendSmsViaDirect(request: SmsPreviewRequest, editedBody: String) {
        viewModelScope.launch {
            if (!request.customer.smsConsent) {
                emitMessage("Customer SMS consent is turned off")
                return@launch
            }
            val result = smsDispatcher.dispatchDirectSms(
                customerId = request.customer.id,
                customerName = request.customer.name,
                phoneNumber = request.customer.phone,
                eventType = request.eventType,
                messageBody = editedBody,
                dedupeKey = request.dedupeKey
            )
            when (result) {
                is SmsDispatchResult.DispatchedDirectly -> {
                    _smsPreviewRequest.value = null
                    emitMessage("Direct SMS dispatched")
                }
                is SmsDispatchResult.SkippedDuplicate -> {
                    _smsPreviewRequest.value = null
                    emitMessage(result.reason)
                }
                is SmsDispatchResult.NeedsPermissionOrFallback -> emitMessage(result.reason)
                is SmsDispatchResult.Failed -> emitMessage(result.reason)
                else -> Unit
            }
        }
    }

    fun sendSmsViaMessagesApp(request: SmsPreviewRequest, editedBody: String) {
        viewModelScope.launch {
            val result = smsDispatcher.openSmsAppFallback(
                customerId = request.customer.id,
                customerName = request.customer.name,
                phoneNumber = request.customer.phone,
                eventType = request.eventType,
                messageBody = editedBody,
                dedupeKey = request.dedupeKey
            )
            _smsPreviewRequest.value = null
            when (result) {
                is SmsDispatchResult.OpenedSmsAppFallback -> emitMessage("Opened Messages app")
                is SmsDispatchResult.Failed -> emitMessage(result.reason)
                else -> Unit
            }
        }
    }

    fun hasSendSmsPermission(): Boolean = smsDispatcher.hasSendSmsPermission()

    fun schedulePaymentReminder(customer: CustomerEntity, delayMinutes: Long, customNote: String = "") {
        viewModelScope.launch {
            val prefs = preferences.value
            val totals = repo.getCustomerTotalsSummary(customer.id)
            val body = SmsTemplateBuilder.buildMessage(
                customerName = customer.name,
                eventType = SmsEventType.REMINDER,
                transactionAmount = 0.0,
                totalUdhaar = totals.totalUdhaar,
                totalJama = totals.totalJama,
                remainingBalance = totals.remainingBalance,
                businessSignature = prefs.smsSignature,
                notes = customNote
            )
            val triggerAt = System.currentTimeMillis() + (delayMinutes.coerceAtLeast(1L) * 60_000L)
            smsDispatcher.scheduleReminder(
                customerId = customer.id,
                customerName = customer.name,
                phoneNumber = customer.phone,
                scheduledAtMillis = triggerAt,
                messageBody = body
            )
            emitMessage("Reminder scheduled for ${customer.name}")
        }
    }

    fun cancelReminder(reminderId: Long) {
        viewModelScope.launch {
            smsDispatcher.cancelReminder(reminderId)
            emitMessage("Reminder cancelled")
        }
    }

    // ==================== CALCULATOR HISTORY & UNITS ====================

    fun saveCalculatorHistory(
        moduleType: CalculatorModuleType,
        title: String,
        expressionSummary: String,
        resultText: String,
        resultValue: Double,
        productName: String = "",
        customerName: String = "",
        detailsJson: String = ""
    ) {
        viewModelScope.launch {
            repo.addCalculatorHistory(
                moduleType = moduleType,
                title = title,
                expressionSummary = expressionSummary,
                resultText = resultText,
                resultValue = resultValue,
                productName = productName,
                customerName = customerName,
                detailsJson = detailsJson
            )
            emitMessage("Calculation saved to history")
        }
    }

    fun deleteCalculatorHistory(id: Long) {
        viewModelScope.launch {
            repo.deleteCalculatorHistory(id)
            emitMessage("History entry deleted")
        }
    }

    fun addCustomUnit(name: String, symbol: String, category: UnitCategory, factorToBase: Double) {
        viewModelScope.launch {
            if (name.isBlank() || symbol.isBlank() || factorToBase <= 0.0) {
                emitMessage("Enter valid unit name, symbol, and factor > 0")
                return@launch
            }
            repo.addCustomUnit(name, symbol, category, factorToBase)
            emitMessage("Custom unit $symbol added")
        }
    }

    fun updateCustomUnit(unit: CustomUnitEntity, name: String, symbol: String, category: UnitCategory, factorToBase: Double) {
        viewModelScope.launch {
            if (name.isBlank() || symbol.isBlank() || factorToBase <= 0.0) {
                emitMessage("Enter valid unit name, symbol, and factor > 0")
                return@launch
            }
            repo.updateCustomUnit(unit, name, symbol, category, factorToBase)
            emitMessage("Custom unit $symbol updated")
        }
    }

    fun deleteCustomUnit(unit: CustomUnitEntity) {
        viewModelScope.launch {
            repo.deleteCustomUnit(unit)
            emitMessage("Custom unit ${unit.symbol} deleted")
        }
    }

    // ==================== EXPORTS & BACKUP ====================

    fun exportAndShareStatement(
        format: ExportFormat,
        title: String,
        subtitle: String,
        filteredTransactions: List<LedgerTransactionEntity>
    ) {
        viewModelScope.launch {
            val prefs = preferences.value
            val custMap = customers.value.associateBy { it.id }
            val resultFile: File = withContext(Dispatchers.IO) {
                when (format) {
                    ExportFormat.PDF -> exportManager.generateLedgerPdfFile(
                        title = title,
                        subtitle = subtitle,
                        customersById = custMap,
                        transactions = filteredTransactions,
                        businessName = prefs.businessName,
                        ownerName = prefs.ownerName
                    )
                    ExportFormat.CSV -> exportManager.generateLedgerCsvFile(custMap, filteredTransactions)
                    ExportFormat.EXCEL -> exportManager.generateLedgerXlsxFile(custMap, filteredTransactions)
                }
            }
            val mime = when (format) {
                ExportFormat.PDF -> "application/pdf"
                ExportFormat.CSV -> "text/csv"
                ExportFormat.EXCEL -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            }
            exportManager.shareFile(resultFile, mime, "Share $title (${format.name})")
        }
    }

    fun shareCustomerSummaryText(customer: CustomerEntity) {
        viewModelScope.launch {
            val totals = repo.getCustomerTotalsSummary(customer.id)
            val msg = SmsTemplateBuilder.buildMessage(
                customerName = customer.name,
                eventType = SmsEventType.BALANCE_UPDATE,
                transactionAmount = 0.0,
                totalUdhaar = totals.totalUdhaar,
                totalJama = totals.totalJama,
                remainingBalance = totals.remainingBalance,
                businessSignature = preferences.value.smsSignature
            )
            exportManager.shareText(msg, "Share Statement")
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) { exportManager.createBackupJsonString() }
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                emitMessage("Backup exported successfully")
            } catch (e: Exception) {
                emitMessage("Backup export failed: ${e.message}")
            }
        }
    }

    fun shareBackupJsonFile() {
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) { exportManager.generateBackupJsonFile() }
                exportManager.shareFile(file, "application/json", "Share Custom Hisab Backup")
            } catch (e: Exception) {
                emitMessage("Backup share failed: ${e.message}")
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("Cannot read selected file")
                }
                val summary = withContext(Dispatchers.IO) {
                    exportManager.restoreFromBackupJson(json)
                }
                emitMessage("Restored ${summary.customersCount} customers & ${summary.transactionsCount} entries")
            } catch (e: Exception) {
                emitMessage("Restore failed: ${e.message}")
            }
        }
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    fun observeCustomer(customerId: Long) = repo.observeCustomer(customerId)
    fun observeCustomerTransactions(customerId: Long) = repo.observeCustomerTransactions(customerId)
    fun observeCustomerAuditLogs(customerId: Long) = repo.observeCustomerAuditLogs(customerId)
    fun observeCustomerSmsLogs(customerId: Long) = repo.observeCustomerSmsLogs(customerId)

    enum class ExportFormat { PDF, CSV, EXCEL }

    private fun startOfTodayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun startOfMonthMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
