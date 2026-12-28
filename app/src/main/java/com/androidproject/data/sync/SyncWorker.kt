package com.androidproject.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.androidproject.data.local.AppDatabase
import com.androidproject.data.local.ExpenseDao
import com.androidproject.data.local.GroupDao
import com.androidproject.data.local.OutboxEntity
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

/**
 * Background worker handling resilient sync (NFR-K2).
 * Automatically triggered when internet is restored.
 * Applies exponential backoff (10s, 20s, 40s) on network failure.
 */
class SyncWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(applicationContext)
        val expenseDao = database.expenseDao()
        val groupDao = database.groupDao()

        val pendingTasks = expenseDao.getPendingOutbox()
        if (pendingTasks.isEmpty()) {
            return Result.success()
        }

        try {
            for (task in pendingTasks) {
                val isSuccess = syncTaskWithServer(task)

                if (isSuccess) {
                    if (task.action != OutboxEntity.ACTION_DELETE) {
                        markEntityStatus(task, "SYNCED", expenseDao, groupDao)
                    }
                    expenseDao.deleteFromOutbox(task.entityType, task.entityId)
                } else {
                    return retryOrFail(expenseDao, groupDao)
                }
            }
            return Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return retryOrFail(expenseDao, groupDao)
        }
    }

    private suspend fun markEntityStatus(
        task: OutboxEntity,
        status: String,
        expenseDao: ExpenseDao,
        groupDao: GroupDao
    ) {
        when (task.entityType) {
            OutboxEntity.TYPE_EXPENSE -> expenseDao.updateSyncStatus(task.entityId, status)
            OutboxEntity.TYPE_GROUP -> groupDao.updateGroupSyncStatus(task.entityId, status)
            OutboxEntity.TYPE_MEMBER -> {
                val parts = task.entityId.split("|", limit = 2)
                if (parts.size == 2) {
                    groupDao.updateMemberSyncStatus(parts[0], parts[1], status)
                }
            }
        }
    }

    private suspend fun retryOrFail(expenseDao: ExpenseDao, groupDao: GroupDao): Result {
        if (runAttemptCount < MAX_RETRIES) return Result.retry()

        expenseDao.getPendingOutbox().forEach { task ->
            if (task.action != OutboxEntity.ACTION_DELETE) {
                markEntityStatus(task, "FAILED", expenseDao, groupDao)
            }
        }
        return Result.failure()
    }

    private suspend fun syncTaskWithServer(task: OutboxEntity): Boolean {
        // Stub for Week 1; Week 2 (Task 7) replaces this with backend / documented remote sync.
        return true
    }

    companion object {
        const val WORK_NAME = "outbox_sync"
        private const val MAX_RETRIES = 3

        fun memberOutboxId(groupId: String, userId: String): String = "$groupId|$userId"

        // Shared scheduler used by both ExpenseRepository and GroupRepository (avoids duplication)
        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    10,
                    TimeUnit.SECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                syncRequest
            )
        }
    }
}