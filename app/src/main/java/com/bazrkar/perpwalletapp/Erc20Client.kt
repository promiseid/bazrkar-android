@file:Suppress("SpellCheckingInspection")

package com.bazrkar.perpwalletapp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.web3j.abi.FunctionEncoder
import org.web3j.abi.FunctionReturnDecoder
import org.web3j.abi.TypeReference
import org.web3j.abi.datatypes.Address
import org.web3j.abi.datatypes.Function
import org.web3j.abi.datatypes.generated.Uint256
import org.web3j.crypto.Credentials
import org.web3j.crypto.RawTransaction
import org.web3j.crypto.TransactionEncoder
import org.web3j.protocol.Web3j
import org.web3j.protocol.core.DefaultBlockParameterName
import org.web3j.protocol.core.methods.request.Transaction
import org.web3j.protocol.http.HttpService
import org.web3j.utils.Numeric
import java.math.BigDecimal
import java.math.BigInteger

object Erc20Client {

    private fun web3(rpcUrl: String): Web3j = Web3j.build(HttpService(rpcUrl))

    /**
     * خواندن بالانس هر قرارداد ERC20
     * خروجی: تعداد توکن به صورت raw (بدون تقسیم بر 10^decimals)
     */
    suspend fun erc20Balance(
        rpcUrl: String,
        token: String,
        account: String
    ): BigInteger = withContext(Dispatchers.IO) {
        val w3 = web3(rpcUrl)
        try {
            val fn = Function(
                "balanceOf",
                listOf(Address(account)),
                listOf(object : TypeReference<Uint256>() {})
            )

            val data = FunctionEncoder.encode(fn)

            val call = w3.ethCall(
                // از نظر تئوری from مهم نیست، فقط نباید null باشه
                Transaction.createEthCallTransaction(account, token, data),
                DefaultBlockParameterName.LATEST
            ).send()

            if (call.error != null) {
                throw RuntimeException("eth_call error: ${call.error.message}")
            }
            if (call.isReverted) {
                val reason = call.revertReason
                throw RuntimeException("balanceOf reverted${if (reason != null) ": $reason" else ""}")
            }

            val valueHex = call.value ?: "0x0"
            if (valueHex == "0x") {
                return@withContext BigInteger.ZERO
            }

            val decoded = FunctionReturnDecoder.decode(
                valueHex,
                fn.outputParameters
            )

            if (decoded.isEmpty()) {
                BigInteger.ZERO
            } else {
                decoded[0].value as BigInteger
            }
        } finally {
            w3.shutdown()
        }
    }

    /**
     * بالانس کوین اصلی شبکه (ETH / BNB / MATIC ...)
     * خروجی: مقدار به صورت wei
     */
    suspend fun nativeBalance(
        rpcUrl: String,
        account: String
    ): BigInteger = withContext(Dispatchers.IO) {
        val w3 = web3(rpcUrl)
        try {
            val resp = w3.ethGetBalance(
                account,
                DefaultBlockParameterName.LATEST
            ).send()
            resp.balance
        } finally {
            w3.shutdown()
        }
    }

    /**
     * ارسال توکن ERC20
     * amount باید raw باشد (مثلاً برای 1 توکن با 18 دسیمال → 10^18)
     */
    suspend fun sendErc20Transfer(
        rpcUrl: String,
        credentials: Credentials,
        token: String,
        to: String,
        amount: BigInteger,               // مقدار raw (بدون تقسیم بر 10^decimals)
        gasPriceWei: BigInteger? = null,  // اگر null باشد از شبکه می‌گیریم
        gasLimit: BigInteger = BigInteger.valueOf(120_000L),
        chainId: Long
    ): String = withContext(Dispatchers.IO) {

        val w3 = web3(rpcUrl)
        try {
            val fromAddress = credentials.address

            // nonce
            val nonceResp = w3.ethGetTransactionCount(
                fromAddress,
                DefaultBlockParameterName.PENDING
            ).send()
            val nonce = nonceResp.transactionCount

            // gasPrice
            val gasPrice = gasPriceWei ?: w3.ethGasPrice().send().gasPrice

            // تابع transfer(address to, uint256 value)
            val fn = Function(
                "transfer",
                listOf(Address(to), Uint256(amount)),
                emptyList()
            )
            val data = FunctionEncoder.encode(fn)

            val rawTx = RawTransaction.createTransaction(
                nonce,
                gasPrice,
                gasLimit,
                token,                  // آدرس قرارداد توکن
                BigInteger.ZERO,        // value = 0 (فقط توکن می‌فرستیم)
                data
            )

            val signed = TransactionEncoder.signMessage(rawTx, chainId, credentials)
            val hex = Numeric.toHexString(signed)

            val resp = w3.ethSendRawTransaction(hex).send()
            if (resp.hasError()) {
                throw RuntimeException("tx error: ${resp.error.message}")
            }
            resp.transactionHash
        } finally {
            w3.shutdown()
        }
    }

    /**
     * تخمین کارمزد یک تراکنش ERC20 (گس‌لیمیت ثابت، گس‌پرایس از شبکه).
     * خروجی: کارمزد به صورت BigDecimal بر حسب کوین اصلی شبکه (فرض 18 دسیمال).
     */
    suspend fun estimateErc20TransferFeeNative(
        rpcUrl: String,
        gasLimit: BigInteger = BigInteger.valueOf(120_000L)
    ): BigDecimal = withContext(Dispatchers.IO) {
        val w3 = web3(rpcUrl)
        try {
            val gasPrice = w3.ethGasPrice().send().gasPrice
            val feeWei = gasPrice.multiply(gasLimit)
            BigDecimal(feeWei).movePointLeft(18) // فرض ۱۸ دسیمال برای ETH-like
        } finally {
            w3.shutdown()
        }
    }

    /**
     * تبدیل مقدار انسانی (مثلاً "1.5") به raw با توجه به decimals
     */
    @Suppress("unused")
    fun toRawAmount(human: String, decimals: Int): BigInteger {
        val parts = human.split('.', limit = 2)
        val whole = parts[0].ifEmpty { "0" }.toBigInteger()
        val frac = if (parts.size == 2) {
            parts[1].padEnd(decimals, '0').take(decimals)
        } else {
            "0".repeat(decimals)
        }
        return whole * BigInteger.TEN.pow(decimals) + frac.toBigInteger()
    }
}
