package com.bazrkar.perpwalletapp

import android.content.Context

/**
 * مدیریت توکن و ایمیل حساب صرافی (سمت سرور)
 */
object AuthManager {

    private const val PREF_NAME = "exchange_auth_prefs"
    private const val KEY_TOKEN = "token"
    private const val KEY_EMAIL = "email"

    private fun prefs(ctx: Context) =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun saveAuth(ctx: Context, email: String, token: String) {
        prefs(ctx).edit()
            .putString(KEY_EMAIL, email)
            .putString(KEY_TOKEN, token)
            .apply()
    }

    fun getToken(ctx: Context): String? =
        prefs(ctx).getString(KEY_TOKEN, null)

    fun getEmail(ctx: Context): String? =
        prefs(ctx).getString(KEY_EMAIL, null)

    fun clear(ctx: Context) {
        prefs(ctx).edit().clear().apply()
    }
}
