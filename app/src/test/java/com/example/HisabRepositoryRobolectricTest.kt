package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.CalculatorModuleType
import com.example.data.db.HisabDatabase
import com.example.data.db.SmsEventType
import com.example.data.db.TransactionType
import com.example.data.db.UnitCategory
import com.example.data.export.ExportAndBackupManager
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.HisabRepository
import com.example.data.sms.SmsDispatchResult
import com.example.data.sms.SmsDispatcher
import com.example.data.sms.SmsTemplateBuilder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HisabRepositoryRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: HisabDatabase
    private lateinit var repo: HisabRepository
    private lateinit var prefsRepo: UserPreferencesRepository
    private lateinit var exportManager: ExportAndBackupManager

    @Before
    fun setup() = runTest {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HisabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        HisabDatabase.ensureBuiltInUnits(db)
        repo = HisabRepository(db)
        prefsRepo = UserPreferencesRepository(context)
        exportManager = ExportAndBackupManager(context, repo, prefsRepo)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `customer creation, udhaar jama, edit, and soft delete preserve audit log and exact balances`() = runTest {
        val cid = repo.addCustomer("Rahul Sharma", "9876543210", "Main Market", 200.0, smsConsent = true)
        val tx1 = repo.addTransaction(cid, TransactionType.UDHAAR, 1000.0, notes = "Rice bag")
        val tx2 = repo.addTransaction(cid, TransactionType.JAMA, 500.0, notes = "Cash paid")

        var customer = repo.getCustomerById(cid)!!
        // 200 opening + 1000 udhaar - 500 jama = 700
        assertEquals(700.0, customer.currentBalance, 1e-6)

        // Edit tx1 from 1000 -> 1200
        repo.updateTransaction(tx1, TransactionType.UDHAAR, 1200.0, "Rice bag revised", "INV-01", timestamp = System.currentTimeMillis())
        customer = repo.getCustomerById(cid)!!
        assertEquals(900.0, customer.currentBalance, 1e-6)

        // Soft delete tx2 (500 jama) -> balance becomes 1400, audit log still records deletion
        repo.softDeleteTransaction(tx2)
        customer = repo.getCustomerById(cid)!!
        assertEquals(1400.0, customer.currentBalance, 1e-6)

        val activeTxs = repo.observeCustomerTransactions(cid).first()
        assertEquals(1, activeTxs.size)

        val audits = repo.observeCustomerAuditLogs(cid).first()
        assertTrue(audits.any { it.action == "UPDATE" && it.previousSnapshotJson.contains("1000") })
        assertTrue(audits.any { it.action == "DELETE" && it.previousSnapshotJson.contains("500") })
    }

    @Test
    fun `custom units can be created, updated, and deleted while built-in units stay protected`() = runTest {
        val initialUnits = repo.allUnits.first()
        assertEquals(7, initialUnits.size)

        val bagId = repo.addCustomUnit("Bori", "BAG", UnitCategory.MASS, 50.0)
        var allUnits = repo.allUnits.first()
        assertEquals(8, allUnits.size)

        val bagUnit = allUnits.first { it.id == bagId }
        repo.updateCustomUnit(bagUnit, "Bori Big", "BBAG", UnitCategory.MASS, 60.0)
        val updated = repo.allUnits.first().first { it.id == bagId }
        assertEquals("BBAG", updated.symbol)
        assertEquals(60.0, updated.factorToBase, 1e-6)

        // Built-in KG cannot be deleted
        val kg = allUnits.first { it.symbol == "KG" }
        repo.deleteCustomUnit(kg)
        assertTrue(repo.allUnits.first().any { it.symbol == "KG" })

        // Custom unit can be deleted
        repo.deleteCustomUnit(updated)
        assertFalse(repo.allUnits.first().any { it.id == bagId })
    }

    @Test
    fun `sms template formatting, duplicate prevention, and permission fallback work accurately`() = runTest {
        val msg = SmsTemplateBuilder.buildMessage(
            customerName = "Rahul",
            eventType = SmsEventType.BALANCE_UPDATE,
            transactionAmount = 0.0,
            totalUdhaar = 1000.0,
            totalJama = 500.0,
            remainingBalance = 500.0,
            businessSignature = "CUSTOM HISAB"
        )
        assertTrue(msg.contains("Namaste Rahul Ji,"))
        assertTrue(msg.contains("Udhaar: ₹1,000"))
        assertTrue(msg.contains("Jama: ₹500"))
        assertTrue(msg.contains("Baaki: ₹500"))
        assertTrue(msg.contains("Thank you – CUSTOM HISAB"))

        val cid = repo.addCustomer("Rahul", "9876543210", "", 500.0, smsConsent = true)
        val dispatcher = SmsDispatcher(context, repo)

        // Without SEND_SMS permission, direct dispatch returns NeedsPermissionOrFallback
        val withoutPerm = dispatcher.dispatchDirectSms(
            customerId = cid,
            customerName = "Rahul",
            phoneNumber = "9876543210",
            eventType = SmsEventType.REMINDER,
            messageBody = msg,
            dedupeKey = "KEY_1"
        )
        assertTrue(withoutPerm is SmsDispatchResult.NeedsPermissionOrFallback)

        // Fallback opens ACTION_SENDTO and logs OPENED_SMS_APP
        val fallback = dispatcher.openSmsAppFallback(
            customerId = cid,
            customerName = "Rahul",
            phoneNumber = "9876543210",
            eventType = SmsEventType.REMINDER,
            messageBody = msg,
            dedupeKey = "KEY_FALLBACK"
        )
        assertTrue(fallback is SmsDispatchResult.OpenedSmsAppFallback)

        // Grant SEND_SMS and verify direct send + duplicate prevention via gateway
        val shadowApp = Shadows.shadowOf(context as Application)
        shadowApp.grantPermissions(Manifest.permission.SEND_SMS)
        assertTrue(dispatcher.hasSendSmsPermission())

        var sentCount = 0
        val testGateway = object : com.example.data.sms.SmsSenderGateway {
            override fun divideMessage(text: String) = arrayListOf(text)
            override fun sendTextMessage(
                destinationAddress: String,
                text: String,
                sentIntent: android.app.PendingIntent,
                deliveryIntent: android.app.PendingIntent
            ) {
                sentCount++
            }
            override fun sendMultipartTextMessage(
                destinationAddress: String,
                parts: ArrayList<String>,
                sentIntents: ArrayList<android.app.PendingIntent>,
                deliveryIntents: ArrayList<android.app.PendingIntent>
            ) {
                sentCount++
            }
        }
        val testDispatcher = SmsDispatcher(context, repo, testGateway)

        val firstSend = testDispatcher.dispatchDirectSms(cid, "Rahul", "9876543210", SmsEventType.REMINDER, msg, "DEDUPE_1")
        assertTrue("Unexpected firstSend: $firstSend", firstSend is SmsDispatchResult.DispatchedDirectly)
        assertEquals(1, sentCount)

        val duplicateSend = testDispatcher.dispatchDirectSms(cid, "Rahul", "9876543210", SmsEventType.REMINDER, msg, "DEDUPE_1")
        assertTrue("Unexpected duplicateSend: $duplicateSend", duplicateSend is SmsDispatchResult.SkippedDuplicate)
        assertEquals(1, sentCount)
    }

    @Test
    fun `backup json export and restore preserves customers, transactions, and calculator history`() = runTest {
        val cid = repo.addCustomer("Amit Traders", "9988776655", "Delhi", 0.0, true)
        repo.addTransaction(cid, TransactionType.UDHAAR, 2500.0, notes = "Wheat 50 KG")
        repo.addCalculatorHistory(CalculatorModuleType.KG_PRICE, "KG Price", "50 KG × ₹50", "₹2,500.00", 2500.0, "Wheat", "Amit Traders")

        val json = exportManager.createBackupJsonString()
        assertTrue(json.contains("Amit Traders"))
        assertTrue(json.contains("Wheat 50 KG"))

        // Clear DB and restore from JSON
        repo.replaceAllDataFromBackup(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        assertEquals(0, repo.activeCustomers.first().size)

        val summary = exportManager.restoreFromBackupJson(json)
        assertEquals(1, summary.customersCount)
        assertEquals(1, summary.transactionsCount)
        assertEquals(1, summary.calculatorHistoryCount)

        val restoredCustomers = repo.activeCustomers.first()
        assertEquals("Amit Traders", restoredCustomers.first().name)
        assertEquals(2500.0, restoredCustomers.first().currentBalance, 1e-6)
    }

    @Test
    fun `file backed room database persists across database close and reopen`() = runTest {
        val dbName = "test_persist_hisab.db"
        context.deleteDatabase(dbName)

        val db1 = Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val r1 = HisabRepository(db1)
        val cid = r1.addCustomer("Suresh", "9123456789", "", 100.0, true)
        r1.addTransaction(cid, TransactionType.UDHAAR, 400.0)
        db1.close()

        val db2 = Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val r2 = HisabRepository(db2)
        val loaded = r2.getCustomerById(cid)!!
        assertEquals("Suresh", loaded.name)
        assertEquals(500.0, loaded.currentBalance, 1e-6)
        db2.close()
        context.deleteDatabase(dbName)
    }
}
