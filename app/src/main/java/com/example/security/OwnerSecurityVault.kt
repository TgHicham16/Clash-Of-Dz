package com.example.security

import android.content.Context
import android.util.Base64
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Cryptographic Owner Vault Passphrase Lock for Clash of DZ.
 *
 * Protects Owner-only encryption & security controls behind a user-chosen secret passphrase:
 * - Zero hardcoded secrets or default PINs in source code.
 * - Uses PBKDF2WithHmacSHA256 (120,000 iterations + 128-bit random salt) to verify the passphrase.
 * - Uses constant-time comparison [MessageDigest.isEqual] to prevent timing side-channels.
 * - Enforces brute-force lockout (5 consecutive failed attempts -> 60s cooldown).
 * - Derives a dedicated AES-256-GCM key from the Owner's passphrase to seal/unseal protected vault data.
 * - Syncs only the salted hash & verifier token to Firestore `/owner_security/vault_lock`
 *   (strictly owner-only in firestore.rules).
 */
object OwnerSecurityVault {
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val MAX_ATTEMPTS = 5
    private const val LOCKOUT_DURATION_MS = 60_000L

    private const val PREF_SALT = "owner_vault_salt_v1"
    private const val PREF_HASH = "owner_vault_hash_v1"
    private const val PREF_SEAL = "owner_vault_encrypted_seal_v1"
    private const val PREF_FAILED_ATTEMPTS = "owner_vault_failed_attempts"
    private const val PREF_LOCKOUT_UNTIL = "owner_vault_lockout_until"

    private const val SEAL_PLAINTEXT_MAGIC = "CLASH_OF_DZ_OWNER_VAULT_VERIFIED_V1"

    data class VaultLockStatus(
        val isConfigured: Boolean,
        val lockoutRemainingSec: Long = 0L
    )

