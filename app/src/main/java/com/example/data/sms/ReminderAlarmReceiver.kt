package com.example.data.sms

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.db.HisabDatabase
import com.example.data.db.ReminderStatus
import com.example.data.db.SmsEventType
import com.example.data.db.SmsSendMode
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.HisabRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = HisabRepository(HisabDatabase.getInstance(context))
                val reminder = repo.getReminderById(reminderId) ?: return@launch
                if (reminder.status != ReminderStatus.SCHEDULED.id) return@launch

                repo.updateReminderStatus(reminderId, ReminderStatus.TRIGGERED)

                val prefs = UserPreferencesRepository(context).getPreferencesOnce()
                val customer = repo.getCustomerById(reminder.customerId)
                val canAutoSend = prefs.autoSmsEnabled &&
                    prefs.smsSendMode == SmsSendMode.DIRECT_SMS &&
                    customer?.smsConsent == true &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

                if (canAutoSend) {
                    SmsDispatcher(context, repo).dispatchDirectSms(
                        customerId = reminder.customerId,
                        customerName = reminder.customerName,
                        phoneNumber = reminder.phoneNumber,
                        eventType = SmsEventType.REMINDER,
                        messageBody = reminder.messageBody,
                        dedupeKey = "REMINDER_${reminder.id}"
                    )
                }

                showReminderNotification(
                    context = context,
                    reminderId = reminder.id,
                    customerId = reminder.customerId,
                    customerName = reminder.customerName,
                    messageBody = reminder.messageBody,
                    autoSent = canAutoSend
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showReminderNotification(
        context: Context,
        reminderId: Long,
        customerId: Long,
        customerName: String,
        messageBody: String,
        autoSent: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_CUSTOMER_ID, customerId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (autoSent) {
            "Reminder SMS Sent: $customerName"
        } else {
            "Payment Reminder Due: $customerName"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(messageBody.lines().firstOrNull() ?: "Tap to view customer ledger & send SMS")
            .setStyle(NotificationCompat.BigTextStyle().bigText(messageBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(reminderId.toInt(), notification)
    }

    companion object {
        const val CHANNEL_ID = "hisab_payment_reminders"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_OPEN_CUSTOMER_ID = "extra_open_customer_id"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Payment Reminders",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Scheduled customer payment reminder alerts"
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
    }
}
