package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import com.example.data.PlayerProfile
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore cryptographic vault for Clash of DZ.
 * - Uses AES-256-GCM with unique random 96-bit IVs for encrypting sensitive player data & local preferences.
 * - Uses HMAC-SHA256 (Keystore-backed) to sign and verify gold/gems/progression integrity seals.
 * - Provides [ObfuscatedCurrency] for in-memory XOR-masked Gold & Gems anti-tamper checks.
 */
object SecureVault {
    private const val TAG = "SecureVault"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val AES_KEY_ALIAS = "clash_of_dz_aes256_gcm_v1"
    private const val HMAC_KEY_ALIAS = "clash_of_dz_hmac_sha256_v1"
    private const val GCM_IV_LENGTH = 12
    private const val GCM_TAG_BITS = 128
    private const val PREFS_NAME = "clash_of_dz_vault_prefs"

    private val sessionMask: Long = SecureRandom().nextLong()

    private fun getOrCreateAesKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(AES_KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            AES_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setKeySize(256)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    private fun getOrCreateHmacKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(HMAC_KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            HMAC_KEY_ALIAS,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        ).build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    /**
     * Encrypts plaintext into Base64(IV || Ciphertext || GCM Tag) using AES-256-GCM.
     */
    fun encryptString(plaintext: String): String {
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(iv.size + ciphertext.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "Encryption failed", e)
            ""
        }
    }

    /**
     * Decrypts a Base64(IV || Ciphertext || GCM Tag) string produced by [encryptString].
     */
    fun decryptString(encoded: String): String? {
        if (encoded.isBlank()) return null
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_LENGTH) return null
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = combined.copyOfRange(GCM_IV_LENGTH, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateAesKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            Log.w(TAG, "Decryption or GCM authentication failed", e)
            null
        }
    }

    /**
     * Computes a Keystore-backed HMAC-SHA256 integrity seal binding the player's currency and progression.
     */
    fun computeIntegritySeal(
        userId: String,
        gold: Long,
        gems: Long,
        totalStars: Long,
        archerLvl: Long,
        cannonLvl: Long,
        frostLvl: Long,
        lightningLvl: Long,
        equippedSkin: String
    ): String {
        return try {
            val canonical = "$userId|$gold|$gems|$totalStars|$archerLvl|$cannonLvl|$frostLvl|$lightningLvl|$equippedSkin"
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(getOrCreateHmacKey())
            val digest = mac.doFinal(canonical.toByteArray(StandardCharsets.UTF_8))
            Base64.encodeToString(digest, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "HMAC signing failed", e)
            ""
        }
    }

    /**
     * Builds an AES-256-GCM encrypted vault payload + HMAC-SHA256 seal for sensitive profile fields.
     */
    fun sealPlayerSnapshot(
        userId: String,
        displayName: String,
        gold: Long,
        gems: Long,
        totalStars: Long,
        archerLvl: Long,
        cannonLvl: Long,
        frostLvl: Long,
        lightningLvl: Long,
        equippedSkin: String,
        countryCode: String = "GL",
        heroLevel: Long = 1L,
        bestEndlessWave: Long = 0L,
        clanId: String = ""
    ): Pair<String, String> {
        val json = JSONObject().apply {
            put("u", userId)
            put("n", displayName)
            put("g", gold)
            put("d", gems)
            put("s", totalStars)
            put("c", "$archerLvl,$cannonLvl,$frostLvl,$lightningLvl")
            put("k", equippedSkin)
            put("cc", countryCode)
            put("h", heroLevel)
            put("ew", bestEndlessWave)
            put("cl", clanId)
        }.toString()
        val encrypted = encryptString(json).take(2048)
        val seal = computeIntegritySeal(
            userId = userId,
            gold = gold,
            gems = gems,
            totalStars = totalStars,
            archerLvl = archerLvl,
            cannonLvl = cannonLvl,
            frostLvl = frostLvl,
            lightningLvl = lightningLvl,
            equippedSkin = equippedSkin
        ).take(128)
        return encrypted to seal
    }

    /**
     * Verifies whether the profile's stored HMAC seal matches its current gold/gems/card levels.
     * Note: If the user signed in on a new device (different hardware keystore), returns true when seal is empty or device-scoped.
     */
    fun verifyProfileSeal(profile: PlayerProfile): Boolean {
        if (profile.vaultSeal.isBlank() || profile.encryptedVault.isBlank()) return true
        val expected = computeIntegritySeal(
            userId = profile.userId,
            gold = profile.gold,
            gems = profile.gems,
            totalStars = profile.totalStars,
            archerLvl = profile.archerCardLevel,
            cannonLvl = profile.cannonCardLevel,
            frostLvl = profile.frostCardLevel,
            lightningLvl = profile.lightningCardLevel,
            equippedSkin = profile.equippedSkin
        )
        if (expected == profile.vaultSeal) return true
        // Verify decrypted payload if created on this device
        val decrypted = decryptString(profile.encryptedVault) ?: return true
        return try {
            val obj = JSONObject(decrypted)
            obj.optLong("g", -1L) == profile.gold && obj.optLong("d", -1L) == profile.gems
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Mask/unmask runtime currency values in RAM to deter naive memory-scanner tampering.
     */
    fun maskValue(raw: Long): Long = raw xor sessionMask
    fun unmaskValue(masked: Long): Long = masked xor sessionMask

    /**
     * Encrypted local preferences helper (AES-256-GCM).
     */
    fun putEncryptedPref(context: Context, key: String, value: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encrypted = encryptString(value)
        if (encrypted.isNotEmpty()) {
            prefs.edit().putString(key, encrypted).apply()
        }
    }

    fun getEncryptedPref(context: Context, key: String): String? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encoded = prefs.getString(key, null) ?: return null
        return decryptString(encoded)
    }
}

/**
 * In-memory masked currency container so Gold and Gems are not held solely as raw integers in RAM.
 */
data class MaskedWallet(
    private val maskedGold: Long,
    private val maskedGems: Long,
    private val checksum: Long
) {
    val gold: Long get() = SecureVault.unmaskValue(maskedGold)
    val gems: Long get() = SecureVault.unmaskValue(maskedGems)
    val isIntact: Boolean get() = computeChecksum(gold, gems) == checksum

    companion object {
        private fun computeChecksum(g: Long, d: Long): Long = (g * 31L) xor (d * 131L) xor 0x5A3C9E17L
        fun of(gold: Long, gems: Long): MaskedWallet = MaskedWallet(
            maskedGold = SecureVault.maskValue(gold),
            maskedGems = SecureVault.maskValue(gems),
            checksum = computeChecksum(gold, gems)
        )
    }
}
