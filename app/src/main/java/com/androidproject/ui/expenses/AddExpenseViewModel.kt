package com.androidproject.ui.expenses

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.androidproject.data.local.ExpenseEntity
import com.androidproject.data.local.ExpenseSplitEntity
import com.androidproject.ui.groups.GROUP_ID_ARG
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs
import kotlin.math.round

enum class SplitMode {
    EQUAL,
    CUSTOM
}

data class DuplicateWarning(
    val newExpense: ExpenseEntity,
    val splits: List<ExpenseSplitEntity>,
    val existingExpense: ExpenseEntity
)

data class AddExpenseUiState(
    val members: List<String> = emptyList(),
    val selectedPayerId: String = "",
    val selectedParticipantIds: Set<String> = emptySet(),
    val splitMode: SplitMode = SplitMode.EQUAL,
    val customShares: Map<String, String> = emptyMap(),
    val isSaving: Boolean = false,
    val duplicateWarning: DuplicateWarning? = null,
    val errorMessage: String? = null,
    val isSaved: Boolean = false
)

class AddExpenseViewModel(
    savedStateHandle: SavedStateHandle,
    private val currentUserId: String,
    private val findDuplicate: suspend (ExpenseEntity) -> ExpenseEntity?,
    private val saveExpenseWithSplits: suspend (ExpenseEntity, List<ExpenseSplitEntity>) -> Unit,
    private val loadMemberIds: (String) -> List<String> = { emptyList() },
    private val now: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val groupId: String = checkNotNull(savedStateHandle.get<String>(GROUP_ID_ARG))

    private val initialMembers = loadMemberIds(groupId).ifEmpty {
        if (currentUserId.isNotBlank()) listOf(currentUserId) else emptyList()
    }

    private val _uiState = MutableStateFlow(
        AddExpenseUiState(
            members = initialMembers,
            selectedPayerId = currentUserId.ifBlank { initialMembers.firstOrNull().orEmpty() },
            selectedParticipantIds = initialMembers.toSet()
        )
    )
    val uiState: StateFlow<AddExpenseUiState> = _uiState.asStateFlow()

    fun setMembers(memberIds: List<String>) {
        if (memberIds.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                members = memberIds,
                selectedPayerId = state.selectedPayerId.ifBlank { memberIds.first() },
                selectedParticipantIds = state.selectedParticipantIds.ifEmpty { memberIds.toSet() }
            )
        }
    }

    fun selectPayer(userId: String) {
        _uiState.update { it.copy(selectedPayerId = userId, errorMessage = null) }
    }

    fun toggleParticipant(userId: String) {
        _uiState.update { state ->
            val updated = state.selectedParticipantIds.toMutableSet()
            if (updated.contains(userId)) {
                if (updated.size > 1) updated.remove(userId)
            } else {
                updated.add(userId)
            }
            state.copy(selectedParticipantIds = updated, errorMessage = null)
        }
    }

    fun setSplitMode(mode: SplitMode) {
        _uiState.update { it.copy(splitMode = mode, errorMessage = null) }
    }

    fun updateCustomShare(userId: String, value: String) {
        if (value.contains("-")) return
        _uiState.update { state ->
            state.copy(
                customShares = state.customShares + (userId to value),
                errorMessage = null
            )
        }
    }

    fun save(description: String, amount: Double) {
        val state = _uiState.value
        if (state.isSaving) return
        if (amount <= 0.0 || description.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter a valid description and positive amount") }
            return
        }
        val participants = state.selectedParticipantIds.toList()
        if (participants.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Select at least one participant") }
            return
        }

        val expenseId = UUID.randomUUID().toString()
        val splits = buildSplits(expenseId, amount, participants, state) ?: return

        val expense = ExpenseEntity(
            id = expenseId,
            groupId = groupId,
            title = description.trim(),
            amount = amount,
            paidByUserId = state.selectedPayerId.ifBlank { currentUserId },
            timestamp = now()
        )

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val duplicate = findDuplicate(expense)
            if (duplicate != null) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        duplicateWarning = DuplicateWarning(expense, splits, duplicate)
                    )
                }
            } else {
                store(expense, splits)
            }
        }
    }

    private fun buildSplits(
        expenseId: String,
        totalAmount: Double,
        participants: List<String>,
        state: AddExpenseUiState
    ): List<ExpenseSplitEntity>? {
        return when (state.splitMode) {
            SplitMode.EQUAL -> {
                val perPerson = round((totalAmount / participants.size) * 100) / 100.0
                val remainder = round((totalAmount - perPerson * participants.size) * 100) / 100.0
                participants.mapIndexed { index, userId ->
                    val share = if (index == 0) perPerson + remainder else perPerson
                    ExpenseSplitEntity(
                        expenseId = expenseId,
                        userId = userId,
                        shareAmount = share,
                        isSettled = userId == state.selectedPayerId
                    )
                }
            }
            SplitMode.CUSTOM -> {
                val parsed = participants.mapNotNull { userId ->
                    val value = state.customShares[userId]?.trim()?.replace(',', '.')?.toDoubleOrNull()
                    if (value == null || value < 0.0) null else userId to value
                }
                if (parsed.size != participants.size) {
                    _uiState.update { it.copy(errorMessage = "Enter valid amounts for all participants") }
                    return null
                }
                val sum = parsed.sumOf { it.second }
                if (abs(sum - totalAmount) >= 0.01) {
                    _uiState.update {
                        it.copy(errorMessage = "Custom splits must sum to $totalAmount (currently $sum)")
                    }
                    return null
                }
                parsed.map { (userId, share) ->
                    ExpenseSplitEntity(
                        expenseId = expenseId,
                        userId = userId,
                        shareAmount = share,
                        isSettled = userId == state.selectedPayerId
                    )
                }
            }
        }
    }

    fun confirmDuplicate() {
        val warning = _uiState.value.duplicateWarning ?: return
        _uiState.update { it.copy(isSaving = true, duplicateWarning = null) }
        viewModelScope.launch { store(warning.newExpense, warning.splits) }
    }

    fun dismissDuplicate() {
        _uiState.update { it.copy(duplicateWarning = null) }
    }

    private suspend fun store(expense: ExpenseEntity, splits: List<ExpenseSplitEntity>) {
        saveExpenseWithSplits(expense, splits)
        _uiState.update { it.copy(isSaving = false, isSaved = true) }
    }
}
