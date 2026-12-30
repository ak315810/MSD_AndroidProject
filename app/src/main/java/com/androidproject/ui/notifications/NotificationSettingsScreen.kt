package com.androidproject.ui.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.androidproject.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.androidproject.data.local.NotificationPreferences
import com.androidproject.data.local.NotificationSettings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current

    val notificationPreferences = remember {
        NotificationPreferences(context)
    }

    val settings by notificationPreferences.settings
        .collectAsStateWithLifecycle(
            initialValue = NotificationSettings()
        )

    val scope = rememberCoroutineScope()

    fun updateSettings(updatedSettings: NotificationSettings) {
        scope.launch {
            notificationPreferences.updateSettings(updatedSettings)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.notification_settings_title))
                },
                navigationIcon = {
                    androidx.compose.material3.IconButton(
                        onClick = onBackClick
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Text(
                text = stringResource(R.string.notification_settings_header),
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = stringResource(R.string.notification_settings_subtitle),
                style = MaterialTheme.typography.bodyMedium
            )

            HorizontalDivider()

            NotificationSettingRow(
                title = stringResource(R.string.setting_all_title),
                description = stringResource(R.string.setting_all_description),
                checked = settings.notificationsEnabled,
                onCheckedChange = { enabled ->
                    updateSettings(
                        settings.copy(notificationsEnabled = enabled)
                    )
                }
            )

            HorizontalDivider()

            Text(
                text = stringResource(R.string.notification_categories),
                style = MaterialTheme.typography.titleMedium
            )

            NotificationSettingRow(
                title = stringResource(R.string.setting_expenses_title),
                description = stringResource(R.string.setting_expenses_description),
                checked = settings.expensesEnabled,
                enabled = settings.notificationsEnabled,
                onCheckedChange = {
                    updateSettings(
                        settings.copy(expensesEnabled = it)
                    )
                }
            )

            NotificationSettingRow(
                title = stringResource(R.string.setting_payments_title),
                description = stringResource(R.string.setting_payments_description),
                checked = settings.paymentsEnabled,
                enabled = settings.notificationsEnabled,
                onCheckedChange = {
                    updateSettings(
                        settings.copy(paymentsEnabled = it)
                    )
                }
            )

            NotificationSettingRow(
                title = stringResource(R.string.setting_groups_title),
                description = stringResource(R.string.setting_groups_description),
                checked = settings.groupUpdatesEnabled,
                enabled = settings.notificationsEnabled,
                onCheckedChange = {
                    updateSettings(
                        settings.copy(groupUpdatesEnabled = it)
                    )
                }
            )

            NotificationSettingRow(
                title = stringResource(R.string.setting_reminders_title),
                description = stringResource(R.string.setting_reminders_description),
                checked = settings.remindersEnabled,
                enabled = settings.notificationsEnabled,
                onCheckedChange = {
                    updateSettings(
                        settings.copy(remindersEnabled = it)
                    )
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.lock_screen_privacy_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun NotificationSettingRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}
