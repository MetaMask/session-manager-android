package com.web3auth.session_manager_android.storage

import android.content.Context

class EncryptedPrefsStorage(
    context: Context,
    prefsName: String
) : SimpleStorage {
    private val prefs = KeystoreEncryptedPrefs(context, prefsName)

    override fun getItem(key: String): String? {
        return prefs.getString(key, null)
    }

    override fun setItem(key: String, value: String) {
        prefs.putString(key, value)
    }

    override fun removeItem(key: String) {
        prefs.remove(key)
    }

    override fun keys(): Set<String> {
        return prefs.keys()
    }
}
