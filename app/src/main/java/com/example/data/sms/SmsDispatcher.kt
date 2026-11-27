package com.example.data.sms

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.example.data.db.ReminderStatus
import com.example.data.db.ScheduledReminderEntity
import com.example.data.db.SmsDeliveryStatus
import com.example.data.db.SmsEventType
import com.example.data.db.SmsLogEntity
import com.example.data.db.SmsSendMode
import com.example.data.repository.HisabRepository

sealed class SmsDispatchResult {
    data class DispatchedDirectly(val logId: Long) : SmsDispatchResult()
    data class OpenedSmsAppFallback(val logId: Long) : SmsDispatchResult()
    data class SkippedDuplicate(val reason: String) : SmsDispatchResult()
    data class NeedsPermissionOrFallback(val reason: String) : SmsDispatchResult()
    data class Failed(val reason: String) : SmsDispatchResult()
}

interface SmsSenderGateway {
    fun divideMessage(text: String): ArrayList<String>
    fun sendTextMessage(
        destinationAddress: String,
        text: String,
        sentIntent: PendingIntent,
        deliveryIntent: PendingIntent
    )
    fun sendMultipartTextMessage(
        destinationAddress: String,
        parts: ArrayList<String>,
        sentIntents: ArrayList<PendingIntent>,
        deliveryIntents: ArrayList<PendingIntent>
    )
}

class AndroidSmsSenderGateway(private val context: Context) : SmsSenderGateway {
    @Suppress("DEPRECATION")
    private fun getSmsManager(): SmsManager {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
        } else {
            SmsManager.getDefault()
        }
    }

    override fun divideMessage(text: String): ArrayList<String> {
        val divided = getSmsManager().divideMessage(text)
        return if (divided.isNullOrEmpty()) arrayListOf(text) else divided
    }

    override fun sendTextMessage(
        destinationAddress: String,
        text: String,
        sentIntent: PendingIntent,
        deliveryIntent: PendingIntent
    ) {
        getSmsManager().sendTextMessage(destinationAddress, null, text, sentIntent, deliveryIntent)
    }

    override fun sendMultipartTextMessage(
        destinationAddress: String,
        parts: ArrayList<String>,
        sentIntents: ArrayList<PendingIntent>,
        deliveryIntents: ArrayList<PendingIntent>
    ) {
        getSmsManager().sendMultipartTextMessage(destinationAddress, null, parts, sentIntents, deliveryIntents)
    }
}

