package com.bazrkar.perpwalletapp

import android.content.Context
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

@JsonIgnoreProperties(ignoreUnknown = true)
data class MarketDto(
    val id: Long? = null,
    val symbol: String,
    val base: String,
    val quote: String,
    val price: String,
    val change24h: String,
    val vol24h: String? = null
) {
    val change24hDouble: Double get() = change24h.toDoubleOrNull() ?: 0.0
}

@JsonIgnoreProperties(ignoreUnknown = true)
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
@JsonIgnoreProperties(ignoreUnknown = true)
data class HomeDataDto(
    val markets: List<MarketDto> = emptyList(),
    val me: UserDto? = null,
    val balances: List<BalanceDto> = emptyList()
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class WalletEntryDto(
    val id: Long? = null,
    val type: String? = null,
    val asset: String? = null,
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

// ------------------------ Orders DTOs ------------------------

@JsonIgnoreProperties(ignoreUnknown = true)
data class OrderDto(
    val id: Long? = null,
    val user_id: Long? = null,
    val market_id: Long? = null,
    val side: String? = null,     // buy | sell
    val type: String? = null,     // limit | market
    val price: String? = null,
    val amount: String? = null,
    val quote_amount: String? = null,
    val status: String? = null,   // open | filled | canceled | ...
    val filled: String? = null,
    val created_at: String? = null,
    val updated_at: String? = null,
    val meta: Any? = null
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class PaginatorDto<T>(
    val data: List<T> = emptyList()
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class OrderActionResultDto(
    val duplicate: Boolean? = null,
    val order: OrderDto? = null
)

object ExchangeApi {

    private val mapper = jacksonObjectMapper()
    private val JSON = "application/json; charset=utf-8".toMediaType()

    // Emulator -> host machine
    private const val BASE_URL_EMULATOR = "http://10.0.2.2:18080"

    // Real device -> adb reverse (requires: adb reverse tcp:18080 tcp:18080)
    private const val BASE_URL_DEVICE_ADB_REVERSE = "http://127.0.0.1:18080"

    @Volatile
    private var appContext: Context? = null

    /**
     * ✅ Must be called once (e.g. MainActivity.onCreate):
     * ExchangeApi.init(applicationContext)
     *
     * Used by UnauthorizedInterceptor to clear auth on HTTP 401.
     */
    fun init(ctx: Context) {
        appContext = ctx.applicationContext
    }

    @Volatile
    var authToken: String? = null

    @Volatile
    private var baseUrlOverride: String? = null

    /**
     * اگر خواستی از UI یا تنظیمات، URL رو دستی set کنی.
     * مثال:
     * setBaseUrlOverride("http://192.168.1.10:18080")
     * setBaseUrlOverride("http://192.168.1.10:18080/api")  // هم قابل قبول است
     */
    fun setBaseUrlOverride(url: String?) {
        baseUrlOverride = url?.trim()?.trimEnd('/')
    }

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

    /**
     * ✅ SSOT host normalizer:
     * - trailing / removed
     * - any trailing /api (even repeated) removed
     */
    private fun baseHost(): String {
        val override = baseUrlOverride
        var url = if (!override.isNullOrBlank()) {
            override
        } else {
            if (isProbablyEmulator()) BASE_URL_EMULATOR else BASE_URL_DEVICE_ADB_REVERSE
        }

        url = url.trim().trimEnd('/')

        // remove repeated /api suffixes (e.g. .../api or .../api/api)
        while (url.endsWith("/api", ignoreCase = true)) {
            url = url.removeSuffix("/api")
            url = url.trimEnd('/')
        }

        return url
    }

    /**
     * ✅ URL builder (anti /api/api, supports:
     * - baseHost without /api (preferred)
     * - override with /api or even /api/api (still ok)
     * - path with /api/... or without /api (both ok)
     * - non-api paths like /health will stay non-api
     */
    private fun buildUrl(path: String): String {
        val host = baseHost()

        var p = path.trim()
        if (!p.startsWith("/")) p = "/$p"

        // if path is explicitly non-api health endpoint etc, keep it raw
        if (p == "/health" || p.startsWith("/health/")) {
            return host + p
        }

        // normalize duplicated /api in path
        // e.g. /api/api/orders -> /api/orders
        while (p.startsWith("/api/api", ignoreCase = true)) {
            p = p.replaceFirst("/api/api", "/api", ignoreCase = true)
        }

        // if path already starts with /api -> just attach
        if (p == "/api" || p.startsWith("/api/", ignoreCase = true)) {
            return host + p
        }

        // otherwise, treat as api-relative and prepend /api
        return host + "/api" + p
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        // ✅ Interceptors
        .addInterceptor(CommonHeadersInterceptor { deviceName() })
        .addInterceptor(AuthTokenInterceptor { authToken })
        .addInterceptor(UnauthorizedInterceptor { appContext })
        .build()

    // ------------------------ low-level helpers ------------------------

    private suspend fun postJson(
        path: String,
        bodyMap: Map<String, Any?>,
        withAuth: Boolean = false
    ): String = withContext(Dispatchers.IO) {

        if (withAuth && authToken.isNullOrBlank()) {
            throw IOException("Not logged in")
        }

        val jsonBody = mapper.writeValueAsString(bodyMap)
        val body = jsonBody.toRequestBody(JSON)

        val url = buildUrl(path)

        val request = Request.Builder()
            .url(url)
            .post(body)
            .addHeader("Content-Type", "application/json")
            .build()

        client.newCall(request).execute().use { resp ->
            val bodyStr = resp.body?.string()
            if (!resp.isSuccessful) {
                throw IOException("HTTP ${resp.code} ${resp.message} @ $url: ${bodyStr ?: ""}".trim())
            }
            bodyStr ?: throw IOException("Empty body @ $url")
        }
    }

    private suspend fun getJson(path: String, withAuth: Boolean): String =
        withContext(Dispatchers.IO) {

            if (withAuth && authToken.isNullOrBlank()) {
                throw IOException("Not logged in")
            }

            val url = buildUrl(path)

            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            client.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string()
                if (!resp.isSuccessful) {
                    throw IOException("HTTP ${resp.code} ${resp.message} @ $url: ${bodyStr ?: ""}".trim())
                }
                bodyStr ?: throw IOException("Empty body @ $url")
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
            ),
            withAuth = false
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
            ),
            withAuth = false
        )

        val env = mapper.readValue<ApiEnvelopeDto<AuthDataDto>>(bodyStr)
        if (!env.success || env.data == null) throw IOException(env.error?.message ?: "Register failed")

        authToken = env.data.token
        return AuthResponseDto(token = env.data.token, email = env.data.user.email)
    }

    // ------------------------ public ------------------------

    suspend fun getMarkets(): List<MarketDto> {
        val bodyStr = getJson(path = "/api/markets", withAuth = false)
        return mapper.readValue<List<MarketDto>>(bodyStr)
    }

    /**
     * اگر توکن داشته باشیم، me + balances هم میاد.
     */
    suspend fun getHome(): HomeDataDto {
        val token = authToken
        val bodyStr = if (!token.isNullOrBlank()) {
            getJson(path = "/api/home", withAuth = true)
        } else {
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

    // ------------------------ orders (spot) ------------------------

    suspend fun getOpenOrders(
        marketId: Long? = null,
        perPage: Int = 20
    ): List<OrderDto> {
        val q = buildString {
            append("/api/orders?status=open")
            if (marketId != null) append("&market_id=").append(marketId)
            append("&per_page=").append(perPage.coerceIn(1, 100))
        }

        val bodyStr = getJson(path = q, withAuth = true)
        val env = mapper.readValue<ApiEnvelopeDto<PaginatorDto<OrderDto>>>(bodyStr)
        if (!env.success || env.data == null) throw IOException(env.error?.message ?: "Failed to load orders")
        return env.data.data
    }

    suspend fun placeLimitOrder(
        marketId: Long,
        side: String, // buy | sell
        amount: String,
        price: String,
        clientOrderId: String? = null,
        idempotencyKey: String? = null
    ): OrderActionResultDto {
        val bodyStr = postJson(
            path = "/api/orders",
            bodyMap = mapOf(
                "market_id" to marketId,
                "side" to side,
                "type" to "limit",
                "amount" to amount,
                "price" to price,
                "client_order_id" to clientOrderId,
                "idempotency_key" to idempotencyKey
            ),
            withAuth = true
        )
        val env = mapper.readValue<ApiEnvelopeDto<OrderActionResultDto>>(bodyStr)
        if (!env.success || env.data == null) throw IOException(env.error?.message ?: "Place order failed")
        return env.data
    }

    suspend fun placeMarketBuy(
        marketId: Long,
        quoteAmount: String, // required for market buy
        clientOrderId: String? = null,
        idempotencyKey: String? = null
    ): OrderActionResultDto {
        val bodyStr = postJson(
            path = "/api/orders",
            bodyMap = mapOf(
                "market_id" to marketId,
                "side" to "buy",
                "type" to "market",
                "quote_amount" to quoteAmount,
                "client_order_id" to clientOrderId,
                "idempotency_key" to idempotencyKey
            ),
            withAuth = true
        )
        val env = mapper.readValue<ApiEnvelopeDto<OrderActionResultDto>>(bodyStr)
        if (!env.success || env.data == null) throw IOException(env.error?.message ?: "Place market buy failed")
        return env.data
    }

    suspend fun placeMarketSell(
        marketId: Long,
        amount: String, // required for market sell
        clientOrderId: String? = null,
        idempotencyKey: String? = null
    ): OrderActionResultDto {
        val bodyStr = postJson(
            path = "/api/orders",
            bodyMap = mapOf(
                "market_id" to marketId,
                "side" to "sell",
                "type" to "market",
                "amount" to amount,
                "client_order_id" to clientOrderId,
                "idempotency_key" to idempotencyKey
            ),
            withAuth = true
        )
        val env = mapper.readValue<ApiEnvelopeDto<OrderActionResultDto>>(bodyStr)
        if (!env.success || env.data == null) throw IOException(env.error?.message ?: "Place market sell failed")
        return env.data
    }

    suspend fun cancelOrder(orderId: Long): OrderActionResultDto {
        val bodyStr = postJson(
            path = "/api/orders/$orderId/cancel",
            bodyMap = emptyMap(),
            withAuth = true
        )
        val env = mapper.readValue<ApiEnvelopeDto<OrderActionResultDto>>(bodyStr)
        if (!env.success || env.data == null) throw IOException(env.error?.message ?: "Cancel failed")
        return env.data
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
            ),
            withAuth = false
        )
        return mapper.readValue<SupportThreadDto>(bodyStr)
    }

    suspend fun sendSupportMessage(
        threadId: Long,
        message: String
    ): SupportReplyDto {
        val bodyStr = postJson(
            path = "/api/v1/support/threads/$threadId/messages",
            bodyMap = mapOf("message" to message),
            withAuth = false
        )
        return mapper.readValue<SupportReplyDto>(bodyStr)
    }
}