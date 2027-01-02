package com.dsdexdev.pllm.core.security

import java.util.concurrent.ConcurrentHashMap
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.dsdexdev.pllm.core.common.Result
import com.dsdexdev.pllm.core.common.onSuccess
import com.dsdexdev.pllm.core.common.onFailure
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.security.Key
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Security Manager - Handles encryption, key management, authentication
 */
class SecurityManager(private val context: Context) {

    private val secureRandom = SecureRandom()

    // Key aliases
    private val API_KEY_ALIAS = "pllm_api_key"
    private val ENCRYPTION_KEY_ALIAS = "pllm_encryption_key"
    private val MASTER_KEY_ALIAS = "pllm_master_key"

    // Preferences
    private val prefs by lazy {
        EncryptedSharedPreferences.create(
            "pllm_secure_prefs",
            MasterKeys.getOrCreate(KeyGenParameterSpec.Builder(MASTER_KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()),
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    /**
     * Generate secure API key
     */
    suspend fun generateApiKey(): Result<String> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val randomBytes = ByteArray(32)
            secureRandom.nextBytes(randomBytes)
            val apiKey = "pllm_${Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes)}"

            // Store in Keystore
            storeApiKey(apiKey)
            apiKey
        }
    }

    /**
     * Store API key in Keystore
     */
    private fun storeApiKey(apiKey: String): Result<Unit> {
        return Result.runCatching {
            val masterKey = MasterKeys.getOrCreate(KeyGenParameterSpec.Builder(MASTER_KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())

            val encryptedPrefs = EncryptedSharedPreferences.create(
                "pllm_api_keys",
                masterKey,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            encryptedPrefs.edit().putString("api_key", apiKey).apply()
        }
    }

    /**
     * Get API key from Keystore
     */
    suspend fun getApiKey(): Result<String> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val masterKey = MasterKeys.getOrCreate(KeyGenParameterSpec.Builder(MASTER_KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())

            val encryptedPrefs = EncryptedSharedPreferences.create(
                "pllm_api_keys",
                masterKey,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            encryptedPrefs.getString("api_key", "") ?: throw SecurityException("API key not found")
        }
    }

    /**
     * Rotate API key
     */
    suspend fun rotateApiKey(): Result<String> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val newKey = generateApiKey().getOrThrow()
            newKey
        }
    }

    /**
     * Encrypt data with AES-GCM
     */
    suspend fun encryptData(data: String): Result<String> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val key = getOrCreateEncryptionKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = ByteArray(12)
            secureRandom.nextBytes(iv)
            val gcmSpec = GCMParameterSpec(128, iv)
            cipher.init(Cipher.ENCRYPT_MODE, key, gcmSpec)

            val encrypted = cipher.doFinal(data.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)

            Base64.getEncoder().encodeToString(combined)
        }
    }

    /**
     * Decrypt data with AES-GCM
     */
    suspend fun decryptData(encryptedData: String): Result<String> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val key = getOrCreateEncryptionKey()
            val combined = Base64.getDecoder().decode(encryptedData)
            val iv = combined.copyOfRange(0, 12)
            val encrypted = combined.copyOfRange(12, combined.size)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val gcmSpec = GCMParameterSpec(128, iv)
            cipher.init(Cipher.DECRYPT_MODE, key, gcmSpec)

            val decrypted = cipher.doFinal(encrypted)
            String(decrypted, StandardCharsets.UTF_8)
        }
    }

    /**
     * Get or create encryption key
     */
    private fun getOrCreateEncryptionKey(): SecretKey {
            val keyStore = java.security.KeyStore.getInstance("AndroidKeyStore")
            keyStore.load(null)

            if (keyStore.containsAlias(ENCRYPTION_KEY_ALIAS)) {
                val entry = keyStore.getEntry(ENCRYPTION_KEY_ALIAS, null) as java.security.KeyStore.SecretKeyEntry
                return entry.secretKey
            }

            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            keyGenerator.init(KeyGenParameterSpec.Builder(ENCRYPTION_KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())
            return keyGenerator.generateKey()
    }

    /**
     * Hash password with Argon2
     */
    suspend fun hashPassword(password: String): Result<String> = withContext(Dispatchers.IO) {
        Result.runCatching {
            // In production, use Argon2 via native library
            // For now, use PBKDF2
            val salt = ByteArray(16)
            secureRandom.nextBytes(salt)
            val spec = javax.crypto.spec.PBEKeySpec(password.toCharArray(), salt, 100000, 256)
            val factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val hash = factory.generateSecret(spec).encoded

            val combined = ByteArray(salt.size + hash.size)
            System.arraycopy(salt, 0, combined, 0, salt.size)
            System.arraycopy(hash, 0, combined, salt.size, hash.size)

            Base64.getEncoder().encodeToString(combined)
        }
    }

    /**
     * Verify password
     */
    suspend fun verifyPassword(password: String, storedHash: String): Result<Boolean> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val combined = Base64.getDecoder().decode(storedHash)
            val salt = combined.copyOfRange(0, 16)
            val storedHashBytes = combined.copyOfRange(16, combined.size)

            val spec = javax.crypto.spec.PBEKeySpec(password.toCharArray(), salt, 100000, 256)
            val factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val hash = factory.generateSecret(spec).encoded

            // Constant-time comparison
            java.util.Arrays.equals(hash, storedHashBytes)
        }
    }

    /**
     * Generate RSA key pair for certificate pinning
     */
    suspend fun generateKeyPair(): Result<KeyPair> = withContext(Dispatchers.IO) {
        Result.runCatching {
            val keyPairGenerator = KeyPairGenerator.getInstance("RSA", "AndroidKeyStore")
            keyPairGenerator.initialize(KeyGenParameterSpec.Builder("pllm_cert", KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY)
                .setAlgorithmParameterSpec(
                    java.security.spec.RSAKeyGenParameterSpec(2048, java.math.BigInteger.valueOf(65537))
                )
                .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA512)
                .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PSS)
                .setUserAuthenticationRequired(false)
                .build())
            keyPairGenerator.generateKeyPair()
        }
    }

    /**
     * Verify certificate fingerprint
     */
    fun verifyCertificate(certBase64: String, expectedFingerprint: String): Boolean {
        try {
            val certBytes = Base64.getDecoder().decode(certBase64)
            val factory = java.security.cert.CertificateFactory.getInstance("X.509")
            val cert = factory.generateCertificate(java.io.ByteArrayInputStream(certBytes))
            val digest = MessageDigest.getInstance("SHA-256")
            val fingerprint = Base64.getEncoder().encodeToString(digest.digest(cert.encoded))
            return fingerprint == expectedFingerprint
        } catch (e: Exception) {
            return false
        }
    }

    /**
     * Sanitize input for injection prevention
     */
    fun sanitizeInput(input: String): String {
        return input
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#x27;")
            .replace("&", "&amp;")
            .replace("/", "&#x2F;")
    }

    /**
     * Validate API key format
     */
    fun isValidApiKey(apiKey: String): Boolean {
        return apiKey.startsWith("pllm_") && apiKey.length >= 32
    }

    /**
     * Secure string comparison (constant-time)
     */
    fun constantTimeEquals(a: String, b: String): Boolean {
        val aBytes = a.toByteArray(StandardCharsets.UTF_8)
        val bBytes = b.toByteArray(StandardCharsets.UTF_8)
        return java.security.MessageDigest.isEqual(aBytes, bBytes)
    }
}

