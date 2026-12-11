package com.androidproject.data.remote

import com.androidproject.data.local.UserDao
import com.androidproject.data.local.UserEntity
import com.androidproject.data.security.PasswordHasher
import com.androidproject.domain.User
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

data class AuthResponse(
    val token: String,
    val user: User
)

class AuthApiException(val reason: Reason) : Exception(reason.name) {
    enum class Reason { INVALID_CREDENTIALS, EMAIL_TAKEN, WRONG_PASSWORD, UNAUTHORIZED }
}

// Stand-in for the real backend until we pick Firestore or a REST API. Accounts and session
// tokens are kept in the users table of our Room database, so they survive the app process
// being killed (Sprint 1 kept them in a map and every account was lost on restart).
class FakeAuthApi(
    private val userDao: UserDao,
    private val networkDelayMs: Long = 600
) {

    private val seedLock = Mutex()
    private var demoAccountsChecked = false

    suspend fun login(email: String, password: String): AuthResponse {
        delay(networkDelayMs)
        ensureDemoAccounts()
        val user = userDao.findByEmail(email.lowercase())
        if (user == null || !passwordMatches(user, password)) {
            throw AuthApiException(AuthApiException.Reason.INVALID_CREDENTIALS)
        }
        return createSession(user)
    }

    suspend fun register(name: String, email: String, password: String): AuthResponse {
        delay(networkDelayMs)
        ensureDemoAccounts()
        val key = email.lowercase()
        if (userDao.findByEmail(key) != null) {
            throw AuthApiException(AuthApiException.Reason.EMAIL_TAKEN)
        }
        val salt = PasswordHasher.newSalt()
        val user = UserEntity(
            id = UUID.randomUUID().toString(),
            name = name,
            email = key,
            passwordHash = PasswordHasher.hash(password, salt),
            passwordSalt = salt
        )
        userDao.insert(user)
        return createSession(user)
    }

    suspend fun updateName(token: String, newName: String): User {
        delay(networkDelayMs)
        val updated = userFor(token).copy(name = newName)
        userDao.updateWithMemberNames(updated)
        return updated.toUser()
    }

    suspend fun changePassword(token: String, currentPassword: String, newPassword: String) {
        delay(networkDelayMs)
        val user = userFor(token)
        if (!passwordMatches(user, currentPassword)) {
            throw AuthApiException(AuthApiException.Reason.WRONG_PASSWORD)
        }
        val salt = PasswordHasher.newSalt()
        userDao.update(
            user.copy(passwordHash = PasswordHasher.hash(newPassword, salt), passwordSalt = salt)
        )
    }

    suspend fun logout(token: String) {
        val user = userDao.findBySessionToken(PasswordHasher.hashToken(token)) ?: return
        userDao.update(user.copy(sessionTokenHash = null))
    }

    // Accounts used for the demo and the final evaluation, see DemoAccounts
    private suspend fun ensureDemoAccounts() = seedLock.withLock {
        if (demoAccountsChecked) return@withLock
        for (account in DemoAccounts.all) {
            if (userDao.findById(account.id) == null && userDao.findByEmail(account.email) == null) {
                val salt = PasswordHasher.newSalt()
                userDao.insert(
                    UserEntity(
                        id = account.id,
                        name = account.name,
                        email = account.email,
                        passwordHash = PasswordHasher.hash(account.password, salt),
                        passwordSalt = salt
                    )
                )
            }
        }
        demoAccountsChecked = true
    }

    private suspend fun createSession(user: UserEntity): AuthResponse {
        val token = UUID.randomUUID().toString()
        userDao.update(user.copy(sessionTokenHash = PasswordHasher.hashToken(token)))
        return AuthResponse(token, user.toUser())
    }

    private suspend fun userFor(token: String): UserEntity {
        return userDao.findBySessionToken(PasswordHasher.hashToken(token))
            ?: throw AuthApiException(AuthApiException.Reason.UNAUTHORIZED)
    }

    private fun passwordMatches(user: UserEntity, password: String): Boolean {
        val hash = user.passwordHash ?: return false
        val salt = user.passwordSalt ?: return false
        return PasswordHasher.matches(password, salt, hash)
    }

    private fun UserEntity.toUser() = User(id = id, name = name, email = email.orEmpty())
}
