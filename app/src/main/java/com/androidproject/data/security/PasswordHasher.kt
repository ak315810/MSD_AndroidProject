package com.androidproject.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

// Passwords are never stored in plain text. PBKDF2 is slow on purpose, which makes guessing
// passwords from a stolen database expensive. Session tokens are random already, so a plain
// SHA-256 is enough for them.
object PasswordHasher {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 20_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    private val random = SecureRandom()

    fun newSalt(): String {
        val salt = ByteArray(SALT_BYTES)
        random.nextBytes(salt)
        return encode(salt)
    }

    fun hash(password: String, salt: String): String {
        val spec = PBEKeySpec(password.toCharArray(), decode(salt), ITERATIONS, KEY_LENGTH_BITS)
        try {
            return encode(SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded)
        } finally {
            spec.clearPassword()
        }
    }

    fun matches(password: String, salt: String, expectedHash: String): Boolean {
        // constant time comparison, so the check does not leak how many bytes were right
        return MessageDigest.isEqual(
            decode(hash(password, salt)),
            decode(expectedHash)
        )
    }

    fun hashToken(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
        return encode(digest)
    }

    private fun encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    private fun decode(text: String): ByteArray = Base64.getDecoder().decode(text)
}
