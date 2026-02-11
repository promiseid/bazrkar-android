package com.bazrkar.perpwalletapp

import android.os.Build
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ApiErrorDto(
    val code: String? = null,
    val message: String? = null,
    val details: Any? = null
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class ApiEnvelopeDto<T>(
    val success: Boolean,
    val data: T? = null,
    val error: ApiErrorDto? = null
)

data class MarketDto(
    val symbol: String,
    val base: String,
    val quote: String,
    val price: String,
    val change24h: String,
    val vol24h: String? = null
) {
    val change24hDouble: Double get() = change24h.toDoubleOrNull() ?: 0.0
}

data class BalanceDto(
    val asset_id: Long? = null,
    val symbol: String,
    val balance: String,
    val locked: String? = null
)

data class BalancesDataDto(
    val balances: List<BalanceDto> = emptyList()
)

data class UserDto(
    val id: Long,
    val name: String,
    val email: String
)

data class AuthDataDto(
    val message: String? = null,
    val user: UserDto,
    val token: String,
    val token_type: String? = null
)

data class AuthResponseDto(
    val token: String,
    val email: String
)

/**
 * /api/home response (backend):
 * success:true,
 * data:{
 *   markets:[...],
 *   me:{...}?,          // only when Authorization Bearer token is provided
 *   balances:[...]?     // only when Authorization Bearer token is provided
 * }
 */
data class HomeDataDto(
    val markets: List<MarketDto> = emptyList(),
    val me: UserDto? = null,
    val balances: List<BalanceDto> = emptyList()
)

data class WalletEntryDto(
    val id: Long? = null,
    val type: String? = null,       // deposit | withdraw | trade | ...
    val asset: String? = null,      // e.g. USDT
    val amount: String? = null,
    val created_at: String? = null,
    val meta: Any? = null
)

data class WalletEntriesDataDto(
    val entries: List<WalletEntryDto> = emptyList()
)

data class SupportThreadDto(
    val id: Long,
    val status: String,
    val subject: String? = null,
    val language: String? = null
)

data class SupportMessageDto(
    val id: Long,
    val sender_type: String, // "user" | "ai" | "agent"
    val message: String,
    val created_at: String? = null
)

data class SupportReplyDto(
    val user_message: SupportMessageDto,
    val ai_message: SupportMessageDto
)

object ExchangeApi {

    private val mapper = jacksonObjectMapper()
    private val JSON = "application/json; charset=utf-8".toMediaType()

    // ✅ Emulator -> host machine
    private const val BASE_URL_EMULATOR = "http://10.0.2.2:18080"

    // ✅ Real device -> adb reverse (requires: adb reverse tcp:18080 tcp:18080)
    private const val BASE_URL_DEVICE_ADB_REVERSE = "http://127.0.0.1:18080"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true) // ✅ helps flaky networks / port-forward reconnects
        .build()

    @Volatile
    var authToken: String? = null

    @Volatile
    private var baseUrlOverride: String? = null

    /**
     * اگر خواستی از UI یا تنظیمات، URL رو دستی set کنی.
     * مثال: setBaseUrlOverride("http://192.168.1.10:18080")
     */
    fun setBaseUrlOverride(url: String?) {
        baseUrlOverride = url?.trim()?.trimEnd('/')
    }

    private fun bearerHeader(token: String) = "Bearer $token"

    private fun deviceName(): String {
        val model = (Build.MODEL ?: "android").take(60)
        return "android-$model"
    }

    private fun isProbablyEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT ?: ""
        val model = Build.MODEL ?: ""
        val manufacturer = Build.MANUFACTURER ?: ""
        return fingerprint.startsWith("generic")
                || fingerprint.lowercase().contains("emulator")
                || model.contains("Emulator", ignoreCase = true)
                || model.contains("Android SDK built for", ignoreCase = true)
                || manufacturer.contains("Genymotion", ignoreCase = true)
    }

    private fun baseUrl(): String {
        val override = baseUrlOverride
        val url = if (!override.isNullOrBlank()) {
            override
        } else {
            if (isProbablyEmulator()) BASE_URL_EMULATOR else BASE_URL_DEVICE_ADB_REVERSE
        }
        return url.trim().trimEnd('/')
    }

    // ------------------------ low-level helpers ------------------------

    private suspend fun postJson(path: String, bodyMap: Map<String, Any?>): String =
        withContext(Dispatchers.IO) {

            val jsonBody = mapper.writeValueAsString(bodyMap)
            val body = jsonBody.toRequestBody(JSON)

            val request = Request.Builder()
                .url("${baseUrl()}$path")
                .post(body)
                .addHeader("Accept", "application/json")
                .addHeader("Content-Type", "application/json")
                .addHeader("User-Agent", deviceName())
                .build()

            client.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string()
                if (!resp.isSuccessful) {
                    // ✅ show better error text
                    throw IOException("HTTP ${resp.code} ${resp.message}: ${bodyStr ?: ""}".trim())
                }
                bodyStr ?: throw IOException("Empty body")
            }
        }

    private suspend fun getJson(path: String, withAuth: Boolean): String =
        withContext(Dispatchers.IO) {
            val builder = Request.Builder()
                .url("${baseUrl()}$path")
                .get()
                .addHeader("Accept", "application/json")
                .addHeader("User-Agent", deviceName())

            if (withAuth) {
                val token = authToken ?: throw IOException("Not logged in")
                builder.addHeader("Authorization", bearerHeader(token))
            }

            val request = builder.build()

            client.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string()
                if (!resp.isSuccessful) {
                    throw IOException("HTTP ${resp.code} ${resp.message}: ${bodyStr ?: ""}".trim())
                }
                bodyStr ?: throw IOException("Empty body")
            }
        }

    // ------------------------ auth ------------------------

    suspend fun login(email: String, password: String): AuthResponseDto {
        val bodyStr = postJson(
            path = "/api/auth/login",
            bodyMap = mapOf(
                "email" to email,
                "password" to password,
                "device_name" to deviceName()
            )
        )

        val env = mapper.readValue<ApiEnvelopeDto<AuthDataDto>>(bodyStr)
        if (!env.success || env.data == null) throw IOException(env.error?.message ?: "Login failed")

        authToken = env.data.token
        return AuthResponseDto(token = env.data.token, email = env.data.user.email)
    }

    suspend fun register(email: String, password: String): AuthResponseDto {
        val name = email.substringBefore("@").ifBlank { "user" }

        val bodyStr = postJson(
            path = "/api/auth/register",
            bodyMap = mapOf(
                "name" to name,
                "email" to email,
                "password" to password,
                "device_name" to deviceName()
            )
        )

        val env = mapper.readValue<ApiEnvelopeDto<AuthDataDto>>(bodyStr)
        if (!env.success || env.data == null) throw IOException(env.error?.message ?: "Register failed")

        authToken = env.data.token
        return AuthResponseDto(token = env.data.token, email = env.data.user.email)
    }

    // ------------------------ public ------------------------

    suspend fun getMarkets(): List<MarketDto> {
        val bodyStr = getJson(path = "/api/markets", withAuth = false)
        return mapper.readValue(bodyStr)
    }

    /**
     * اگر توکن داشته باشیم، me + balances هم میاد.
     */
    suspend fun getHome(): HomeDataDto {
        val token = authToken
        val bodyStr = if (!token.isNullOrBlank()) {
            // with auth header
            getJson(path = "/api/home", withAuth = true)
        } else {
            // public home (markets only)
            getJson(path = "/api/home", withAuth = false)
        }

        val env = mapper.readValue<ApiEnvelopeDto<HomeDataDto>>(bodyStr)
        if (!env.success || env.data == null) {
            throw IOException(env.error?.message ?: "Failed to load home")
        }
        return env.data
    }

    // ------------------------ wallet ------------------------

    suspend fun getBalances(): List<BalanceDto> {
        val bodyStr = getJson(path = "/api/wallet/balances", withAuth = true)
        val env = mapper.readValue<ApiEnvelopeDto<BalancesDataDto>>(bodyStr)
        if (!env.success || env.data == null) {
            throw IOException(env.error?.message ?: "Failed to load balances")
        }
        return env.data.balances
    }

    suspend fun getWalletEntries(): List<WalletEntryDto> {
        val bodyStr = getJson(path = "/api/wallet/entries", withAuth = true)
        val env = mapper.readValue<ApiEnvelopeDto<WalletEntriesDataDto>>(bodyStr)
        if (!env.success || env.data == null) {
            throw IOException(env.error?.message ?: "Failed to load wallet entries")
        }
        return env.data.entries
    }

    // ------------------------ support ------------------------

    suspend fun createSupportThread(
        subject: String? = null,
        channel: String = "app"
    ): SupportThreadDto {
        val bodyStr = postJson(
            path = "/api/v1/support/threads",
            bodyMap = mapOf(
                "subject" to subject,
                "channel" to channel,
                "language" to "fa"
            )
        )
        return mapper.readValue(bodyStr)
    }

    suspend fun sendSupportMessage(
        threadId: Long,
        message: String
    ): SupportReplyDto {
        val bodyStr = postJson(
            path = "/api/v1/support/threads/$threadId/messages",
            bodyMap = mapOf("message" to message)
        )
        return mapper.readValue(bodyStr)
    }
}
