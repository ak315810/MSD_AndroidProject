
package com.androidproject.ui.notifications


import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.androidproject.R
import com.androidproject.data.local.NotificationPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class NotificationType {
    EXPENSE,
    PAYMENT,
    GROUP_UPDATE,
    REMINDER
}

class NotificationHelper(
    private val context: Context
) {

    companion object {
        const val CHANNEL_ID = "expense_notifications"

        private val scope = CoroutineScope(
            SupervisorJob() + Dispatchers.IO
        )
    }

    private val preferences =
        NotificationPreferences(context.applicationContext)

    fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            }

            val manager = context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }

    fun showNotification(
        id: Int,
        title: String,
        message: String,
        type: NotificationType = NotificationType.REMINDER
    ) {
        scope.launch {
            val settings = preferences.settings.first()

            if (!settings.notificationsEnabled) return@launch

            val enabled = when (type) {
                NotificationType.EXPENSE -> settings.expensesEnabled
                NotificationType.PAYMENT -> settings.paymentsEnabled
                NotificationType.GROUP_UPDATE -> settings.groupUpdatesEnabled
                NotificationType.REMINDER -> settings.remindersEnabled
            }

            if (!enabled) return@launch

            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return@launch
            }

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .build()

            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }
}
