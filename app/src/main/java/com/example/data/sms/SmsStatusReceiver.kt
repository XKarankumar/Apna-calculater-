package com.example.data.sms

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsManager
import com.example.data.db.HisabDatabase
import com.example.data.db.SmsDeliveryStatus
import com.example.data.repository.HisabRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsStatusReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val logId = intent.getLongExtra(EXTRA_SMS_LOG_ID, -1L)
        if (logId <= 0L) return

        val pendingResult = goAsync()
        val action = intent.action
        val code = resultCode

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = HisabRepository(HisabDatabase.getInstance(context))
                when (action) {
                    ACTION_SMS_SENT -> {
                        if (code == Activity.RESULT_OK) {
                            repo.updateSmsDeliveryStatus(logId, SmsDeliveryStatus.SENT)
                        } else {
                            repo.updateSmsDeliveryStatus(
                                logId,
                                SmsDeliveryStatus.FAILED,
                                errorMessage = mapSentError(code)
                            )
                        }
                    }
                    ACTION_SMS_DELIVERED -> {
                        if (code == Activity.RESULT_OK) {
                            repo.updateSmsDeliveryStatus(logId, SmsDeliveryStatus.DELIVERED)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun mapSentError(resultCode: Int): String = when (resultCode) {
        SmsManager.RESULT_ERROR_GENERIC_FAILURE -> "Carrier generic failure"
        SmsManager.RESULT_ERROR_NO_SERVICE -> "No mobile service"
        SmsManager.RESULT_ERROR_NULL_PDU -> "Null PDU"
        SmsManager.RESULT_ERROR_RADIO_OFF -> "Mobile radio off / Airplane mode"
        else -> "SMS send error ($resultCode)"
    }

    companion object {
        const val ACTION_SMS_SENT = "com.hardikkumar.simplesmscalculator.SMS_SENT"
        const val ACTION_SMS_DELIVERED = "com.hardikkumar.simplesmscalculator.SMS_DELIVERED"
        const val EXTRA_SMS_LOG_ID = "extra_sms_log_id"
    }
}
