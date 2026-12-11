package com.androidproject.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Every person the app knows about: registered accounts and people that were only added to a
// group by name. The second kind has no email or password, but still needs a row so that
// group_members and paidByUserId always point to a real user.
@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String? = null,
    val passwordHash: String? = null,
    val passwordSalt: String? = null,
    // only a hash of the session token is kept, same as we do with the password
    val sessionTokenHash: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