    private fun deriveKeyBytes(passphrase: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encryptWithDerivedKey(keyBytes: ByteArray, plaintext: String): String {
        val iv = ByteArray(GCM_IV_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(keyBytes, "AES"),
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptWithDerivedKey(keyBytes: ByteArray, encoded: String): String? {
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_BYTES) return null
            val iv = combined.copyOfRange(0, GCM_IV_BYTES)
            val ciphertext = combined.copyOfRange(GCM_IV_BYTES, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(keyBytes, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv)
            )
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun getLockoutRemainingSeconds(context: Context): Long {
        val until = SecureVault.getEncryptedPref(context, PREF_LOCKOUT_UNTIL)?.toLongOrNull() ?: 0L
        val remainingMs = until - System.currentTimeMillis()
        return if (remainingMs > 0L) (remainingMs + 999L) / 1000L else 0L
    }

    /**
     * Checks both cloud `/owner_security/vault_lock` and local encrypted vault to determine
     * whether the Owner has already claimed their secret encryption passphrase.
     */
    suspend fun loadLockStatus(context: Context, db: FirebaseFirestore): VaultLockStatus {
        val lockoutSec = getLockoutRemainingSeconds(context)
        val remoteSnap = runCatching {
            db.collection("owner_security").document("vault_lock").get().await()
        }.getOrNull()

        if (remoteSnap != null && remoteSnap.exists()) {
            val salt = remoteSnap.getString("saltBase64").orEmpty()
            val hash = remoteSnap.getString("hashBase64").orEmpty()
            val seal = remoteSnap.getString("encryptedSeal").orEmpty()
            if (salt.isNotBlank() && hash.isNotBlank()) {
                SecureVault.putEncryptedPref(context, PREF_SALT, salt)
                SecureVault.putEncryptedPref(context, PREF_HASH, hash)
                if (seal.isNotBlank()) {
                    SecureVault.putEncryptedPref(context, PREF_SEAL, seal)
                }
                return VaultLockStatus(isConfigured = true, lockoutRemainingSec = lockoutSec)
            }
        }
        val localHash = SecureVault.getEncryptedPref(context, PREF_HASH).orEmpty()
        return VaultLockStatus(isConfigured = localHash.isNotBlank(), lockoutRemainingSec = lockoutSec)
    }

    /**
     * First-time setup (or passphrase rotation once unlocked): hashes the Owner's chosen secret
     * with PBKDF2-HMAC-SHA256 + random salt and seals a cryptographic verifier with AES-256-GCM.
     */
    suspend fun setupOwnerPassphrase(
        context: Context,
        db: FirebaseFirestore,
        ownerEmail: String,
        newPassphrase: String
    ): Result<Unit> {
        val trimmed = newPassphrase.trim()
        if (trimmed.length < 6 || trimmed.length > 64) {
            return Result.failure(IllegalArgumentException("Passphrase must be 6 to 64 characters."))
        }
        return runCatching {
            val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
            val derived = deriveKeyBytes(trimmed, salt)
            val hashDigest = MessageDigest.getInstance("SHA-256").digest(derived)
            val sealCiphertext = encryptWithDerivedKey(derived, SEAL_PLAINTEXT_MAGIC)
            derived.fill(0)

            val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
            val hashB64 = Base64.encodeToString(hashDigest, Base64.NO_WRAP)

            SecureVault.putEncryptedPref(context, PREF_SALT, saltB64)
            SecureVault.putEncryptedPref(context, PREF_HASH, hashB64)
            SecureVault.putEncryptedPref(context, PREF_SEAL, sealCiphertext)
            SecureVault.putEncryptedPref(context, PREF_FAILED_ATTEMPTS, "0")
            SecureVault.putEncryptedPref(context, PREF_LOCKOUT_UNTIL, "0")

            db.collection("owner_security").document("vault_lock").set(
                mapOf(
                    "ownerEmail" to ownerEmail.trim().lowercase(),
                    "saltBase64" to saltB64,
                    "hashBase64" to hashB64,
                    "encryptedSeal" to sealCiphertext,
                    "iterations" to ITERATIONS.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Unit
        }
    }

    /**
     * Verifies the Owner's passphrase using constant-time digest comparison and AES-GCM seal decryption.
     * Tracks failed attempts and triggers a 60s lockout after 5 wrong tries.
     */
    fun verifyPassphrase(context: Context, candidate: String): Boolean {
        if (getLockoutRemainingSeconds(context) > 0L) return false
        val saltB64 = SecureVault.getEncryptedPref(context, PREF_SALT).orEmpty()
        val storedHashB64 = SecureVault.getEncryptedPref(context, PREF_HASH).orEmpty()
        val storedSeal = SecureVault.getEncryptedPref(context, PREF_SEAL).orEmpty()
        if (saltB64.isBlank() || storedHashB64.isBlank()) return false

        val ok = try {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val storedHash = Base64.decode(storedHashB64, Base64.NO_WRAP)
            val derived = deriveKeyBytes(candidate.trim(), salt)
            try {
                val computedHash = MessageDigest.getInstance("SHA-256").digest(derived)
                val hashMatches = MessageDigest.isEqual(storedHash, computedHash)
                val sealMatches = if (storedSeal.isNotBlank()) {
                    decryptWithDerivedKey(derived, storedSeal) == SEAL_PLAINTEXT_MAGIC
                } else {
                    true
                }
                hashMatches && sealMatches
            } finally {
                derived.fill(0)
            }
        } catch (_: Exception) {
            false
        }

        if (ok) {
            SecureVault.putEncryptedPref(context, PREF_FAILED_ATTEMPTS, "0")
            SecureVault.putEncryptedPref(context, PREF_LOCKOUT_UNTIL, "0")
        } else {
            val fails = (SecureVault.getEncryptedPref(context, PREF_FAILED_ATTEMPTS)?.toIntOrNull() ?: 0) + 1
            if (fails >= MAX_ATTEMPTS) {
                SecureVault.putEncryptedPref(context, PREF_FAILED_ATTEMPTS, "0")
                SecureVault.putEncryptedPref(
                    context,
                    PREF_LOCKOUT_UNTIL,
                    (System.currentTimeMillis() + LOCKOUT_DURATION_MS).toString()
                )
            } else {
                SecureVault.putEncryptedPref(context, PREF_FAILED_ATTEMPTS, fails.toString())
            }
        }
        return ok
    }
}
