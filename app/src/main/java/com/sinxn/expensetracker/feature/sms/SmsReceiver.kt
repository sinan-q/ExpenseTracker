package com.sinxn.expensetracker.feature.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.sinxn.expensetracker.core.model.TransactionEntity
import com.sinxn.expensetracker.core.repository.RegexTemplateRepository
import com.sinxn.expensetracker.core.repository.TransactionRepository
import com.sinxn.expensetracker.core.util.NotificationHelper
import com.sinxn.expensetracker.feature.location.LocationTracker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * BroadcastReceiver that intercepts incoming SMS messages,
 * checks them against active regex templates, and if a bank/UPI
 * transaction is detected, saves it to the database and fires a notification.
 *
 * Uses goAsync() to extend the 10-second receiver window while performing
 * database I/O and location fetching on a background coroutine.
 */
@AndroidEntryPoint
class SmsReceiver : BroadcastReceiver() {

    @Inject lateinit var transactionRepository: TransactionRepository
    @Inject lateinit var regexTemplateRepository: RegexTemplateRepository
    @Inject lateinit var merchantRepository: com.sinxn.expensetracker.core.repository.MerchantRepository
    @Inject lateinit var locationTracker: LocationTracker
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val smsBody = messages.joinToString("") { it.messageBody ?: "" }
        if (smsBody.isBlank()) return

        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // 1. Get active regex templates
                val templates = regexTemplateRepository.getActiveTemplatesList()
                if (templates.isEmpty()) return@launch

                // 2. Parse SMS
                val parsed = SmsParser.parse(smsBody, templates) ?: return@launch
                Log.d("SmsReceiver", "sms parsed: ${parsed.amount} ${parsed.merchantName}")
                
                // 3. Fetch last known location (low battery cost)
                val location = locationTracker.getLastKnownLocation()
                Log.d("SmsReceiver", "lastKnownLocation: ${location?.latitude} ${location?.longitude}  ${location?.time}  ${location?.provider}  ${location?.speed}  ${location?.accuracy}")

                // Resolve Merchant
                val merchant = merchantRepository.resolveOrCreateMerchant(parsed.merchantName)

                // 4. Save transaction to database
                val transaction = TransactionEntity(
                    amount = parsed.amount,
                    rawMerchantName = parsed.merchantName,
                    merchantId = merchant?.id,
                    categoryId = merchant?.defaultCategoryId,
                    accountNumber = parsed.accountNumber,
                    regexTemplateId = parsed.regexTemplateId,
                    timestamp = System.currentTimeMillis(),
                    rawSmsBody = smsBody,
                    latitude = location?.latitude,
                    longitude = location?.longitude
                )
                val transactionId = transactionRepository.insertTransaction(transaction)

                // 5. Fire notification immediately so user isn't kept waiting
                notificationHelper.showTransactionNotification(
                    transactionId = transactionId,
                    amount = parsed.amount,
                    merchant = parsed.merchantName ?: "Unknown"
                )

                // 6. Actively attempt to get a fresh location in the background ONLY if lastKnownLocation was missing
                if (location == null) {
                    val currentLocation = locationTracker.getCurrentLocation()
                    if (currentLocation != null) {
                        // Update the transaction with the fresh location
                        val updatedTransaction = transaction.copy(
                            id = transactionId, // Ensure we have the correct ID from the insert
                            latitude = currentLocation.latitude,
                            longitude = currentLocation.longitude
                        )
                        transactionRepository.updateTransaction(updatedTransaction)
                        Log.d("SmsReceiver", "currentLocation: ${currentLocation.latitude} ${currentLocation.longitude}  ${currentLocation.time}  ${currentLocation.provider}  ${currentLocation.speed}  ${currentLocation.accuracy}")
                    } else {
                        Log.d("SmsReceiver", "currentLocation: Failed")
                    }
                } else {
                    Log.d("SmsReceiver", "Skipping getCurrentLocation because lastKnownLocation was found.")
                }

            } finally {
                pendingResult.finish()
            }
        }
    }
}
