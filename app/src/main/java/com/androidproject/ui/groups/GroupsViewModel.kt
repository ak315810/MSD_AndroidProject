package com.androidproject.ui.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.androidproject.data.AuthRepository
import com.androidproject.data.GroupRepository
import com.androidproject.data.GroupWithMemberCount
import com.androidproject.domain.User
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GroupsViewModel(
    observeGroups: Flow<List<GroupWithMemberCount>>,
    private val currentUser: () -> User?,
    private val createGroupAction: suspend (String, String, User) -> Unit
) : ViewModel() {

    constructor(
        groupRepository: GroupRepository,
        authRepository: AuthRepository
    ) : this(
        observeGroups = groupRepository.observeGroupsWithMemberCount(),
        currentUser = { authRepository.currentUser.value },
        createGroupAction = { name, description, creator ->
            groupRepository.createGroup(
                name = name,
                description = description,
                creator = creator
            )
        }
    )

    val groups: StateFlow<List<Group>> =
        observeGroups
            .map { groupsWithMembers ->
                groupsWithMembers.map { item ->
                    Group(
                        id = item.group.id,
                        name = item.group.name,
                        members = item.memberCount,
                        description = item.group.description
                    )
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    private val _isCreating = MutableStateFlow(false)
    val isCreating = _isCreating.asStateFlow()

    private val _creationError = MutableStateFlow<String?>(null)
    val creationError = _creationError.asStateFlow()

    fun addGroup(
        name: String,
        description: String,
        onSuccess: () -> Unit
    ) {
        if (name.isBlank() || _isCreating.value) return

        _creationError.value = null

        val creator = currentUser()

        if (creator == null) {
            _creationError.value = "You must be logged in."
            return
        }

        _isCreating.value = true

        viewModelScope.launch {
            try {
                createGroupAction(
                    name.trim(),
                    description.trim(),
                    creator
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _creationError.value = "Unable to create group."
                return@launch
            } finally {
                _isCreating.value = false
            }

            onSuccess()
        }
    }

    fun clearCreationError() {
        _creationError.value = null
    }
}