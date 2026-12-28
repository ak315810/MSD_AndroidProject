package com.androidproject.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.androidproject.data.local.ExpenseDao
import com.androidproject.data.local.ExpenseEntity
import com.androidproject.data.local.OutboxEntity
import com.androidproject.data.sync.SyncWorker
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit
import com.androidproject.data.local.NotificationRepository
import com.androidproject.data.local.NotificationRecord
import com.androidproject.ui.notifications.NotificationHelper
import com.androidproject.ui.notifications.NotificationType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val context: Context
) {

    // Fast local read for the UI (< 500ms, NFR-K1)
    fun getExpenses(groupId: String): Flow<List<ExpenseEntity>> {
        return expenseDao.getExpenses(groupId)
    }

    // Local-first write (< 100ms, NFR-K2 and NFR-K3)
    suspend fun addExpense(expense: ExpenseEntity) {
        // 1. Save expense locally
        expenseDao.insertExpense(
            expense.copy(syncStatus = "PENDING")
        )

        // 2. Add to outbox
        expenseDao.insertOutbox(
            OutboxEntity(expenseId = expense.id)
        )

        // 3. Schedule synchronization
        scheduleSync()

        // 4. Create notification
        val notificationId =
            (System.currentTimeMillis() % Int.MAX_VALUE).toInt()

        val title = "New expense added"
        val message = "${expense.title} – ${expense.amount}"

        val notificationRepository = NotificationRepository(context)

        notificationRepository.addNotification(
            NotificationRecord(
                id = notificationId,
                title = title,
                message = message,
                time = SimpleDateFormat(
                    "dd.MM.yyyy HH:mm",
                    Locale.getDefault()
                ).format(Date()),
                icon = "expense",
                isRead = false
            )
        )

        NotificationHelper(context).showNotification(
            id = notificationId,
            title = title,
            message = message,
            type = NotificationType.EXPENSE
        )
    }

    private fun scheduleSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            // Exponential backoff: starts at 10 seconds (10s, 20s, 40s...)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                10,
                TimeUnit.SECONDS
            )
            .build()

        WorkManager.getInstance(context).enqueue(syncRequest)
    }
}