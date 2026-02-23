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

// ======================= DTOs =======================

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

// ======================= Core =======================

object ExchangeApi {

    private val mapper = jacksonObjectMapper()
    private val JSON = "application/json; charset=utf-8".toMediaType()

    /**
     * 🔐 SSOT:
     * این BASE فقط host:port است، نه /api
     * ما خودمان همیشه /api را کنترل می‌کنیم.
     */
    private const val BASE_EMULATOR = "http://10.0.2.2:18080"
    private const val BASE_DEVICE_ADB = "http://127.0.0.1:18080"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    @Volatile
    var authToken: String? = null

    @Volatile
    private var baseUrlOverride: String? = null

    fun setBaseUrlOverride(url: String?) {
        baseUrlOverride = url?.trim()?.trimEnd('/')
    }

    private fun bearer(token: String) = "Bearer $token"

    private fun deviceName(): String {
        val model = (Build.MODEL ?: "android").take(60)
        return "android-$model"
    }

    private fun isEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT ?: ""
        val model = Build.MODEL ?: ""
        return fingerprint.startsWith("generic")
                || model.contains("Emulator", true)
                || model.contains("Android SDK built for", true)
    }

    /**
     * 🎯 همیشه فقط host را برمی‌گرداند (بدون /api)
     */
    private fun baseHost(): String {
        val override = baseUrlOverride
        val base = if (!override.isNullOrBlank()) {
            override
        } else {
            if (isEmulator()) BASE_EMULATOR else BASE_DEVICE_ADB
        }

        return base.trim()
            .removeSuffix("/")
            .removeSuffix("/api")   // حتی اگر کسی اشتباه override داد
    }

    /**
     * 🔥 همیشه /api را خودمان اضافه می‌کنیم.
     * هیچ‌وقت دوبار تکرار نمی‌شود.
     */
    private fun buildUrl(path: String): String {
        val host = baseHost()

        var p = path.trim()
        if (!p.startsWith("/")) p = "/$p"

        // اگر path با /api شروع شده، حذف کن چون ما خودمان اضافه می‌کنیم
        if (p.startsWith("/api/")) {
            p = p.removePrefix("/api")
        }

        return "$host/api$p"
    }

    // ======================= HTTP =======================

    private suspend fun postJson(
        path: String,
        bodyMap: Map<String, Any?>,
        withAuth: Boolean
    ): String = withContext(Dispatchers.IO) {

        val body = mapper.writeValueAsString(bodyMap).toRequestBody(JSON)
        val url = buildUrl(path)

        val builder = Request.Builder()
            .url(url)
            .post(body)
            .addHeader("Accept", "application/json")
            .addHeader("Content-Type", "application/json")
            .addHeader("User-Agent", deviceName())

        if (withAuth) {
            val token = authToken ?: throw IOException("Not logged in")
            builder.addHeader("Authorization", bearer(token))
        }

        client.newCall(builder.build()).execute().use { resp ->
            val bodyStr = resp.body?.string()
            if (!resp.isSuccessful) {
                throw IOException("HTTP ${resp.code} @ $url: ${bodyStr ?: ""}")
            }
            bodyStr ?: throw IOException("Empty body @ $url")
        }
    }

    private suspend fun getJson(path: String, withAuth: Boolean): String =
        withContext(Dispatchers.IO) {

            val url = buildUrl(path)

            val builder = Request.Builder()
                .url(url)
                .get()
                .addHeader("Accept", "application/json")
                .addHeader("User-Agent", deviceName())

            if (withAuth) {
                val token = authToken ?: throw IOException("Not logged in")
                builder.addHeader("Authorization", bearer(token))
            }

            client.newCall(builder.build()).execute().use { resp ->
                val bodyStr = resp.body?.string()
                if (!resp.isSuccessful) {
                    throw IOException("HTTP ${resp.code} @ $url: ${bodyStr ?: ""}")
                }
                bodyStr ?: throw IOException("Empty body @ $url")
            }
        }

    // ======================= AUTH =======================

    suspend fun login(email: String, password: String): String {
        val bodyStr = postJson(
            path = "/auth/login",
            bodyMap = mapOf(
                "email" to email,
                "password" to password,
                "device_name" to deviceName()
            ),
            withAuth = false
        )

        val env = mapper.readValue<ApiEnvelopeDto<Map<String, Any>>>(bodyStr)
        if (!env.success) throw IOException(env.error?.message ?: "Login failed")

        val token = env.data?.get("token")?.toString()
            ?: throw IOException("Token missing")

        authToken = token
        return token
    }

    suspend fun getOpenOrders(): String {
        return getJson("/orders?status=open", withAuth = true)
    }
}