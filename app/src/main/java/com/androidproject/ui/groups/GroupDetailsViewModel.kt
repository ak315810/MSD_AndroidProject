package com.androidproject.ui.groups

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.androidproject.data.ConnectivityObserver
import com.androidproject.data.ExpenseRepository
import com.androidproject.data.GroupRepository
import com.androidproject.data.local.ExpenseEntity
import com.androidproject.data.local.GroupEntity
import com.androidproject.data.local.MemberEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

class GroupDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    observeGroup: (String) -> Flow<GroupEntity?>,
    getExpenses: (String) -> Flow<List<ExpenseEntity>>,
    connectivity: ConnectivityObserver,
    observeMembers: (String) -> Flow<List<MemberEntity>> = { flowOf(emptyList()) }
) : ViewModel() {

    constructor(
        savedStateHandle: SavedStateHandle,
        groupRepository: GroupRepository,
        expenseRepository: ExpenseRepository,
        connectivity: ConnectivityObserver
    ) : this(
        savedStateHandle = savedStateHandle,
        observeGroup = groupRepository::observeGroup,
        getExpenses = expenseRepository::getExpenses,
        connectivity = connectivity,
        observeMembers = groupRepository::observeMembers
    )

    private val groupId: String = checkNotNull(savedStateHandle.get<String>(GROUP_ID_ARG))

    val uiState: StateFlow<GroupDetailsUiState> =
        combine(
            observeGroup(groupId),
            getExpenses(groupId),
            observeMembers(groupId),
            connectivity.isOnline
        ) { group, entities, members, isOnline ->
            val memberNamesById = members.associate { it.userId to it.displayName }
            val expenses = entities.map { entity ->
                entity.toUi(
                    payerName = memberNamesById[entity.paidByUserId] ?: entity.paidByUserId
                )
            }
            GroupDetailsUiState(
                groupName = group?.name.orEmpty(),
                description = group?.description.orEmpty(),
                expenses = expenses,
                isLoading = false,
                isOffline = !isOnline,
                pendingCount = expenses.count { it.syncStatus != SyncStatus.SYNCED }
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = GroupDetailsUiState(groupName = "", description = "", isLoading = true)
        )
}

internal fun ExpenseEntity.toUi(payerName: String = paidByUserId) = ExpenseUi(
    id = id,
    title = title,
    amount = amount,
    paidBy = payerName,
    syncStatus = syncStatus.toSyncStatus()
)

private fun String.toSyncStatus() = when (this) {
    "PENDING" -> SyncStatus.PENDING
    "FAILED" -> SyncStatus.FAILED
    else -> SyncStatus.SYNCED
}