package com.androidproject.data

import android.content.Context
import com.androidproject.data.local.ExpenseDao
import com.androidproject.data.local.ExpenseEntity
import com.androidproject.data.local.ExpenseSplitEntity
import com.androidproject.data.local.OutboxEntity
import com.androidproject.data.sync.SyncWorker
import com.androidproject.domain.findPossibleDuplicate
import kotlinx.coroutines.flow.Flow

class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val context: Context
) {

    // Fast local read for the UI (< 500ms, NFR-K1)
    fun getExpenses(groupId: String): Flow<List<ExpenseEntity>> {
        return expenseDao.getExpenses(groupId)
    }

    // Splits streams for Natalia's DebtAlgorithm & Balances screen (Task 3 & 4)
    fun getSplitsForGroup(groupId: String): Flow<List<ExpenseSplitEntity>> {
        return expenseDao.getSplitsForGroup(groupId)
    }

    fun getSplitsForExpense(expenseId: String): Flow<List<ExpenseSplitEntity>> {
        return expenseDao.getSplitsForExpense(expenseId)
    }

    // Checked before saving so the user can confirm if the expense looks already added
    suspend fun findDuplicateOf(expense: ExpenseEntity): ExpenseEntity? {
        return findPossibleDuplicate(expense, expenseDao.getExpensesOnce(expense.groupId))
    }

    // Preserved 1-arg signature so existing AddExpenseViewModel compiles without changes
    suspend fun addExpense(expense: ExpenseEntity) {
        expenseDao.insertExpenseWithOutbox(
            expense.copy(syncStatus = "PENDING"),
            OutboxEntity(
                entityType = OutboxEntity.TYPE_EXPENSE,
                entityId = expense.id,
                action = OutboxEntity.ACTION_UPSERT
            )
        )
        SyncWorker.enqueue(context)
    }

    // New atomic write saving expense + participant splits + outbox (Task 3)
    suspend fun addExpenseWithSplits(
        expense: ExpenseEntity,
        splits: List<ExpenseSplitEntity>
    ) {
        expenseDao.insertExpenseWithSplitsAndOutbox(
            expense = expense.copy(syncStatus = "PENDING"),
            splits = splits,
            outbox = OutboxEntity(
                entityType = OutboxEntity.TYPE_EXPENSE,
                entityId = expense.id,
                action = OutboxEntity.ACTION_UPSERT
            )
        )
        SyncWorker.enqueue(context)
    }

    // Settle-up / "Mark as paid" support (Task 4)
    suspend fun markSplitSettled(expenseId: String, userId: String, settled: Boolean = true) {
        expenseDao.updateSplitSettled(expenseId, userId, settled)
    }

    // Delete expense local-first + outbox
    suspend fun deleteExpense(expenseId: String) {
        expenseDao.deleteExpenseWithOutbox(
            expenseId = expenseId,
            outbox = OutboxEntity(
                entityType = OutboxEntity.TYPE_EXPENSE,
                entityId = expenseId,
                action = OutboxEntity.ACTION_DELETE
            )
        )
        SyncWorker.enqueue(context)
    }

    // Helper for GroupSettings (S11): true only if user has 0 unpaid expenses in the group
    suspend fun canRemoveMember(groupId: String, userId: String): Boolean {
        return expenseDao.countActiveExpensesForUser(groupId, userId) == 0
    }
}