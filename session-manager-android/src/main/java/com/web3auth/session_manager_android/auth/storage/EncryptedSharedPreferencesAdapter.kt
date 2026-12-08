package com.web3auth.session_manager_android.auth.storage

import android.content.Context
import com.web3auth.session_manager_android.storage.KeystoreEncryptedPrefs

class EncryptedSharedPreferencesAdapter(
    context: Context,
    prefsName: String
) : IStorageAdapter {
    private val prefs = KeystoreEncryptedPrefs(context.applicationContext, prefsName)

    override suspend fun get(key: String): String? {
        return try {
            prefs.getString(key, null)
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun set(key: String, value: String) {
        try {
            prefs.putString(key, value)
        } catch (_: Exception) {
            // Storage full or unavailable
        }
    }

    override suspend fun remove(key: String) {
        try {
            prefs.remove(key)
        } catch (_: Exception) {
            // Ignore
        }
    }
}
