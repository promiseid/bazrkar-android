package com.bazrkar.perpwalletapp

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object AuthManager {

    private const val PREF_NAME = "secure_auth_prefs"
    private const val KEY_EMAIL = "email"
    private const val KEY_TOKEN = "token"

    private fun encryptedPrefs(ctx: Context) =
        EncryptedSharedPreferences.create(
            ctx,
            PREF_NAME,
            MasterKey.Builder(ctx)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

    fun saveAuth(ctx: Context, email: String, token: String) {
        encryptedPrefs(ctx).edit()
            .putString(KEY_EMAIL, email)
            .putString(KEY_TOKEN, token)
            .apply()

        // حافظه runtime هم sync شود
        ExchangeApi.authToken = token
    }

    fun getToken(ctx: Context): String? =
        encryptedPrefs(ctx).getString(KEY_TOKEN, null)

    fun getEmail(ctx: Context): String? =
        encryptedPrefs(ctx).getString(KEY_EMAIL, null)

    fun clear(ctx: Context) {
        encryptedPrefs(ctx).edit().clear().apply()
        ExchangeApi.authToken = null
    }
}