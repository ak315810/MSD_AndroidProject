package com.androidproject.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.androidproject.ui.theme.AndroidProjectTheme

@Composable
fun BottomNavigationBar(
    currentRoute: String?,
    onHomeClick: () -> Unit,
    onGroupsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val selectedTab = bottomNavigationTabForRoute(currentRoute)

    NavigationBar {

        NavigationBarItem(
            selected = selectedTab == BottomNavigationTab.HOME,
            onClick = onHomeClick,
            icon = {
                Icon(Icons.Filled.Home, contentDescription = null)
            },
            label = { Text("Home") }
        )

        NavigationBarItem(
            selected = selectedTab == BottomNavigationTab.GROUPS,
            onClick = onGroupsClick,
            icon = {
                Icon(Icons.Filled.Groups, contentDescription = null)
            },
            label = { Text("Groups") }
        )

        NavigationBarItem(
            selected = selectedTab == BottomNavigationTab.NOTIFICATIONS,
            onClick = onNotificationsClick,
            icon = {
                Icon(Icons.Filled.Notifications, contentDescription = null)
            },
            label = { Text("Notifications") }
        )

        NavigationBarItem(
            selected = selectedTab == BottomNavigationTab.PROFILE,
            onClick = onProfileClick,
            icon = {
                Icon(Icons.Filled.Person, contentDescription = null)
            },
            label = { Text("Profile") }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun BottomNavigationBarPreview() {
    AndroidProjectTheme {
        BottomNavigationBar(
            currentRoute = NavigationRoutes.GROUP_DETAILS,
            onHomeClick = {},
            onGroupsClick = {},
            onNotificationsClick = {},
            onProfileClick = {}
        )
    }
}