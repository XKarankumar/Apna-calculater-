package com.example

import android.app.Application
import com.example.data.db.HisabDatabase
import com.example.data.export.ExportAndBackupManager
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.HisabRepository
import com.example.data.sms.ReminderAlarmReceiver
import com.example.data.sms.SmsDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CustomHisabApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: HisabDatabase by lazy { HisabDatabase.getInstance(this) }
    val repository: HisabRepository by lazy { HisabRepository(database) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val smsDispatcher: SmsDispatcher by lazy { SmsDispatcher(this, repository) }
    val exportAndBackupManager: ExportAndBackupManager by lazy {
        ExportAndBackupManager(this, repository, preferencesRepository)
    }

    override fun onCreate() {
        super.onCreate()
        ReminderAlarmReceiver.ensureChannel(this)
        appScope.launch {
            repository.ensureBuiltInUnits()
        }
    }
}
