
package com.androidproject.data.local


import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.notificationDataStore by preferencesDataStore(
    name = "notification_preferences"
)

class NotificationPreferences(
    private val context: Context
) {

    private object Keys {
        val notificationsEnabled = booleanPreferencesKey("notifications_enabled")
        val expensesEnabled = booleanPreferencesKey("expenses_enabled")
        val paymentsEnabled = booleanPreferencesKey("payments_enabled")
        val groupUpdatesEnabled = booleanPreferencesKey("group_updates_enabled")
        val remindersEnabled = booleanPreferencesKey("reminders_enabled")
    }

    private object NotificationReadKeys {
        val readNotificationIds = androidx.datastore.preferences.core.stringSetPreferencesKey(
            "read_notification_ids"
        )
    }

    val readNotificationIds: Flow<Set<String>> =
        context.notificationDataStore.data.map { preferences ->
            preferences[NotificationReadKeys.readNotificationIds] ?: emptySet()
        }

    suspend fun markAsRead(notificationId: String) {
        context.notificationDataStore.edit { preferences ->
            val currentReadIds =
                preferences[NotificationReadKeys.readNotificationIds] ?: emptySet()

            preferences[NotificationReadKeys.readNotificationIds] =
                currentReadIds + notificationId
        }
    }

    suspend fun markAllAsRead(notificationIds: Set<String>) {
        context.notificationDataStore.edit { preferences ->
            val currentReadIds =
                preferences[NotificationReadKeys.readNotificationIds] ?: emptySet()

            preferences[NotificationReadKeys.readNotificationIds] =
                currentReadIds + notificationIds
        }
    }

    val settings: Flow<NotificationSettings> =
        context.notificationDataStore.data.map { preferences ->
            NotificationSettings(
                notificationsEnabled = preferences[Keys.notificationsEnabled] ?: true,
                expensesEnabled = preferences[Keys.expensesEnabled] ?: true,
                paymentsEnabled = preferences[Keys.paymentsEnabled] ?: true,
                groupUpdatesEnabled = preferences[Keys.groupUpdatesEnabled] ?: true,
                remindersEnabled = preferences[Keys.remindersEnabled] ?: true
            )
        }

    suspend fun updateSettings(settings: NotificationSettings) {
        context.notificationDataStore.edit { preferences ->
            preferences[Keys.notificationsEnabled] = settings.notificationsEnabled
            preferences[Keys.expensesEnabled] = settings.expensesEnabled
            preferences[Keys.paymentsEnabled] = settings.paymentsEnabled
            preferences[Keys.groupUpdatesEnabled] = settings.groupUpdatesEnabled
            preferences[Keys.remindersEnabled] = settings.remindersEnabled
        }
    }
}

data class NotificationSettings(
    val notificationsEnabled: Boolean = true,
    val expensesEnabled: Boolean = true,
    val paymentsEnabled: Boolean = true,
    val groupUpdatesEnabled: Boolean = true,
    val remindersEnabled: Boolean = true
)