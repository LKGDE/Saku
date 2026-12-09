package com.saku.finance.notification

object PendingNotificationContract {
    const val ACTION_CONFIRM = "com.saku.finance.action.CONFIRM_PENDING_TRANSACTION"
    const val ACTION_IGNORE = "com.saku.finance.action.IGNORE_PENDING_TRANSACTION"

    const val EXTRA_PENDING_ID = "com.saku.finance.extra.PENDING_ID"
    const val EXTRA_EDIT_PENDING_ID = "com.saku.finance.extra.EDIT_PENDING_ID"
    const val EXTRA_SHOW_PENDING_REVIEW = "com.saku.finance.extra.SHOW_PENDING_REVIEW"
}
