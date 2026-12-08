package com.saku.finance.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.saku.finance.MainActivity
import com.saku.finance.R
import com.saku.finance.data.local.entity.PendingTransactionEntity
import com.saku.finance.domain.model.TransactionType
import com.saku.finance.domain.util.FinanceCalculator

object PaymentNotificationManager {
    const val CHANNEL_ID = "payment_detection"
    private const val SUMMARY_NOTIFICATION_ID = 99_999
    private const val PENDING_NOTIFICATION_BASE = 100_000

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Deteksi pembayaran",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Konfirmasi pembayaran yang terdeteksi dari notifikasi bank atau e-wallet"
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun showPendingConfirmation(context: Context, pending: PendingTransactionEntity) {
        ensureChannel(context)
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val amount = FinanceCalculator.formatCurrency(pending.amount)
        val merchant = pending.merchant.ifBlank { "Pembayaran" }
        val isIncome = pending.type == TransactionType.INCOME
        val title = if (isIncome) "Konfirmasi pemasukan" else "Konfirmasi pembayaran"
        val question = if (isIncome) {
            "Apakah pemasukan $amount dari $merchant benar?"
        } else {
            "Apakah pembayaran $amount di $merchant benar?"
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            requestCode(pending.id, 1),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(PendingNotificationContract.EXTRA_SHOW_PENDING_REVIEW, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val editIntent = PendingIntent.getActivity(
            context,
            requestCode(pending.id, 2),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(PendingNotificationContract.EXTRA_EDIT_PENDING_ID, pending.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val confirmIntent = PendingIntent.getBroadcast(
            context,
            requestCode(pending.id, 3),
            actionIntent(context, PendingNotificationContract.ACTION_CONFIRM, pending.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val ignoreIntent = PendingIntent.getBroadcast(
            context,
            requestCode(pending.id, 4),
            actionIntent(context, PendingNotificationContract.ACTION_IGNORE, pending.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_saku)
            .setContentTitle(title)
            .setContentText("$merchant • $amount")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$merchant • $amount\n$question")
            )
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setShowWhen(true)
            .setWhen(pending.detectedAtMillis)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "Ya, benar", confirmIntent)
            .addAction(0, "Tidak, edit", editIntent)
            .addAction(0, "Bukan saya", ignoreIntent)
            .build()

        notifySafely(context, notificationId(pending.id), notification)
    }

    fun showPendingSummary(context: Context, pendingTransactions: List<PendingTransactionEntity>) {
        if (pendingTransactions.isEmpty()) {
            NotificationManagerCompat.from(context).cancel(SUMMARY_NOTIFICATION_ID)
            return
        }

        ensureChannel(context)
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val total = pendingTransactions.sumOf { it.amount }
        val count = pendingTransactions.size
        val contentIntent = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(PendingNotificationContract.EXTRA_SHOW_PENDING_REVIEW, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_saku)
            .setContentTitle("$count transaksi menunggu konfirmasi")
            .setContentText("Total ${FinanceCalculator.formatCurrency(total)}. Buka Saku untuk meninjau.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        "Ada $count transaksi hasil deteksi notifikasi yang belum dikonfirmasi " +
                            "dengan total ${FinanceCalculator.formatCurrency(total)}. " +
                            "Buka Saku untuk meninjau."
                    )
            )
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notifySafely(context, SUMMARY_NOTIFICATION_ID, notification)
    }

    fun cancelPending(context: Context, pendingId: Long) {
        NotificationManagerCompat.from(context).cancel(notificationId(pendingId))
    }

    fun cancelSummary(context: Context) {
        NotificationManagerCompat.from(context).cancel(SUMMARY_NOTIFICATION_ID)
    }

    private fun actionIntent(context: Context, action: String, pendingId: Long): Intent {
        return Intent(context, PendingTransactionActionReceiver::class.java).apply {
            this.action = action
            putExtra(PendingNotificationContract.EXTRA_PENDING_ID, pendingId)
        }
    }

    private fun notificationId(pendingId: Long): Int {
        return PENDING_NOTIFICATION_BASE + (pendingId % 100_000L).toInt()
    }

    private fun requestCode(pendingId: Long, actionOffset: Int): Int {
        return (pendingId % 100_000L).toInt() * 10 + actionOffset
    }

    private fun notifySafely(
        context: Context,
        notificationId: Int,
        notification: android.app.Notification
    ) {
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // The user has not granted POST_NOTIFICATIONS yet. The pending item is
            // still stored and will be shown the next time the app opens.
        }
    }
}
