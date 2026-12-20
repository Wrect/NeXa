package com.nexa.app.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object LocalKeystoreCrypto {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "nexa_local_notes_aes256_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX = "nexa_ks_v1:"
    private const val GCM_TAG_BITS = 128
    private const val MAX_CACHE_SIZE = 512

    @Volatile
    private var cachedKey: SecretKey? = null

    private val decryptCache = ConcurrentHashMap<String, String>()

    private fun getOrCreateKey(): SecretKey {
        cachedKey?.let { return it }
        synchronized(this) {
            cachedKey?.let { return it }
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) {
                cachedKey = existing
                return existing
            }
            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            keyGenerator.init(spec)
            val created = keyGenerator.generateKey()
            cachedKey = created
            return created
        }
    }

    fun encrypt(plaintext: String): String {
        if (plaintext.isEmpty()) return ""
        if (plaintext.startsWith(PREFIX)) return plaintext
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val ctB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
            val encoded = "$PREFIX$ivB64:$ctB64"
            cachePut(encoded, plaintext)
            encoded
        } catch (_: Exception) {
            plaintext
        }
    }

    fun decrypt(stored: String): String {
        if (stored.isEmpty() || !stored.startsWith(PREFIX)) return stored
        decryptCache[stored]?.let { return it }
        return try {
            val payload = stored.removePrefix(PREFIX)
            val sepIndex = payload.indexOf(':')
            if (sepIndex <= 0) return ""
            val iv = Base64.decode(payload.substring(0, sepIndex), Base64.NO_WRAP)
            val ciphertext = Base64.decode(payload.substring(sepIndex + 1), Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plainBytes = cipher.doFinal(ciphertext)
            val plaintext = String(plainBytes, StandardCharsets.UTF_8)
            cachePut(stored, plaintext)
            plaintext
        } catch (_: Exception) {
            ""
        }
    }

    private fun cachePut(key: String, value: String) {
        if (decryptCache.size >= MAX_CACHE_SIZE) {
            decryptCache.clear()
        }
        decryptCache[key] = value
    }

    fun clearCache() {
        decryptCache.clear()
    }
}
