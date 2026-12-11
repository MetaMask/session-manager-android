package com.web3auth.session_manager_android.storage

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * SharedPreferences values encrypted with AES-GCM keys stored in AndroidKeyStore.
 *
 * Replaces `androidx.security:security-crypto`. Existing EncryptedSharedPreferences
 * files cannot be decrypted by this store; [resolvePrefsName] writes new data to a
 * `_v2` file when a legacy security-crypto file is present so the old blob is left
 * untouched for a possible future migrator.
 */
internal class KeystoreEncryptedPrefs(
    context: Context,
    requestedPrefsName: String
) {
    private val prefs: SharedPreferences
    private val secretKey: SecretKey

    init {
        val prefsName = resolvePrefsName(context, requestedPrefsName)
        prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        secretKey = getOrCreateKey(KEY_ALIAS_PREFIX + prefsName)
    }

    fun getString(key: String, default: String? = null): String? {
        val packed = prefs.getString(key, null) ?: return default
        return try {
            decrypt(packed)
        } catch (_: Exception) {
            default
        }
    }

    fun putString(key: String, value: String) {
        prefs.edit().putString(key, encrypt(value)).commit()
    }

    fun remove(key: String) {
        prefs.edit().remove(key).commit()
    }

    fun keys(): Set<String> = prefs.all.keys

    private fun getOrCreateKey(alias: String): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        val existing = keyStore.getEntry(alias, null) as? KeyStore.SecretKeyEntry
        if (existing != null) {
            return existing.secretKey
        }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val packed = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, packed, 0, iv.size)
        System.arraycopy(ciphertext, 0, packed, iv.size, ciphertext.size)
        return Base64.encodeToString(packed, Base64.NO_WRAP)
    }

    private fun decrypt(packedBase64: String): String {
        val packed = Base64.decode(packedBase64, Base64.NO_WRAP)
        require(packed.size > GCM_IV_SIZE) { "ciphertext too short" }
        val iv = packed.copyOfRange(0, GCM_IV_SIZE)
        val ciphertext = packed.copyOfRange(GCM_IV_SIZE, packed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    companion object {
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val KEY_ALIAS_PREFIX = "w3a_prefs_"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_SIZE = 12
        private const val GCM_TAG_BITS = 128
        private const val LEGACY_KEYSET = "__androidx_security_crypto_encrypted_prefs_key_keyset__"
        private const val V2_SUFFIX = "_v2"

        fun resolvePrefsName(context: Context, requestedName: String): String {
            val existing = context.getSharedPreferences(requestedName, Context.MODE_PRIVATE)
            return if (existing.contains(LEGACY_KEYSET)) {
                requestedName + V2_SUFFIX
            } else {
                requestedName
            }
        }
    }
}
