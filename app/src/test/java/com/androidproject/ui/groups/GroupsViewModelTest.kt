package com.androidproject.ui.groups

import androidx.lifecycle.viewModelScope
import com.androidproject.data.GroupWithMemberCount
import com.androidproject.data.local.GroupEntity
import com.androidproject.domain.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GroupsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private lateinit var groupsFlow:
            MutableStateFlow<List<GroupWithMemberCount>>

    private var user: User? = null
    private var lastCreator: User? = null
    private var shouldFail = false

    private lateinit var viewModel: GroupsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)

        groupsFlow = MutableStateFlow(emptyList())

        user = User(
            id = "u1",
            name = "Alberto",
            email = "alberto@example.com"
        )

        lastCreator = null
        shouldFail = false
    }

    @After
    fun tearDown() {
        if (::viewModel.isInitialized) {
            viewModel.viewModelScope.cancel()
        }

        Dispatchers.resetMain()
    }

    private fun TestScope.createViewModel(): GroupsViewModel {

        viewModel = GroupsViewModel(
            observeGroups = groupsFlow,
            currentUser = { user },

            createGroupAction = { name, description, creator ->

                if (shouldFail) {
                    throw IllegalStateException("Database error")
                }

                lastCreator = creator

                groupsFlow.value = groupsFlow.value + GroupWithMemberCount(
                    group = GroupEntity(
                        id = "group-${groupsFlow.value.size + 1}",
                        name = name,
                        description = description
                    ),
                    memberCount = 1
                )
            }
        )

        backgroundScope.launch(dispatcher) {
            viewModel.groups.collect {}
        }

        runCurrent()

        return viewModel
    }

    @Test
    fun startsWithEmptyGroupList() = runTest(dispatcher) {

        val vm = createViewModel()

        assertTrue(vm.groups.value.isEmpty())
    }

    @Test
    fun addGroup_updatesListAndPassesCreator() = runTest(dispatcher) {

        val vm = createViewModel()
        var succeeded = false

        vm.addGroup("Ski Trip", "") {
            succeeded = true
        }

        runCurrent()

        val added = vm.groups.value.last()

        assertEquals("group-1", added.id)
        assertEquals("Ski Trip", added.name)
        assertEquals(1, added.members)
        assertEquals(user, lastCreator)
        assertTrue(succeeded)
        assertFalse(vm.isCreating.value)
    }

    @Test
    fun addGroup_keepsDescription() = runTest(dispatcher) {

        val vm = createViewModel()

        vm.addGroup("Ski Trip", "Andorra, February") {}

        runCurrent()

        assertEquals(
            "Andorra, February",
            vm.groups.value.last().description
        )
    }

    @Test
    fun addGroup_trimsNameAndDescription() = runTest(dispatcher) {

        val vm = createViewModel()

        vm.addGroup("  Ski Trip  ", "  Andorra  ") {}

        runCurrent()

        val added = vm.groups.value.last()

        assertEquals("Ski Trip", added.name)
        assertEquals("Andorra", added.description)
    }

    @Test
    fun addGroup_ignoresBlankName() = runTest(dispatcher) {

        val vm = createViewModel()
        var succeeded = false

        vm.addGroup("   ", "") {
            succeeded = true
        }

        runCurrent()

        assertTrue(vm.groups.value.isEmpty())
        assertFalse(succeeded)
    }

    @Test
    fun deletedGroup_disappearsFromList() = runTest(dispatcher) {

        val vm = createViewModel()

        vm.addGroup("Ski Trip", "") {}

        runCurrent()

        assertEquals(1, vm.groups.value.size)

        groupsFlow.value = emptyList()

        runCurrent()

        assertTrue(vm.groups.value.isEmpty())
    }

    @Test
    fun addGroup_requiresLoggedInUser() = runTest(dispatcher) {

        user = null

        val vm = createViewModel()
        var succeeded = false

        vm.addGroup("Ski Trip", "") {
            succeeded = true
        }

        runCurrent()

        assertTrue(vm.groups.value.isEmpty())
        assertNotNull(vm.creationError.value)
        assertFalse(succeeded)
    }

    @Test
    fun addGroup_handlesRepositoryFailure() = runTest(dispatcher) {

        shouldFail = true

        val vm = createViewModel()
        var succeeded = false

        vm.addGroup("Ski Trip", "") {
            succeeded = true
        }

        runCurrent()

        assertTrue(vm.groups.value.isEmpty())
        assertNotNull(vm.creationError.value)
        assertFalse(vm.isCreating.value)
        assertFalse(succeeded)
    }
}