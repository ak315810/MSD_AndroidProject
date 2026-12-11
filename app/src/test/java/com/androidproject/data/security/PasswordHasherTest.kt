package com.androidproject.data.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test
    fun samePassword_withDifferentSalt_givesDifferentHash() {
        val first = PasswordHasher.hash("password123", PasswordHasher.newSalt())
        val second = PasswordHasher.hash("password123", PasswordHasher.newSalt())

        assertNotEquals(first, second)
    }

    @Test
    fun matches_onlyForTheRightPassword() {
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash("password123", salt)

        assertTrue(PasswordHasher.matches("password123", salt, hash))
        assertFalse(PasswordHasher.matches("password124", salt, hash))
    }

    @Test
    fun tokenHash_isStableAndHidesTheToken() {
        val token = "3f1c9a52-token"

        assertTrue(PasswordHasher.hashToken(token) == PasswordHasher.hashToken(token))
        assertFalse(PasswordHasher.hashToken(token).contains(token))
    }
}
