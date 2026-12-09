package com.saku.finance

import android.app.Application
import com.saku.finance.data.backup.SakuBackupManager
import com.saku.finance.data.local.SakuDatabase
import com.saku.finance.data.preferences.UserPreferencesRepository
import com.saku.finance.data.repository.SakuRepository
import com.saku.finance.notification.PaymentNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SakuApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database by lazy { SakuDatabase.getInstance(this) }
    val repository by lazy {
        SakuRepository(
            categoryDao = database.categoryDao(),
            transactionDao = database.transactionDao(),
            pendingTransactionDao = database.pendingTransactionDao(),
            backupDao = database.backupDao()
        )
    }
    val preferences by lazy { UserPreferencesRepository(this) }
    val backupManager by lazy { SakuBackupManager(this, repository, preferences) }

    override fun onCreate() {
        super.onCreate()
        PaymentNotificationManager.ensureChannel(this)
        appScope.launch {
            repository.ensureDefaultCategories()
        }
    }
}
