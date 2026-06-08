package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

object SecurityHelper {
    // Generates a secure random 16-byte salt
    fun generateSalt(): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(16)
        random.nextBytes(salt)
        return salt
    }

    // Hashes a passcode securely using SHA-256 with a random salt
    fun hashPin(pin: String, salt: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        val hashedBytes = md.digest(pin.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hashedBytes, Base64.NO_WRAP)
    }

    // Securely verifies the nominee PIN against the stored hash and base64 salt
    fun verifyPin(pin: String, storedHash: String, saltBase64: String): Boolean {
        return try {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val candidateHash = hashPin(pin, salt)
            candidateHash == storedHash
        } catch (e: Exception) {
            false
        }
    }
}
