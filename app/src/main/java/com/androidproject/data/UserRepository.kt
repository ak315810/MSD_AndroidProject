package com.androidproject.data

import com.androidproject.data.local.UserDao
import com.androidproject.domain.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Read-only lookups for screens that only have a user id, e.g. "Paid by" in the expense list
class UserRepository(private val userDao: UserDao) {

    // id -> name, so a list can resolve all its ids with one map lookup each
    fun observeUserNames(): Flow<Map<String, String>> =
        userDao.observeUsers().map { users -> users.associate { it.id to it.name } }

    suspend fun findUser(userId: String): User? =
        userDao.findById(userId)?.let { User(id = it.id, name = it.name, email = it.email.orEmpty()) }
}
