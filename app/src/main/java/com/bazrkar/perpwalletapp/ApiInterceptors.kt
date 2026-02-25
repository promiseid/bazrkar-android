package com.bazrkar.perpwalletapp

import android.content.Context
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds common headers for every request.
 * - Accept: application/json
 * - User-Agent: android-<model>
 */
class CommonHeadersInterceptor(
    private val userAgentProvider: () -> String
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request().newBuilder()
            .header("Accept", "application/json")
            .header("User-Agent", userAgentProvider())
            .build()
        return chain.proceed(req)
    }
}

/**
 * Attaches Authorization header automatically if token exists.
 */
class AuthTokenInterceptor(
    private val tokenProvider: () -> String?
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()?.trim()?.takeIf { it.isNotBlank() }
        val req = if (token != null) {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            chain.request()
        }
        return chain.proceed(req)
    }
}

/**
 * If backend returns 401, clear local auth (EncryptedSharedPreferences) + runtime token.
 * This makes UI go back to Login on next recomposition.
 */
class UnauthorizedInterceptor(
    private val appContextProvider: () -> Context?
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val resp = chain.proceed(chain.request())
        if (resp.code == 401) {
            try {
                appContextProvider()?.let { ctx ->
                    AuthManager.clear(ctx)
                }
            } catch (_: Throwable) {
                // ignore
            }
        }
        return resp
    }
}