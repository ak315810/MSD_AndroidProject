package com.androidproject.ui.navigation

import com.androidproject.ui.auth.AuthRoutes
import com.androidproject.ui.groups.GROUP_ID_ARG

internal object NavigationRoutes {

    const val HOME = "home"
    const val GROUPS = "groups"
    const val NOTIFICATIONS = "notifications"

    const val ADD_GROUP = "add_group"
    const val NOTIFICATION_SETTINGS = "notification_settings"
    const val REPAYMENT_REMINDER = "repayment_reminder"

    const val GROUP_DETAILS = "group/{$GROUP_ID_ARG}"
    const val GROUP_SETTINGS = "group/{$GROUP_ID_ARG}/settings"

    fun groupDetails(groupId: String): String =
        "group/$groupId"

    fun groupSettings(groupId: String): String =
        "group/$groupId/settings"
}

internal enum class BottomNavigationTab {
    HOME,
    GROUPS,
    NOTIFICATIONS,
    PROFILE
}

internal fun bottomNavigationTabForRoute(
    route: String?
): BottomNavigationTab? {

    return when (route) {

        NavigationRoutes.HOME ->
            BottomNavigationTab.HOME

        NavigationRoutes.GROUPS,
        NavigationRoutes.GROUP_DETAILS,
        NavigationRoutes.GROUP_SETTINGS ->
            BottomNavigationTab.GROUPS

        NavigationRoutes.NOTIFICATIONS ->
            BottomNavigationTab.NOTIFICATIONS

        AuthRoutes.PROFILE ->
            BottomNavigationTab.PROFILE

        else -> null
    }
}