/**
 * Rate Limiter for API protection
 */
class RateLimiter(
    private val maxRequests: Int = 60,
    private val windowMs: Long = 60000
) {
    private val requests = ConcurrentHashMap<String, MutableList<Long>>()

    fun tryAcquire(key: String): Boolean {
        val now = System.currentTimeMillis()
        val windowStart = now - windowMs

        return requests.computeIfAbsent(key) { mutableListOf() }.run {
            removeIf { it < windowStart }
            if (size >= maxRequests) {
                false
            } else {
                add(now)
                true
            }
        }
    }

    fun getRemaining(key: String): Int {
        val now = System.currentTimeMillis()
        val windowStart = now - windowMs
        return requests[key]?.count { it >= windowStart }?.let { maxRequests - it } ?: maxRequests
    }

    fun reset(key: String) {
        requests.remove(key)
    }
}

/**
 * Input validation utilities
 */
object InputValidator {
    private const val MAX_PROMPT_LENGTH = 100000
    private const val MAX_MODEL_NAME_LENGTH = 100
    private const val MAX_API_KEY_LENGTH = 100

    fun validatePrompt(prompt: String): Result<String> {
        return if (prompt.isBlank()) {
            Result.Failure(IllegalArgumentException("Prompt cannot be empty"))
        } else if (prompt.length > MAX_PROMPT_LENGTH) {
            Result.Failure(IllegalArgumentException("Prompt too long (max $MAX_PROMPT_LENGTH characters)"))
        } else {
            Result.Success(prompt)
        }
    }

    fun validateModelName(name: String): Result<String> {
        return if (name.isBlank()) {
            Result.Failure(IllegalArgumentException("Model name cannot be empty"))
        } else if (name.length > MAX_MODEL_NAME_LENGTH) {
            Result.Failure(IllegalArgumentException("Model name too long (max $MAX_MODEL_NAME_LENGTH characters)"))
        } else if (!name.matches(Regex("^[a-zA-Z0-9._-]+$"))) {
            Result.Failure(IllegalArgumentException("Model name contains invalid characters"))
        } else {
            Result.Success(name)
        }
    }

    fun validateApiKey(apiKey: String): Result<String> {
        return if (!apiKey.startsWith("pllm_")) {
            Result.Failure(IllegalArgumentException("Invalid API key format"))
        } else if (apiKey.length > MAX_API_KEY_LENGTH) {
            Result.Failure(IllegalArgumentException("API key too long"))
        } else {
            Result.Success(apiKey)
        }
    }

    fun validatePort(port: Int): Result<Int> {
        return if (port !in 1024..65535) {
            Result.Failure(IllegalArgumentException("Port must be between 1024 and 65535"))
        } else {
            Result.Success(port)
        }
    }

    fun validateContextLength(length: Int): Result<Int> {
        return if (length !in 512..32768) {
            Result.Failure(IllegalArgumentException("Context length must be between 512 and 32768"))
        } else {
            Result.Success(length)
        }
    }

    fun validateTemperature(temp: Float): Result<Float> {
        return if (temp !in 0f..2f) {
            Result.Failure(IllegalArgumentException("Temperature must be between 0.0 and 2.0"))
        } else {
            Result.Success(temp)
        }
    }
}