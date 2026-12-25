package com.bettercaper.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

class SecureStorage(context: Context) {
    private val encrypted: SharedPreferences? = openEncrypted(context)
    val keystoreUnavailable: Boolean = encrypted == null

    /** Not encrypted. Holds host key fingerprints only, which are not secret. */
    private val plain: SharedPreferences =
        context.getSharedPreferences("bettercaper_fallback", Context.MODE_PRIVATE)

    /** Saved connections contain passwords and keys. Without a keystore they stay in memory. */
    @Volatile
    private var sessionConnections: String? = null

    init {
        removeUnencryptedConnections()
    }

    /** Version 1.0 wrote connections to the unencrypted file when the keystore was unavailable. */
    private fun removeUnencryptedConnections() {
        val leftover = plain.getString(KEY_CONNECTIONS, null) ?: return
        if (encrypted == null) {
            sessionConnections = leftover
        } else if (!encrypted.contains(KEY_CONNECTIONS)) {
            if (!encrypted.edit().putString(KEY_CONNECTIONS, leftover).commit()) return
        }
        plain.edit().remove(KEY_CONNECTIONS).commit()
    }

    private fun openEncrypted(context: Context): SharedPreferences? = try {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        EncryptedSharedPreferences.create(
            "bettercaper_secure",
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        android.util.Log.e("SecureStorage", "Keystore unavailable; connections will not be saved", e)
        null
    }

    fun getConnections(): String? =
        if (encrypted != null) encrypted.getString(KEY_CONNECTIONS, null) else sessionConnections

    fun putConnections(json: String) {
        if (encrypted != null) {
            encrypted.edit().putString(KEY_CONNECTIONS, json).apply()
        } else {
            sessionConnections = json
        }
    }

    fun getHostFingerprint(hostId: String): String? =
        encrypted?.getString("$KEY_HOST_PREFIX$hostId", null) ?: plain.getString("$KEY_HOST_PREFIX$hostId", null)

    fun putHostFingerprint(hostId: String, fp: String) =
        (encrypted ?: plain).edit().putString("$KEY_HOST_PREFIX$hostId", fp).apply()

    fun clearHostFingerprint(hostId: String) {
        encrypted?.edit()?.remove("$KEY_HOST_PREFIX$hostId")?.apply()
        plain.edit().remove("$KEY_HOST_PREFIX$hostId").apply()
    }

    companion object {
        private const val KEY_CONNECTIONS = "saved_connections"
        private const val KEY_HOST_PREFIX = "hostkey_"
    }
}
