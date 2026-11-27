package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.db.SmsSendMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.hisabDataStore: DataStore<Preferences> by preferencesDataStore(name = "custom_hisab_prefs")

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    HINDI("hi");

    companion object {
        fun fromCode(code: String): AppLanguage = if (code == HINDI.code) HINDI else ENGLISH
    }
}

data class UserPreferences(
    val ownerName: String = "Hardik Kumar",
    val businessName: String = "CUSTOM HISAB",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val autoSmsEnabled: Boolean = false,
    val smsSendMode: SmsSendMode = SmsSendMode.INTENT_FALLBACK,
    val smsOnNewUdhaar: Boolean = true,
    val smsOnPaymentReceived: Boolean = true,
    val smsOnBalanceUpdate: Boolean = false,
    val smsSignature: String = "CUSTOM HISAB",
    val pinEnabled: Boolean = false,
    val pinHash: String = ""
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val BUSINESS_NAME = stringPreferencesKey("business_name")
        val LANGUAGE = stringPreferencesKey("language")
        val AUTO_SMS_ENABLED = booleanPreferencesKey("auto_sms_enabled")
        val SMS_SEND_MODE = stringPreferencesKey("sms_send_mode")
        val SMS_ON_NEW_UDHAAR = booleanPreferencesKey("sms_on_new_udhaar")
        val SMS_ON_PAYMENT_RECEIVED = booleanPreferencesKey("sms_on_payment_received")
        val SMS_ON_BALANCE_UPDATE = booleanPreferencesKey("sms_on_balance_update")
        val SMS_SIGNATURE = stringPreferencesKey("sms_signature")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
    }

    val preferencesFlow: Flow<UserPreferences> = context.hisabDataStore.data.map { prefs ->
        UserPreferences(
            ownerName = prefs[Keys.OWNER_NAME] ?: "Hardik Kumar",
            businessName = prefs[Keys.BUSINESS_NAME] ?: "CUSTOM HISAB",
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.code),
            autoSmsEnabled = prefs[Keys.AUTO_SMS_ENABLED] ?: false,
            smsSendMode = SmsSendMode.fromId(prefs[Keys.SMS_SEND_MODE] ?: SmsSendMode.INTENT_FALLBACK.id),
            smsOnNewUdhaar = prefs[Keys.SMS_ON_NEW_UDHAAR] ?: true,
            smsOnPaymentReceived = prefs[Keys.SMS_ON_PAYMENT_RECEIVED] ?: true,
            smsOnBalanceUpdate = prefs[Keys.SMS_ON_BALANCE_UPDATE] ?: false,
            smsSignature = prefs[Keys.SMS_SIGNATURE] ?: (prefs[Keys.BUSINESS_NAME] ?: "CUSTOM HISAB"),
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: ""
        )
    }

    suspend fun getPreferencesOnce(): UserPreferences = preferencesFlow.first()

    suspend fun updateProfile(ownerName: String, businessName: String) {
        val cleanOwner = ownerName.trim().ifEmpty { "Hardik Kumar" }
        val cleanBusiness = businessName.trim().ifEmpty { "CUSTOM HISAB" }
        context.hisabDataStore.edit { prefs ->
            prefs[Keys.OWNER_NAME] = cleanOwner
            prefs[Keys.BUSINESS_NAME] = cleanBusiness
            if (prefs[Keys.SMS_SIGNATURE].isNullOrBlank()) {
                prefs[Keys.SMS_SIGNATURE] = cleanBusiness
            }
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.hisabDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun updateSmsSettings(
        autoSmsEnabled: Boolean,
        sendMode: SmsSendMode,
        onNewUdhaar: Boolean,
        onPaymentReceived: Boolean,
        onBalanceUpdate: Boolean,
        signature: String
    ) {
        context.hisabDataStore.edit { prefs ->
            prefs[Keys.AUTO_SMS_ENABLED] = autoSmsEnabled
            prefs[Keys.SMS_SEND_MODE] = sendMode.id
            prefs[Keys.SMS_ON_NEW_UDHAAR] = onNewUdhaar
            prefs[Keys.SMS_ON_PAYMENT_RECEIVED] = onPaymentReceived
            prefs[Keys.SMS_ON_BALANCE_UPDATE] = onBalanceUpdate
            prefs[Keys.SMS_SIGNATURE] = signature.trim().ifEmpty { "CUSTOM HISAB" }
        }
    }

    suspend fun setPin(pin: String) {
        val hashed = hashPin(pin)
        context.hisabDataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = true
            prefs[Keys.PIN_HASH] = hashed
        }
    }

    suspend fun disablePin() {
        context.hisabDataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = false
            prefs[Keys.PIN_HASH] = ""
        }
    }

    suspend fun restoreFromBackup(prefsData: UserPreferences) {
        context.hisabDataStore.edit { prefs ->
            prefs[Keys.OWNER_NAME] = prefsData.ownerName
            prefs[Keys.BUSINESS_NAME] = prefsData.businessName
            prefs[Keys.LANGUAGE] = prefsData.language.code
            prefs[Keys.AUTO_SMS_ENABLED] = prefsData.autoSmsEnabled
            prefs[Keys.SMS_SEND_MODE] = prefsData.smsSendMode.id
            prefs[Keys.SMS_ON_NEW_UDHAAR] = prefsData.smsOnNewUdhaar
            prefs[Keys.SMS_ON_PAYMENT_RECEIVED] = prefsData.smsOnPaymentReceived
            prefs[Keys.SMS_ON_BALANCE_UPDATE] = prefsData.smsOnBalanceUpdate
            prefs[Keys.SMS_SIGNATURE] = prefsData.smsSignature
        }
    }

    fun verifyPin(enteredPin: String, storedHash: String): Boolean {
        if (storedHash.isEmpty()) return true
        return hashPin(enteredPin) == storedHash
    }

    companion object {
        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest("custom_hisab_pin_salt_$pin".toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
