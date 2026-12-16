package com.androidproject.ui.groups

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.androidproject.data.ExpenseRepository
import com.androidproject.data.GroupRepository
import com.androidproject.data.local.GroupEntity
import com.androidproject.data.local.MemberEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GroupSettingsViewModel(
    savedStateHandle: SavedStateHandle,
    private val observeGroup: (String) -> Flow<GroupEntity?>,
    private val observeMembers: (String) -> Flow<List<MemberEntity>>,
    private val updateGroupAction: suspend (String, String, String) -> Unit,
    private val deleteGroupAction: suspend (String) -> Unit,
    private val addMemberAction: suspend (String, String) -> Unit,
    private val removeMemberAction: suspend (String, String) -> Unit,
    private val canRemoveMember: suspend (String, String) -> Boolean
) : ViewModel() {

    constructor(
        savedStateHandle: SavedStateHandle,
        groupRepository: GroupRepository,
        expenseRepository: ExpenseRepository
    ) : this(
        savedStateHandle = savedStateHandle,
        observeGroup = groupRepository::observeGroup,
        observeMembers = groupRepository::observeMembers,
        updateGroupAction = groupRepository::updateGroup,
        deleteGroupAction = groupRepository::deleteGroup,
        addMemberAction = { gId, name -> groupRepository.addMember(groupId = gId, displayName = name) },
        removeMemberAction = groupRepository::removeMember,
        canRemoveMember = expenseRepository::canRemoveMember
    )

    private val groupId: String = checkNotNull(savedStateHandle.get<String>(GROUP_ID_ARG))

    private var currentMembers: List<MemberEntity> = emptyList()

    private val _uiState = MutableStateFlow(GroupSettingsUiState())
    val uiState: StateFlow<GroupSettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val group = observeGroup(groupId).firstOrNull()
            if (group != null) {
                _uiState.update {
                    it.copy(
                        groupName = group.name,
                        description = group.description
                    )
                }
            }
        }

        viewModelScope.launch {
            observeMembers(groupId).collect { members ->
                currentMembers = members
                _uiState.update { state ->
                    state.copy(participants = members.map { it.displayName })
                }
            }
        }
    }

    fun updateGroupName(name: String) {
        _uiState.update { it.copy(groupName = name, isNameError = name.isBlank()) }
    }

    fun updateDescription(description: String) {
        _uiState.update { it.copy(description = description) }
    }

    fun updateNewParticipantName(name: String) {
        _uiState.update { it.copy(newParticipantName = name, removeMemberError = null) }
    }

    fun addParticipant() {
        val name = _uiState.value.newParticipantName.trim()
        if (name.isEmpty()) return
        if (_uiState.value.participants.any { it.equals(name, ignoreCase = true) }) return

        val currentGroupName = _uiState.value.groupName.trim().ifEmpty { "Group $groupId" }
        val currentDescription = _uiState.value.description.trim()

        _uiState.update { it.copy(newParticipantName = "", removeMemberError = null) }

        viewModelScope.launch {
            if (observeGroup(groupId).firstOrNull() == null) {
                updateGroupAction(groupId, currentGroupName, currentDescription)
            }
            addMemberAction(groupId, name)
        }
    }

    fun removeParticipant(participant: String) {
        val member = currentMembers.find { it.displayName == participant } ?: return

        viewModelScope.launch {
            if (!canRemoveMember(groupId, member.userId)) {
                _uiState.update {
                    it.copy(removeMemberError = "Cannot delete: has pending expenses.")
                }
                return@launch
            }
            _uiState.update { it.copy(removeMemberError = null) }
            removeMemberAction(groupId, member.userId)
        }
    }

    fun clearRemoveMemberError() {
        _uiState.update { it.copy(removeMemberError = null) }
    }

    fun showDeleteDialog(show: Boolean) {
        _uiState.update { it.copy(showDeleteDialog = show) }
    }

    fun saveChanges(): Boolean {
        val trimmedName = _uiState.value.groupName.trim()
        if (trimmedName.isBlank()) {
            _uiState.update { it.copy(groupName = trimmedName, isNameError = true) }
            return false
        }
        val trimmedDescription = _uiState.value.description.trim()
        val participantsSnapshot = _uiState.value.participants

        _uiState.update {
            it.copy(
                groupName = trimmedName,
                description = trimmedDescription,
                isNameError = false
            )
        }

        viewModelScope.launch {
            updateGroupAction(groupId, trimmedName, trimmedDescription)
            val remainingNames = observeMembers(groupId).firstOrNull().orEmpty().map { it.displayName }
            participantsSnapshot.forEach { name ->
                if (remainingNames.none { it.equals(name, ignoreCase = true) }) {
                    addMemberAction(groupId, name)
                }
            }
        }
        return true
    }

    fun deleteGroup() {
        _uiState.update { it.copy(showDeleteDialog = false) }
        viewModelScope.launch {
            deleteGroupAction(groupId)
        }
    }
}