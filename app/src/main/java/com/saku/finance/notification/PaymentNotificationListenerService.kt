package com.saku.finance.notification

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.saku.finance.SakuApplication
import com.saku.finance.data.local.entity.PendingTransactionEntity
import com.saku.finance.domain.notification.PaymentNotificationParser
import com.saku.finance.domain.notification.PaymentNotificationPayload
import com.saku.finance.domain.util.FinanceCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PaymentNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        PaymentNotificationManager.ensureChannel(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return

        val notification = sbn.notification ?: return
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (sbn.isOngoing) return

        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.joinToString("\n")
            .orEmpty()

        if (title.isBlank() && text.isBlank() && bigText.isBlank() && subText.isBlank() && textLines.isBlank()) {
            return
        }

        serviceScope.launch {
            runCatching {
                val app = application as? SakuApplication ?: return@runCatching
                if (!app.preferences.autoDetectPayments.first()) return@runCatching
                FinanceCalculator.setRegionalPreferences(
                    currencyCode = app.preferences.currencyCode.first(),
                    languageCode = app.preferences.languageCode.first()
                )

                val parsed = PaymentNotificationParser.parse(
                    PaymentNotificationPayload(
                        packageName = sbn.packageName,
                        title = title,
                        text = text,
                        bigText = listOf(bigText, textLines)
                            .filter { it.isNotBlank() }
                            .distinct()
                            .joinToString("\n"),
                        subText = subText,
                        postTimeMillis = sbn.postTime
                    )
                ) ?: return@runCatching

                var categoryId = app.repository.resolveAutoCategoryId(
                    type = parsed.type,
                    merchant = parsed.merchant,
                    rawText = parsed.rawText
                )
                if (categoryId == null) {
                    app.repository.ensureDefaultCategories()
                    categoryId = app.repository.resolveAutoCategoryId(
                        type = parsed.type,
                        merchant = parsed.merchant,
                        rawText = parsed.rawText
                    )
                }
                if (categoryId == null) return@runCatching

                val detectedAt = System.currentTimeMillis()
                val pending = PendingTransactionEntity(
                    type = parsed.type,
                    amount = parsed.amount,
                    merchant = parsed.merchant,
                    rawTitle = parsed.rawTitle,
                    rawText = parsed.rawText,
                    sourcePackage = sbn.packageName,
                    categoryId = categoryId,
                    timestampMillis = parsed.timestampMillis,
                    detectedAtMillis = detectedAt,
                    notificationKey = sbn.key.orEmpty(),
                    notificationPostTime = sbn.postTime
                )
                val pendingId = app.repository.addPendingTransaction(pending) ?: return@runCatching
                PaymentNotificationManager.showPendingConfirmation(
                    applicationContext,
                    pending.copy(id = pendingId)
                )
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