class SmsDispatcher(
    private val context: Context,
    private val repository: HisabRepository,
    private val smsGateway: SmsSenderGateway = AndroidSmsSenderGateway(context)
) {

    fun hasSendSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasTelephonyHardware(): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
    }

    suspend fun dispatchDirectSms(
        customerId: Long,
        customerName: String,
        phoneNumber: String,
        eventType: SmsEventType,
        messageBody: String,
        dedupeKey: String
    ): SmsDispatchResult {
        val cleanPhone = HisabRepository.normalizePhone(phoneNumber)
        if (cleanPhone.length < 7) {
            return SmsDispatchResult.Failed("Invalid customer mobile number")
        }
        if (repository.hasRecentDuplicateSms(dedupeKey)) {
            repository.insertSmsLog(
                SmsLogEntity(
                    customerId = customerId,
                    customerName = customerName,
                    phoneNumber = cleanPhone,
                    eventType = eventType.id,
                    messageBody = messageBody,
                    sendMethod = SmsSendMode.DIRECT_SMS.id,
                    deliveryStatus = SmsDeliveryStatus.CANCELLED_DUPLICATE.id,
                    dedupeKey = dedupeKey,
                    errorMessage = "Duplicate SMS prevented within 5-minute window"
                )
            )
            return SmsDispatchResult.SkippedDuplicate("Duplicate message prevented")
        }
        if (!hasSendSmsPermission()) {
            return SmsDispatchResult.NeedsPermissionOrFallback("SEND_SMS permission not granted; use Messages app fallback")
        }

        val logId = repository.insertSmsLog(
            SmsLogEntity(
                customerId = customerId,
                customerName = customerName,
                phoneNumber = cleanPhone,
                eventType = eventType.id,
                messageBody = messageBody,
                sendMethod = SmsSendMode.DIRECT_SMS.id,
                deliveryStatus = SmsDeliveryStatus.PENDING.id,
                dedupeKey = dedupeKey
            )
        )

        return try {
            val parts = smsGateway.divideMessage(messageBody)
            val sentIntents = ArrayList<PendingIntent>(parts.size)
            val deliveredIntents = ArrayList<PendingIntent>(parts.size)

            for (i in parts.indices) {
                val sentIntent = Intent(context, SmsStatusReceiver::class.java).apply {
                    action = SmsStatusReceiver.ACTION_SMS_SENT
                    putExtra(SmsStatusReceiver.EXTRA_SMS_LOG_ID, logId)
                }
                val deliveredIntent = Intent(context, SmsStatusReceiver::class.java).apply {
                    action = SmsStatusReceiver.ACTION_SMS_DELIVERED
                    putExtra(SmsStatusReceiver.EXTRA_SMS_LOG_ID, logId)
                }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                sentIntents.add(PendingIntent.getBroadcast(context, (logId * 100 + i).toInt(), sentIntent, flags))
                deliveredIntents.add(PendingIntent.getBroadcast(context, (logId * 100 + 50 + i).toInt(), deliveredIntent, flags))
            }

            if (parts.size > 1) {
                smsGateway.sendMultipartTextMessage(cleanPhone, parts, sentIntents, deliveredIntents)
            } else {
                smsGateway.sendTextMessage(cleanPhone, messageBody, sentIntents[0], deliveredIntents[0])
            }
            SmsDispatchResult.DispatchedDirectly(logId)
        } catch (e: SecurityException) {
            repository.updateSmsDeliveryStatus(logId, SmsDeliveryStatus.FAILED, e.message ?: "SecurityException")
            SmsDispatchResult.NeedsPermissionOrFallback("Permission denied by system")
        } catch (e: UnsupportedOperationException) {
            repository.updateSmsDeliveryStatus(logId, SmsDeliveryStatus.FAILED, e.message ?: "Telephony unavailable")
            SmsDispatchResult.NeedsPermissionOrFallback("SMS hardware unavailable; use Messages app fallback")
        } catch (e: Exception) {
            repository.updateSmsDeliveryStatus(logId, SmsDeliveryStatus.FAILED, e.message ?: "SMS send failed")
            SmsDispatchResult.Failed(e.message ?: "SMS send failed")
        }
    }

    /**
     * Play-policy-compliant zero-permission user-initiated SMS fallback via ACTION_SENDTO (smsto:).
     */
    suspend fun openSmsAppFallback(
        customerId: Long,
        customerName: String,
        phoneNumber: String,
        eventType: SmsEventType,
        messageBody: String,
        dedupeKey: String
    ): SmsDispatchResult {
        val cleanPhone = HisabRepository.normalizePhone(phoneNumber)
        if (cleanPhone.length < 7) {
            return SmsDispatchResult.Failed("Invalid customer mobile number")
        }

        val logId = repository.insertSmsLog(
            SmsLogEntity(
                customerId = customerId,
                customerName = customerName,
                phoneNumber = cleanPhone,
                eventType = eventType.id,
                messageBody = messageBody,
                sendMethod = SmsSendMode.INTENT_FALLBACK.id,
                deliveryStatus = SmsDeliveryStatus.OPENED_SMS_APP.id,
                dedupeKey = dedupeKey
            )
        )

        return try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:${Uri.encode(cleanPhone)}")
                putExtra("sms_body", messageBody)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            SmsDispatchResult.OpenedSmsAppFallback(logId)
        } catch (e: Exception) {
            repository.updateSmsDeliveryStatus(logId, SmsDeliveryStatus.FAILED, "No SMS app found on device")
            SmsDispatchResult.Failed("No SMS app installed on this device")
        }
    }

    suspend fun scheduleReminder(
        customerId: Long,
        customerName: String,
        phoneNumber: String,
        scheduledAtMillis: Long,
        messageBody: String
    ): Long {
        ReminderAlarmReceiver.ensureChannel(context)
        val reminderId = repository.insertReminder(
            ScheduledReminderEntity(
                customerId = customerId,
                customerName = customerName,
                phoneNumber = HisabRepository.normalizePhone(phoneNumber),
                scheduledAt = scheduledAtMillis,
                messageBody = messageBody,
                status = ReminderStatus.SCHEDULED.id
            )
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, reminderId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, scheduledAtMillis, pi)
        return reminderId
    }

    suspend fun cancelReminder(reminderId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, reminderId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager?.cancel(pi)
        repository.updateReminderStatus(reminderId, ReminderStatus.CANCELLED)
    }
}
