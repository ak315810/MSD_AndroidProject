package com.androidproject.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.androidproject.R
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.rememberCoroutineScope
import com.androidproject.data.local.NotificationPreferences
import com.androidproject.data.local.NotificationRepository
import com.androidproject.data.local.NotificationRecord
import kotlinx.coroutines.launch

data class NotificationItem(
    val id: Int,
    val title: String,
    val message: String,
    val time: String,
    val icon: String,
    val isRead: Boolean = false
)

// The sketch has a gear icon (S13) and a "+" button (S12) on this screen, so both
// destinations are passed in from the nav graph
@Composable
fun NotificationsScreen(
    onSettingsClick: () -> Unit = {},
    onSendReminderClick: () -> Unit = {}
) {

    val context = LocalContext.current

    val notificationRepository = remember {
        NotificationRepository(context.applicationContext)
    }

    val notifications by notificationRepository
        .notifications
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val coroutineScope = rememberCoroutineScope()

    val displayedNotifications = notifications
        .sortedByDescending { it.id }

    val unreadCount = displayedNotifications.count { !it.isRead }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onSendReminderClick) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.send_reminder_cd))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.notifications_title),
                    style = MaterialTheme.typography.headlineMedium
                )
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.notification_settings_title)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pluralStringResource(R.plurals.unread_notifications, unreadCount, unreadCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )

                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            notificationRepository.markAllAsRead()
                        }
                    }
                ) {
                    Text(stringResource(R.string.mark_all_read))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = displayedNotifications,
                    key = { it.id }
                ) { notification ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!notification.isRead) {
                                    coroutineScope.launch {
                                        notificationRepository.markAsRead(notification.id)
                                    }
                                }
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (!notification.isRead)
                                MaterialTheme.colorScheme.secondaryContainer
                            else
                                MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surface,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = notification.icon,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = notification.title,
                                    style = MaterialTheme.typography.titleSmall
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = notification.message,
                                    style = MaterialTheme.typography.bodyMedium
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = notification.time,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }

                            if (!notification.isRead) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .background(
                                            MaterialTheme.colorScheme.primary,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
