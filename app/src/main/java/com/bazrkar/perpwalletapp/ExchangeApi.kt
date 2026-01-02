package com.bazrkar.perpwalletapp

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

// ---------- DTO ها ----------

data class MarketDto(
    val symbol: String,
    val base: String,
    val quote: String,
    val price: Double,
    val change24h: Double,
    val vol24h: Double? = null
)

data class BalanceDto(
    val symbol: String,
    val balance: Double
)

data class AuthResponseDto(
    val token: String,
    val email: String          // غیر nullable تا با AuthManager.saveAuth جور شود
)

// ---------- AI Support DTO ها ----------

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

    private const val BASE_URL = "http://10.124.122.243:8000"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    /**
     * توکن صرافی (نه کیف‌پول لوکال)
     */
    var authToken: String? = null

    // ---------- Auth (login / register) ----------

    private suspend fun authCall(
        endpoint: String,
        email: String,
        password: String
    ): AuthResponseDto = withContext(Dispatchers.IO) {
        val bodyMap = mapOf(
            "email" to email,
            "password" to password
        )
        val jsonBody = mapper.writeValueAsString(bodyMap)
        val body = jsonBody.toRequestBody(JSON)

        val request = Request.Builder()
            .url(endpoint)
            .post(body)
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val msg = resp.body?.string()
                throw IOException("HTTP ${resp.code}: $msg")
            }
            val bodyStr = resp.body?.string() ?: throw IOException("Empty body")
            mapper.readValue<AuthResponseDto>(bodyStr)
        }
    }

    suspend fun login(email: String, password: String): AuthResponseDto {
        val resp = authCall(
            endpoint = "$BASE_URL/api/auth/login.php",
            email = email,
            password = password
        )
        authToken = resp.token
        return resp
    }

    suspend fun register(email: String, password: String): AuthResponseDto {
        val resp = authCall(
            endpoint = "$BASE_URL/api/auth/register.php",
            email = email,
            password = password
        )
        authToken = resp.token
        return resp
    }

    // ---------- Markets ----------

    suspend fun getMarkets(): List<MarketDto> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$BASE_URL/api/markets.php")
            .get()
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val msg = resp.body?.string()
                throw IOException("HTTP ${resp.code}: $msg")
            }
            val bodyStr = resp.body?.string() ?: "[]"
            mapper.readValue<List<MarketDto>>(bodyStr)
        }
    }

    // ---------- Balances (حساب صرافی روی سرور) ----------

    suspend fun getBalances(): List<BalanceDto> = withContext(Dispatchers.IO) {
        val token = authToken ?: throw IOException("Not logged in")

        val request = Request.Builder()
            .url("$BASE_URL/api/account/balances.php")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val msg = resp.body?.string()
                throw IOException("HTTP ${resp.code}: $msg")
            }
            val bodyStr = resp.body?.string() ?: "[]"
            mapper.readValue<List<BalanceDto>>(bodyStr)
        }
    }

    // ---------- AI Support: ایجاد ترد ----------

    suspend fun createSupportThread(
        subject: String? = null,
        channel: String = "app"
    ): SupportThreadDto = withContext(Dispatchers.IO) {
        // فعلاً بدون لاگین و بدون Authorization کار می‌کنیم

        val bodyMap = mapOf(
            "subject" to subject,
            "channel" to channel,
            "language" to "fa"
        )
        val jsonBody = mapper.writeValueAsString(bodyMap)
        val body = jsonBody.toRequestBody(JSON)

        val request = Request.Builder()
            .url("$BASE_URL/api/v1/support/threads")
            .post(body)
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val msg = resp.body?.string()
                throw IOException("HTTP ${resp.code}: $msg")
            }
            val bodyStr = resp.body?.string() ?: throw IOException("Empty body")
            mapper.readValue<SupportThreadDto>(bodyStr)
        }
    }

    // ---------- AI Support: ارسال پیام و گرفتن جواب ----------

    suspend fun sendSupportMessage(
        threadId: Long,
        message: String
    ): SupportReplyDto = withContext(Dispatchers.IO) {
        // اینجا هم بدون Authorization چون سرور فعلاً لازم ندارد

        val bodyMap = mapOf("message" to message)
        val jsonBody = mapper.writeValueAsString(bodyMap)
        val body = jsonBody.toRequestBody(JSON)

        val request = Request.Builder()
            .url("$BASE_URL/api/v1/support/threads/$threadId/messages")
            .post(body)
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val msg = resp.body?.string()
                throw IOException("HTTP ${resp.code}: $msg")
            }
            val bodyStr = resp.body?.string() ?: throw IOException("Empty body")
            mapper.readValue<SupportReplyDto>(bodyStr)
        }
    }
}
