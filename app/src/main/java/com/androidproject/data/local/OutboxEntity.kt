package com.androidproject.data.local

import androidx.room.Entity

@Entity(
    tableName = "outbox",
    primaryKeys = ["entityType", "entityId"]
)
data class OutboxEntity(
    val entityType: String = TYPE_EXPENSE,
    val entityId: String,
    val action: String = ACTION_UPSERT,
    val attempts: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_EXPENSE = "EXPENSE"
        const val TYPE_GROUP = "GROUP"
        const val TYPE_MEMBER = "MEMBER"

        const val ACTION_UPSERT = "UPSERT"
        const val ACTION_DELETE = "DELETE"
    }
}