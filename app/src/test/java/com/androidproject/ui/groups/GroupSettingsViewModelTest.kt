package com.androidproject.ui.groups

import androidx.lifecycle.SavedStateHandle
import com.androidproject.data.local.GroupEntity
import com.androidproject.data.local.MemberEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GroupSettingsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private lateinit var groupFlow: MutableStateFlow<GroupEntity?>
    private lateinit var membersFlow: MutableStateFlow<List<MemberEntity>>
    private var lastSavedGroup: Triple<String, String, String>? = null
    private var deletedGroupId: String? = null
    private var canRemoveResult: Boolean = true

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        groupFlow = MutableStateFlow(
            GroupEntity(id = "1", name = "Trip to Odense", description = "Weekend trip expenses")
        )
        membersFlow = MutableStateFlow(
            listOf(
                MemberEntity(groupId = "1", userId = "u1", displayName = "Person 1"),
                MemberEntity(groupId = "1", userId = "u2", displayName = "Person 2")
            )
        )
        lastSavedGroup = null
        deletedGroupId = null
        canRemoveResult = true
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel() = GroupSettingsViewModel(
        savedStateHandle = SavedStateHandle(mapOf(GROUP_ID_ARG to "1")),
        observeGroup = { groupFlow },
        observeMembers = { membersFlow },
        updateGroupAction = { id, name, desc ->
            lastSavedGroup = Triple(id, name, desc)
            groupFlow.value = GroupEntity(id = id, name = name, description = desc)
        },
        deleteGroupAction = { id -> deletedGroupId = id },
        addMemberAction = { gId, name ->
            membersFlow.value = membersFlow.value + MemberEntity(
                groupId = gId,
                userId = "u_${membersFlow.value.size + 1}",
                displayName = name
            )
        },
        removeMemberAction = { _, userId ->
            membersFlow.value = membersFlow.value.filterNot { it.userId == userId }
        },
        canRemoveMember = { _, _ -> canRemoveResult }
    )

    @Test
    fun loadsInitialGroupAndMembers() {
        val viewModel = newViewModel()
        assertEquals("Trip to Odense", viewModel.uiState.value.groupName)
        assertEquals("Weekend trip expenses", viewModel.uiState.value.description)
        assertEquals(listOf("Person 1", "Person 2"), viewModel.uiState.value.participants)
    }

    @Test
    fun blankName_setsError_andIsNotSaved() {
        val viewModel = newViewModel()
        viewModel.updateGroupName("")
        assertTrue(viewModel.uiState.value.isNameError)
        assertFalse(viewModel.saveChanges())
        assertNull(lastSavedGroup)
    }

    @Test
    fun validName_clearsError_andPersistsChanges() {
        val viewModel = newViewModel()
        viewModel.updateGroupName("New name")
        viewModel.updateDescription("New desc")
        assertFalse(viewModel.uiState.value.isNameError)
        assertTrue(viewModel.saveChanges())
        assertEquals(Triple("1", "New name", "New desc"), lastSavedGroup)
    }

    @Test
    fun save_trimsTheName() {
        val viewModel = newViewModel()
        viewModel.updateGroupName("  Trip  ")
        assertTrue(viewModel.saveChanges())
        assertEquals("Trip", viewModel.uiState.value.groupName)
    }

    @Test
    fun addParticipant_trimsName_andClearsInput() {
        val viewModel = newViewModel()
        val before = viewModel.uiState.value.participants.size
        viewModel.updateNewParticipantName("  Eva ")
        viewModel.addParticipant()

        val state = viewModel.uiState.value
        assertEquals(before + 1, state.participants.size)
        assertEquals("Eva", state.participants.last())
        assertEquals("", state.newParticipantName)
    }

    @Test
    fun addParticipant_ignoresBlankAndDuplicates() {
        val viewModel = newViewModel()
        val before = viewModel.uiState.value.participants.size

        viewModel.updateNewParticipantName("   ")
        viewModel.addParticipant()
        viewModel.updateNewParticipantName("person 1")
        viewModel.addParticipant()

        assertEquals(before, viewModel.uiState.value.participants.size)
    }

    @Test
    fun removeParticipant_whenAllowed_removesIt() {
        val viewModel = newViewModel()
        viewModel.removeParticipant("Person 1")
        assertFalse("Person 1" in viewModel.uiState.value.participants)
        assertNull(viewModel.uiState.value.removeMemberError)
    }

    @Test
    fun removeParticipant_whenHasPendingExpenses_setsErrorAndDoesNotRemove() {
        canRemoveResult = false
        val viewModel = newViewModel()
        viewModel.removeParticipant("Person 1")
        assertTrue("Person 1" in viewModel.uiState.value.participants)
        assertNotNull(viewModel.uiState.value.removeMemberError)
    }

    @Test
    fun deleteDialog_opensClosesAndDeletesGroup() {
        val viewModel = newViewModel()
        viewModel.showDeleteDialog(true)
        assertTrue(viewModel.uiState.value.showDeleteDialog)
        viewModel.deleteGroup()
        assertFalse(viewModel.uiState.value.showDeleteDialog)
        assertEquals("1", deletedGroupId)
    }
}