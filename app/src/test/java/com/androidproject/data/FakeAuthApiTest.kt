package com.androidproject.data

import com.androidproject.data.remote.AuthApiException
import com.androidproject.data.remote.DemoAccounts
import com.androidproject.data.remote.FakeAuthApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.fail
import org.junit.Test

class FakeAuthApiTest {

    private val dao = FakeUserDao()

    // a new FakeAuthApi on the same dao is what the app sees after the process was killed
    private fun newApi() = FakeAuthApi(dao, networkDelayMs = 0)

    @Test
    fun registeredAccount_survivesRestart() = runTest {
        newApi().register("Diego", "diego@student.sdu.dk", "password1")

        val response = newApi().login("diego@student.sdu.dk", "password1")

        assertEquals("Diego", response.user.name)
    }

    @Test
    fun password_isNotStoredInPlainText() = runTest {
        newApi().register("Diego", "diego@student.sdu.dk", "password1")

        val stored = dao.findByEmail("diego@student.sdu.dk")!!
        assertNotNull(stored.passwordHash)
        assertNotNull(stored.passwordSalt)
        assertNotEquals("password1", stored.passwordHash)
    }

    @Test
    fun sessionToken_stillWorksAfterRestart() = runTest {
        val token = newApi().login("demo@student.sdu.dk", DemoAccounts.PASSWORD).token

        val renamed = newApi().updateName(token, "Demo Renamed")

        assertEquals("Demo Renamed", renamed.name)
    }

    @Test
    fun logout_invalidatesToken() = runTest {
        val api = newApi()
        val token = api.login("demo@student.sdu.dk", DemoAccounts.PASSWORD).token
        api.logout(token)

        try {
            api.updateName(token, "Someone")
            fail("token should not work after logout")
        } catch (e: AuthApiException) {
            assertEquals(AuthApiException.Reason.UNAUTHORIZED, e.reason)
        }
    }

    @Test
    fun demoAccounts_areCreatedOnce() = runTest {
        newApi().login("anna@student.sdu.dk", DemoAccounts.PASSWORD)
        newApi().login("lars@student.sdu.dk", DemoAccounts.PASSWORD)

        assertEquals(DemoAccounts.all.size, dao.all.size)
    }

    @Test
    fun updateName_alsoRenamesGroupMemberships() = runTest {
        val api = newApi()
        val response = api.login("demo@student.sdu.dk", DemoAccounts.PASSWORD)

        api.updateName(response.token, "New Name")

        assertEquals("New Name", dao.memberNames[response.user.id])
    }

    @Test
    fun changePassword_oldPasswordStopsWorking() = runTest {
        val api = newApi()
        val token = api.login("demo@student.sdu.dk", DemoAccounts.PASSWORD).token
        api.changePassword(token, DemoAccounts.PASSWORD, "newpass123")

        try {
            newApi().login("demo@student.sdu.dk", DemoAccounts.PASSWORD)
            fail("old password should be rejected")
        } catch (e: AuthApiException) {
            assertEquals(AuthApiException.Reason.INVALID_CREDENTIALS, e.reason)
        }
        assertNotNull(newApi().login("demo@student.sdu.dk", "newpass123"))
    }
}
