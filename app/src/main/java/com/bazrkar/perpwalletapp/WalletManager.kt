@file:Suppress("SpellCheckingInspection")

package com.bazrkar.perpwalletapp

import android.content.Context
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.web3j.crypto.Credentials
import org.web3j.crypto.Keys
import org.web3j.crypto.Wallet
import org.web3j.crypto.WalletFile
import org.web3j.crypto.ECKeyPair
import java.math.BigInteger
import java.security.MessageDigest

/**
 * چند کیف روی یک دستگاه:
 * - هر پسورد = یک کیف جدا.
 * - اگر با یک پسورد قبلاً کیف ساخته شده، با همان پسورد دوباره Create/Import نمی‌گذارد.
 */
object WalletManager {

    private const val PREFS = "secure_wallet_prefs"
    private const val KEY_CURRENT_ADDRESS = "current_wallet_address"
    private const val KEY_PIN_HASH = "app_pin_sha256"

    private val mapper by lazy { jacksonObjectMapper() }

    private fun masterKey(ctx: Context): MasterKey =
        MasterKey.Builder(ctx)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

    private fun encryptedPrefs(ctx: Context) =
        EncryptedSharedPreferences.create(
            ctx,
            PREFS,
            masterKey(ctx),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

    private fun requireStrongPassword(password: String) {
        require(password.length >= 8) { "پسورد ضعیف است (حداقل ۸ کاراکتر)." }
    }

    /** از روی پسورد یک تگ کوتاه می‌سازیم (هش) تا پسورد را مستقیم ذخیره نکنیم. */
    private fun passwordTag(password: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(password.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(16)
    }

    private fun keyWalletJson(tag: String) = "wallet_json_$tag"
    private fun keyWalletAddress(tag: String) = "wallet_address_$tag"

    /** نرمال‌سازی و چک فرمت پرایویت‌کی (۶۴ کاراکتر hex). */
    private fun normalizePrivateKey(input: String): BigInteger {
        val cleaned = input.trim()
            .removePrefix("0x")
            .removePrefix("0X")

        require(cleaned.matches(Regex("[0-9a-fA-F]{64}"))) {
            "فرمت پرایویت‌کی اشتباه است؛ باید ۶۴ کاراکتر hex باشد."
        }
        return BigInteger(cleaned, 16)
    }

    // ======================
    // مدیریت PIN اپ
    // ======================

    private fun hashPin(pin: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(("PIN:" + pin).toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hasPin(ctx: Context): Boolean =
        encryptedPrefs(ctx).contains(KEY_PIN_HASH)

    fun setPin(ctx: Context, pin: String) {
        require(pin.length >= 4) { "PIN باید حداقل ۴ رقم باشد." }
        val prefs = encryptedPrefs(ctx)
        val hash = hashPin(pin)
        prefs.edit {
            putString(KEY_PIN_HASH, hash)
        }
    }

    fun verifyPin(ctx: Context, pin: String): Boolean {
        val prefs = encryptedPrefs(ctx)
        val stored = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val hash = hashPin(pin)
        return stored == hash
    }

    fun clearPin(ctx: Context) {
        val prefs = encryptedPrefs(ctx)
        prefs.edit {
            remove(KEY_PIN_HASH)
        }
    }

    // ======================
    // مدیریت کیف‌ها
    // ======================

    /** ساخت کیف جدید (کلید رندوم) برای این پسورد. */
    suspend fun createAndStore(ctx: Context, password: String): String =
        withContext(Dispatchers.IO) {
            requireStrongPassword(password)

            val prefs = encryptedPrefs(ctx)
            val tag = passwordTag(password)

            // برای این پسورد قبلاً کیف داریم
            if (prefs.contains(keyWalletJson(tag))) {
                error("با این پسورد قبلاً یک کیف ساخته‌ای. پسورد جدید انتخاب کن.")
            }

            val keyPair = Keys.createEcKeyPair()
            val walletFile: WalletFile = Wallet.createLight(password, keyPair)
            val json = mapper.writeValueAsString(walletFile)
            val creds = Credentials.create(Wallet.decrypt(password, walletFile))
            val address = creds.address

            prefs.edit {
                putString(keyWalletJson(tag), json)
                putString(keyWalletAddress(tag), address)
                putString(KEY_CURRENT_ADDRESS, address)
            }

            address
        }

    /** ساخت کیف از روی پرایویت‌کی + پسورد جدید. */
    suspend fun importFromPrivateKey(
        ctx: Context,
        password: String,
        privateKeyHex: String
    ): String = withContext(Dispatchers.IO) {
        requireStrongPassword(password)

        val prefs = encryptedPrefs(ctx)
        val tag = passwordTag(password)

        // برای این پسورد قبلاً کیف ساخته شده
        if (prefs.contains(keyWalletJson(tag))) {
            error("با این پسورد قبلاً یک کیف ساخته‌ای. برای این پسورد نمی‌توان دوباره Import کرد.")
        }

        val priv = normalizePrivateKey(privateKeyHex)
        val keyPair = ECKeyPair.create(priv)

        val walletFile: WalletFile = Wallet.createLight(password, keyPair)
        val json = mapper.writeValueAsString(walletFile)

        val creds = Credentials.create(keyPair)
        val address = creds.address

        prefs.edit {
            putString(keyWalletJson(tag), json)
            putString(keyWalletAddress(tag), address)
            putString(KEY_CURRENT_ADDRESS, address)
        }

        address
    }

    /** لود کیف مربوط به این پسورد. */
    suspend fun loadCredentials(ctx: Context, password: String): Credentials? =
        withContext(Dispatchers.IO) {
            val prefs = encryptedPrefs(ctx)
            val tag = passwordTag(password)

            val json = prefs.getString(keyWalletJson(tag), null)
                ?: return@withContext null

            try {
                val wf = mapper.readValue(json, WalletFile::class.java)
                val creds = Credentials.create(Wallet.decrypt(password, wf))
                prefs.edit {
                    putString(KEY_CURRENT_ADDRESS, creds.address)
                }
                creds
            } catch (t: Throwable) {
                throw IllegalArgumentException("پسورد اشتباه است یا فایل کیف خراب شده.", t)
            }
        }

    fun getStoredAddress(ctx: Context): String? =
        encryptedPrefs(ctx).getString(KEY_CURRENT_ADDRESS, null)

    @Suppress("unused")
    fun hasWallet(ctx: Context): Boolean =
        encryptedPrefs(ctx).all.keys.any { it.startsWith("wallet_json_") }

    @Suppress("unused")
    fun clear(ctx: Context) {
        encryptedPrefs(ctx).edit { clear() }
    }

    /** گرفتن پرایویت‌کی کیف مربوط به این پسورد. */
    suspend fun exportPrivateKeyHex(ctx: Context, password: String): String =
        withContext(Dispatchers.IO) {
            val prefs = encryptedPrefs(ctx)
            val tag = passwordTag(password)

            val json = prefs.getString(keyWalletJson(tag), null)
                ?: error("هیچ کیفی با این پسورد روی این دستگاه ذخیره نشده است.")

            val wf = mapper.readValue(json, WalletFile::class.java)
            val keyPair = Wallet.decrypt(password, wf)

            "0x" + keyPair.privateKey.toString(16).padStart(64, '0')
        }
}
