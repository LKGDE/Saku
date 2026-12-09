package com.saku.finance.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.saku.finance.SakuApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PendingTransactionActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingId = intent.getLongExtra(
            PendingNotificationContract.EXTRA_PENDING_ID,
            -1L
        )
        if (pendingId <= 0L) return

        val app = context.applicationContext as? SakuApplication ?: return
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                when (intent.action) {
                    PendingNotificationContract.ACTION_CONFIRM -> {
                        val transactionId = app.repository.confirmPendingTransaction(pendingId)
                        if (transactionId == null) {
                            // Default categories may not exist yet on a fresh install.
                            app.repository.ensureDefaultCategories()
                            app.repository.confirmPendingTransaction(pendingId)
                        }
                    }

                    PendingNotificationContract.ACTION_IGNORE -> {
                        app.repository.deletePendingTransaction(pendingId)
                    }

                    else -> return@launch
                }
                PaymentNotificationManager.cancelPending(context, pendingId)
                if (app.repository.getPendingTransactionsOnce().isEmpty()) {
                    PaymentNotificationManager.cancelSummary(context)
                }
            } catch (_: Exception) {
                // Keep the pending item so the user can still review it in the app.
            } finally {
                pendingResult.finish()
            }
        }
    }
}
