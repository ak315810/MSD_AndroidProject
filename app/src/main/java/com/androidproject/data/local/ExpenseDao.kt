package com.androidproject.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    // 1. Get all expenses for a group (updates automatically when data changes)
    @Query("SELECT * FROM expenses WHERE groupId = :groupId ORDER BY timestamp DESC")
    fun getExpenses(groupId: String): Flow<List<ExpenseEntity>>

    // One-off read, used for the duplicate check before saving
    @Query("SELECT * FROM expenses WHERE groupId = :groupId")
    suspend fun getExpensesOnce(groupId: String): List<ExpenseEntity>

    // 2. Save or delete an expense locally
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpenseById(expenseId: String)

    // 3. Update status (e.g., from PENDING to SYNCED or FAILED)
    @Query("UPDATE expenses SET syncStatus = :newStatus WHERE id = :expenseId")
    suspend fun updateSyncStatus(expenseId: String, newStatus: String)

    // Expense Splits (Task 3: required by DebtAlgorithm)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSplits(splits: List<ExpenseSplitEntity>)

    @Query("DELETE FROM expense_splits WHERE expenseId = :expenseId")
    suspend fun deleteSplitsForExpense(expenseId: String)

    @Query("SELECT * FROM expense_splits WHERE expenseId = :expenseId")
    fun getSplitsForExpense(expenseId: String): Flow<List<ExpenseSplitEntity>>

    @Query(
        """
        SELECT s.* FROM expense_splits s
        INNER JOIN expenses e ON e.id = s.expenseId
        WHERE e.groupId = :groupId
        """
    )
    fun getSplitsForGroup(groupId: String): Flow<List<ExpenseSplitEntity>>

    @Query("UPDATE expense_splits SET isSettled = :settled WHERE expenseId = :expenseId AND userId = :userId")
    suspend fun updateSplitSettled(expenseId: String, userId: String, settled: Boolean)

    // Check if a member has active expenses before allowing removal in GroupSettings (S11)
    @Query(
        """
        SELECT COUNT(*) FROM expenses
        WHERE groupId = :groupId AND (
            paidByUserId = :userId OR id IN (
                SELECT expenseId FROM expense_splits WHERE userId = :userId AND isSettled = 0
            )
        )
        """
    )
    suspend fun countActiveExpensesForUser(groupId: String, userId: String): Int

    // Generic Outbox queue 

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOutbox(outbox: OutboxEntity)

    @Query("SELECT * FROM outbox ORDER BY timestamp ASC")
    suspend fun getPendingOutbox(): List<OutboxEntity>

    @Query("DELETE FROM outbox WHERE entityType = :entityType AND entityId = :entityId")
    suspend fun deleteFromOutbox(entityType: String, entityId: String)

    //Atomic transactions 

    @Transaction
    suspend fun insertExpenseWithOutbox(expense: ExpenseEntity, outbox: OutboxEntity) {
        insertExpense(expense)
        insertOutbox(outbox)
    }

    @Transaction
    suspend fun insertExpenseWithSplitsAndOutbox(
        expense: ExpenseEntity,
        splits: List<ExpenseSplitEntity>,
        outbox: OutboxEntity
    ) {
        insertExpense(expense)
        deleteSplitsForExpense(expense.id)
        if (splits.isNotEmpty()) {
            insertSplits(splits)
        }
        insertOutbox(outbox)
    }

    @Transaction
    suspend fun deleteExpenseWithOutbox(expenseId: String, outbox: OutboxEntity) {
        deleteExpenseById(expenseId)
        insertOutbox(outbox)
    }
}