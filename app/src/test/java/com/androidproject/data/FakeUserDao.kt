package com.androidproject.data

import com.androidproject.data.local.UserDao
import com.androidproject.data.local.UserEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

// In-memory version of the users table. Room itself needs a device, so the DAO is faked here
// and the real queries are covered by the instrumented UserDaoTest.
class FakeUserDao : UserDao {

    private val users = MutableStateFlow<Map<String, UserEntity>>(emptyMap())

    // userId -> name written to group_members, to check that renames reach the groups
    val memberNames = mutableMapOf<String, String>()

    val all: Collection<UserEntity> get() = users.value.values

    override suspend fun findById(userId: String): UserEntity? = users.value[userId]

    override suspend fun findByEmail(email: String): UserEntity? =
        users.value.values.firstOrNull { it.email == email }

    override suspend fun findBySessionToken(tokenHash: String): UserEntity? =
        users.value.values.firstOrNull { it.sessionTokenHash == tokenHash }

    override fun observeUsers(): Flow<List<UserEntity>> =
        users.map { map -> map.values.sortedBy { it.name.lowercase() } }

    override suspend fun insert(user: UserEntity) {
        check(user.id !in users.value) { "duplicate id ${user.id}" }
        check(user.email == null || findByEmail(user.email) == null) { "duplicate email" }
        users.value = users.value + (user.id to user)
    }

    override suspend fun update(user: UserEntity) {
        if (user.id in users.value) users.value = users.value + (user.id to user)
    }

    override suspend fun updateMemberNames(userId: String, name: String) {
        memberNames[userId] = name
    }
}
