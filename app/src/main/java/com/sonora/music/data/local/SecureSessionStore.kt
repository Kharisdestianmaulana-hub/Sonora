package com.sonora.music.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Encrypted local storage for Google / Spotify session cookies (REQ-SEC-001).
 */
@Singleton
class SecureSessionStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "sonora_secure_sessions",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    fun saveSpotifyCookie(spDc: String) {
        prefs.edit().putString(KEY_SPOTIFY_SP_DC, spDc.trim()).apply()
    }

    fun getSpotifyCookie(): String? = prefs.getString(KEY_SPOTIFY_SP_DC, null)?.takeIf { it.isNotBlank() }

    fun saveGoogleCookie(cookie: String) {
        prefs.edit().putString(KEY_GOOGLE_COOKIE, cookie.trim()).apply()
    }

    fun getGoogleCookie(): String? = prefs.getString(KEY_GOOGLE_COOKIE, null)?.takeIf { it.isNotBlank() }

    fun saveGoogleAccountName(name: String) {
        prefs.edit().putString(KEY_GOOGLE_ACCOUNT_NAME, name.trim()).apply()
    }

    fun getGoogleAccountName(): String? =
        prefs.getString(KEY_GOOGLE_ACCOUNT_NAME, null)?.takeIf { it.isNotBlank() }

    fun clearAllSessions() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_SPOTIFY_SP_DC = "spotify_sp_dc"
        const val KEY_GOOGLE_COOKIE = "google_ytm_cookie"
        const val KEY_GOOGLE_ACCOUNT_NAME = "google_account_name"
    }
}
