
package com.androidproject.data.local


import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.notificationItemsDataStore by preferencesDataStore(
    name = "notification_items"
)

data class NotificationRecord(
    val id: Int,
    val title: String,
    val message: String,
    val time: String,
    val icon: String,
    val isRead: Boolean = false
)

class NotificationRepository(context: Context) {

    private val dataStore = context.notificationItemsDataStore

    private val notificationsKey =
        stringPreferencesKey("notifications")

    val notifications: Flow<List<NotificationRecord>> =
        dataStore.data.map { preferences ->
            deserialize(preferences[notificationsKey] ?: "[]")
        }

    suspend fun addNotification(notification: NotificationRecord) {
        dataStore.edit { preferences ->
            val current = deserialize(
                preferences[notificationsKey] ?: "[]"
            )

            val updated = current.filterNot {
                it.id == notification.id
            } + notification

            preferences[notificationsKey] = serialize(updated)
        }
    }

    suspend fun markAsRead(id: Int) {
        dataStore.edit { preferences ->
            val current = deserialize(
                preferences[notificationsKey] ?: "[]"
            )

            val updated = current.map {
                if (it.id == id) it.copy(isRead = true) else it
            }

            preferences[notificationsKey] = serialize(updated)
        }
    }

    suspend fun markAllAsRead() {
        dataStore.edit { preferences ->
            val current = deserialize(
                preferences[notificationsKey] ?: "[]"
            )

            preferences[notificationsKey] =
                serialize(current.map { it.copy(isRead = true) })
        }
    }

    private fun serialize(
        notifications: List<NotificationRecord>
    ): String {
        val array = JSONArray()

        notifications.forEach { notification ->
            array.put(
                JSONObject().apply {
                    put("id", notification.id)
                    put("title", notification.title)
                    put("message", notification.message)
                    put("time", notification.time)
                    put("icon", notification.icon)
                    put("isRead", notification.isRead)
                }
            )
        }

        return array.toString()
    }

    private fun deserialize(json: String): List<NotificationRecord> {
        return try {
            val array = JSONArray(json)

            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)

                NotificationRecord(
                    id = item.getInt("id"),
                    title = item.getString("title"),
                    message = item.getString("message"),
                    time = item.getString("time"),
                    icon = item.getString("icon"),
                    isRead = item.optBoolean("isRead", false)
                )
            }
        } catch (exception: Exception) {
            emptyList()
        }
    }
}
