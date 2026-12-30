package com.androidproject.ui.expenses

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.androidproject.data.ExpenseRepository
import com.androidproject.data.local.ExpenseEntity
import com.androidproject.data.local.ExpenseSplitEntity
import com.androidproject.domain.DebtAlgorithm
import com.androidproject.domain.DebtSettlement
import com.androidproject.domain.Expense
import com.androidproject.ui.groups.GROUP_ID_ARG
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class BalancesUiState(
    val settlements: List<DebtSettlement> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class BalancesViewModel(
    savedStateHandle: SavedStateHandle,
    private val expenseRepository: ExpenseRepository,
    private val debtAlgorithm: DebtAlgorithm = DebtAlgorithm()
) : ViewModel() {

    private val groupId: String = checkNotNull(savedStateHandle.get<String>(GROUP_ID_ARG))

    private val _uiState = MutableStateFlow(BalancesUiState())
    val uiState: StateFlow<BalancesUiState> = _uiState.asStateFlow()

    private var latestExpenses: List<ExpenseEntity> = emptyList()
    private var latestSplits: List<ExpenseSplitEntity> = emptyList()

    init {
        observeBalances()
    }

    private fun observeBalances() {
        viewModelScope.launch {
            combine(
                expenseRepository.getExpenses(groupId),
                expenseRepository.getSplitsForGroup(groupId)
            ) { expenses, splits ->
                latestExpenses = expenses
                latestSplits = splits

                val splitsByExpense = splits.groupBy { it.expenseId }
                val algoExpenses = expenses.mapNotNull { entity ->
                    val expenseSplits = splitsByExpense[entity.id].orEmpty()
                        .filter { !it.isSettled }
                    if (expenseSplits.isEmpty()) return@mapNotNull null

                    val splitMap = expenseSplits.associate { it.userId to it.shareAmount }
                    Expense(
                        payerId = entity.paidByUserId,
                        amount = splitMap.values.sum(),
                        splits = splitMap
                    )
                }
                debtAlgorithm.calculateSettlements(algoExpenses)
            }.collect { settlements ->
                _uiState.value = BalancesUiState(
                    settlements = settlements,
                    isLoading = false
                )
            }
        }
    }

    fun markSettlementAsPaid(settlement: DebtSettlement) {
        val creditorExpenseIds = latestExpenses
            .filter { it.paidByUserId == settlement.creditorId }
            .map { it.id }
            .toSet()

        val splitsToSettle = latestSplits.filter {
            !it.isSettled &&
                it.userId == settlement.debtorId &&
                it.expenseId in creditorExpenseIds
        }

        viewModelScope.launch {
            splitsToSettle.forEach { split ->
                expenseRepository.markSplitSettled(
                    expenseId = split.expenseId,
                    userId = split.userId,
                    settled = true
                )
            }
        }
    }

    fun markSplitAsPaid(expenseId: String, userId: String) {
        viewModelScope.launch {
            expenseRepository.markSplitSettled(expenseId, userId, settled = true)
        }
    }
}