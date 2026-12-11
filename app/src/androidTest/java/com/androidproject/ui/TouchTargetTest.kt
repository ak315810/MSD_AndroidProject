package com.androidproject.ui

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.androidproject.ui.auth.LoginScreen
import com.androidproject.ui.auth.LoginUiState
import com.androidproject.ui.auth.WelcomeScreen
import com.androidproject.ui.expenses.AddExpenseScreen
import com.androidproject.ui.notifications.NotificationSettingsScreen
import com.androidproject.ui.notifications.NotificationsScreen
import com.androidproject.ui.notifications.RepaymentReminderScreen
import com.androidproject.ui.theme.AndroidProjectTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// NFR audit: every control that reacts to a tap needs a touch area of at least 48 x 48 dp.
// touchBoundsInRoot already includes the extra area Material adds around small components.
@RunWith(AndroidJUnit4::class)
class TouchTargetTest {

    @get:Rule
    val rule = createComposeRule()

    private fun assertTouchTargetsAtLeast48dp() {
        val nodes = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue("no clickable nodes found", nodes.isNotEmpty())

        with(rule.density) {
            nodes.forEach { node ->
                // the node's own size is checked too, because the touch bounds get clipped
                // when a list item is half off the screen
                val width = maxOf(node.touchBoundsInRoot.width, node.size.width.toFloat()).toDp()
                val height = maxOf(node.touchBoundsInRoot.height, node.size.height.toFloat()).toDp()
                assertTrue(
                    "node ${node.id} is only $width x $height: ${node.config}",
                    width >= 48.dp && height >= 48.dp
                )
            }
        }
    }

    @Test
    fun welcomeScreen() {
        rule.setContent {
            AndroidProjectTheme { WelcomeScreen(onLoginClick = {}, onRegisterClick = {}) }
        }
        assertTouchTargetsAtLeast48dp()
    }

    @Test
    fun loginScreen() {
        rule.setContent {
            AndroidProjectTheme {
                LoginScreen(
                    state = LoginUiState(),
                    onBack = {},
                    onEmailChange = {},
                    onPasswordChange = {},
                    onLogin = {},
                    onRegisterClick = {}
                )
            }
        }
        assertTouchTargetsAtLeast48dp()
    }

    @Test
    fun addExpenseScreen() {
        rule.setContent {
            AndroidProjectTheme { AddExpenseScreen(onSaveExpense = { _, _ -> }, onNavigateBack = {}) }
        }
        assertTouchTargetsAtLeast48dp()
    }

    @Test
    fun notificationsScreen() {
        rule.setContent { AndroidProjectTheme { NotificationsScreen() } }
        assertTouchTargetsAtLeast48dp()
    }

    @Test
    fun notificationSettingsScreen() {
        rule.setContent { AndroidProjectTheme { NotificationSettingsScreen() } }
        assertTouchTargetsAtLeast48dp()
    }

    @Test
    fun repaymentReminderScreen() {
        rule.setContent { AndroidProjectTheme { RepaymentReminderScreen() } }
        assertTouchTargetsAtLeast48dp()
    }
}
