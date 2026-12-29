package com.androidproject.ui.navigation

import com.androidproject.ui.auth.AuthRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavigationRoutesTest {

    @Test
    fun homeRoute_selectsHomeTab() {
        assertEquals(
            BottomNavigationTab.HOME,
            bottomNavigationTabForRoute(NavigationRoutes.HOME)
        )
    }

    @Test
    fun groupsRoute_selectsGroupsTab() {
        assertEquals(
            BottomNavigationTab.GROUPS,
            bottomNavigationTabForRoute(NavigationRoutes.GROUPS)
        )
    }

    @Test
    fun groupDetailsRoute_selectsGroupsTab() {
        assertEquals(
            BottomNavigationTab.GROUPS,
            bottomNavigationTabForRoute(NavigationRoutes.GROUP_DETAILS)
        )
    }

    @Test
    fun groupSettingsRoute_selectsGroupsTab() {
        assertEquals(
            BottomNavigationTab.GROUPS,
            bottomNavigationTabForRoute(NavigationRoutes.GROUP_SETTINGS)
        )
    }

    @Test
    fun notificationsRoute_selectsNotificationsTab() {
        assertEquals(
            BottomNavigationTab.NOTIFICATIONS,
            bottomNavigationTabForRoute(NavigationRoutes.NOTIFICATIONS)
        )
    }

    @Test
    fun profileRoute_selectsProfileTab() {
        assertEquals(
            BottomNavigationTab.PROFILE,
            bottomNavigationTabForRoute(AuthRoutes.PROFILE)
        )
    }

    @Test
    fun authenticationRoutes_hideBottomBar() {
        AuthRoutes.authFlow.forEach { route ->
            assertNull(bottomNavigationTabForRoute(route))
        }
    }

    @Test
    fun secondaryRoutes_hideBottomBar() {

        val secondaryRoutes = listOf(
            NavigationRoutes.ADD_GROUP,
            NavigationRoutes.NOTIFICATION_SETTINGS,
            NavigationRoutes.REPAYMENT_REMINDER
        )

        secondaryRoutes.forEach { route ->
            assertNull(bottomNavigationTabForRoute(route))
        }
    }

    @Test
    fun unknownRoute_hidesBottomBar() {
        assertNull(
            bottomNavigationTabForRoute("unknown_route")
        )
    }

    @Test
    fun nullRoute_hidesBottomBar() {
        assertNull(bottomNavigationTabForRoute(null))
    }

    @Test
    fun groupDetailsRoute_containsGroupId() {
        assertEquals(
            "group/abc123",
            NavigationRoutes.groupDetails("abc123")
        )
    }

    @Test
    fun groupSettingsRoute_containsGroupId() {
        assertEquals(
            "group/abc123/settings",
            NavigationRoutes.groupSettings("abc123")
        )
    }
}