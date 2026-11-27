package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers WHERE isArchived = 0 ORDER BY updatedAt DESC")
    fun observeActiveCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY id ASC")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id")
    fun observeCustomerById(id: Long): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteCustomerById(id: Long)

    @Query("DELETE FROM customers")
    suspend fun deleteAllCustomers()
}

@Dao
interface LedgerTransactionDao {
    @Query("SELECT * FROM ledger_transactions WHERE isDeleted = 0 ORDER BY timestamp DESC")
    fun observeAllActiveTransactions(): Flow<List<LedgerTransactionEntity>>

    @Query("SELECT * FROM ledger_transactions ORDER BY timestamp ASC, id ASC")
    suspend fun getAllTransactionsOnce(): List<LedgerTransactionEntity>

    @Query("SELECT * FROM ledger_transactions WHERE customerId = :customerId AND isDeleted = 0 ORDER BY timestamp DESC, id DESC")
    fun observeActiveCustomerTransactions(customerId: Long): Flow<List<LedgerTransactionEntity>>

    @Query("SELECT * FROM ledger_transactions WHERE customerId = :customerId AND isDeleted = 0 ORDER BY timestamp ASC, id ASC")
    suspend fun getActiveCustomerTransactionsAsc(customerId: Long): List<LedgerTransactionEntity>

    @Query("SELECT * FROM ledger_transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): LedgerTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: LedgerTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(txs: List<LedgerTransactionEntity>)

    @Update
    suspend fun updateTransaction(tx: LedgerTransactionEntity)

    @Query("DELETE FROM ledger_transactions")
    suspend fun deleteAllTransactions()
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC, id DESC")
    fun observeAllAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs WHERE customerId = :customerId ORDER BY timestamp DESC, id DESC")
    fun observeCustomerAuditLogs(customerId: Long): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY timestamp ASC, id ASC")
    suspend fun getAllAuditLogsOnce(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(logs: List<AuditLogEntity>)

    @Query("DELETE FROM audit_logs")
    suspend fun deleteAllAuditLogs()
}

@Dao
interface CalculatorHistoryDao {
    @Query("SELECT * FROM calculator_history ORDER BY timestamp DESC, id DESC")
    fun observeAllHistory(): Flow<List<CalculatorHistoryEntity>>

    @Query("SELECT * FROM calculator_history WHERE moduleType = :moduleType ORDER BY timestamp DESC, id DESC")
    fun observeHistoryByModule(moduleType: String): Flow<List<CalculatorHistoryEntity>>

    @Query("SELECT * FROM calculator_history ORDER BY timestamp ASC, id ASC")
    suspend fun getAllHistoryOnce(): List<CalculatorHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: CalculatorHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllHistory(entries: List<CalculatorHistoryEntity>)

    @Query("DELETE FROM calculator_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM calculator_history")
    suspend fun deleteAllHistory()
}

@Dao
interface CustomUnitDao {
    @Query("SELECT * FROM custom_units ORDER BY isBuiltIn DESC, category ASC, factorToBase ASC")
    fun observeAllUnits(): Flow<List<CustomUnitEntity>>

    @Query("SELECT * FROM custom_units ORDER BY isBuiltIn DESC, category ASC, factorToBase ASC")
    suspend fun getAllUnitsOnce(): List<CustomUnitEntity>

    @Query("SELECT * FROM custom_units WHERE id = :id")
    suspend fun getUnitById(id: Long): CustomUnitEntity?

    @Query("SELECT COUNT(*) FROM custom_units")
    suspend fun getUnitCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnit(unit: CustomUnitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnits(units: List<CustomUnitEntity>)

    @Update
    suspend fun updateUnit(unit: CustomUnitEntity)

    @Query("DELETE FROM custom_units WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomUnitById(id: Long)

    @Query("DELETE FROM custom_units")
    suspend fun deleteAllUnits()
}

@Dao
interface SmsLogDao {
    @Query("SELECT * FROM sms_logs ORDER BY timestamp DESC, id DESC")
    fun observeAllSmsLogs(): Flow<List<SmsLogEntity>>

    @Query("SELECT * FROM sms_logs WHERE customerId = :customerId ORDER BY timestamp DESC, id DESC")
    fun observeCustomerSmsLogs(customerId: Long): Flow<List<SmsLogEntity>>

    @Query("SELECT * FROM sms_logs ORDER BY timestamp ASC, id ASC")
    suspend fun getAllSmsLogsOnce(): List<SmsLogEntity>

    @Query("SELECT * FROM sms_logs WHERE id = :id")
    suspend fun getSmsLogById(id: Long): SmsLogEntity?

    @Query("SELECT COUNT(*) FROM sms_logs WHERE dedupeKey = :dedupeKey AND timestamp >= :sinceTimestamp AND deliveryStatus != 'FAILED' AND deliveryStatus != 'CANCELLED_DUPLICATE'")
    suspend fun countRecentByDedupeKey(dedupeKey: String, sinceTimestamp: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSmsLog(log: SmsLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSmsLogs(logs: List<SmsLogEntity>)

    @Query("UPDATE sms_logs SET deliveryStatus = :status, errorMessage = :errorMessage WHERE id = :id")
    suspend fun updateDeliveryStatus(id: Long, status: String, errorMessage: String = "")

    @Query("DELETE FROM sms_logs")
    suspend fun deleteAllSmsLogs()
}

@Dao
interface ScheduledReminderDao {
    @Query("SELECT * FROM scheduled_reminders ORDER BY scheduledAt ASC")
    fun observeAllReminders(): Flow<List<ScheduledReminderEntity>>

    @Query("SELECT * FROM scheduled_reminders WHERE customerId = :customerId ORDER BY scheduledAt ASC")
    fun observeCustomerReminders(customerId: Long): Flow<List<ScheduledReminderEntity>>

    @Query("SELECT * FROM scheduled_reminders ORDER BY id ASC")
    suspend fun getAllRemindersOnce(): List<ScheduledReminderEntity>

    @Query("SELECT * FROM scheduled_reminders WHERE id = :id")
    suspend fun getReminderById(id: Long): ScheduledReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ScheduledReminderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(reminders: List<ScheduledReminderEntity>)

    @Query("UPDATE scheduled_reminders SET status = :status WHERE id = :id")
    suspend fun updateReminderStatus(id: Long, status: String)

    @Query("DELETE FROM scheduled_reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long)

    @Query("DELETE FROM scheduled_reminders")
    suspend fun deleteAllReminders()
}
