@file:Suppress("SpellCheckingInspection")

package com.bazrkar.perpwalletapp

// پیکربندی شبکه‌ها / توکن‌ها
sealed class UsdtNetwork(
    open val id: String,
    open val displayName: String,
    open val rpcUrl: String,
    open val chainId: Long,
    open val usdtAddress: String,
    open val decimals: Int = 6
) {

    // =============================
    //  Ethereum USDT
    // =============================
    object Ethereum : UsdtNetwork(
        id = "ethereum",
        displayName = "Ethereum USDT",
        rpcUrl = "https://ethereum.publicnode.com",
        chainId = 1L,
        usdtAddress = "0xdAC17F958D2ee523a2206206994597C13D831ec7",
        decimals = 6
    )

    // =============================
    //  BSC USDT
    // =============================
    object BSC : UsdtNetwork(
        id = "bsc",
        displayName = "BSC USDT",
        rpcUrl = "https://bsc.publicnode.com",
        chainId = 56L,
        usdtAddress = "0x55d398326f99059fF775485246999027B3197955",
        decimals = 18
    )

    // =============================
    //  Polygon USDT
    // =============================
    object Polygon : UsdtNetwork(
        id = "polygon",
        displayName = "Polygon USDT",
        rpcUrl = "https://polygon-rpc.com",
        chainId = 137L,
        usdtAddress = "0xc2132D05D31c914a87C6611C10748AEb04B58e8F",
        decimals = 6
    )

    // =============================
    //  Arbitrum USDT
    // =============================
    object Arbitrum : UsdtNetwork(
        id = "arbitrum",
        displayName = "Arbitrum USDT",
        rpcUrl = "https://arbitrum-one.publicnode.com",
        chainId = 42161L,
        usdtAddress = "0xFd086bC7CD5C481DCC9C85ebe478A1C0b69fCbB9",
        decimals = 6
    )

    // =============================
    //  bazrkartoken #1 روی Ethereum
    // =============================
    object BazrkarToken1 : UsdtNetwork(
        id = "bazrkar1",
        displayName = "bazrkartoken #1",
        rpcUrl = "https://ethereum.publicnode.com",
        chainId = 1L,
        usdtAddress = "0x295B32e064D1C463A2a1eb279AAA1Fd6ABFE771B",
        decimals = 18
    )

    // =============================
    //  bazrkartoken #2 روی Ethereum
    // =============================
    object BazrkarToken2 : UsdtNetwork(
        id = "bazrkar2",
        displayName = "bazrkartoken #2",
        rpcUrl = "https://ethereum.publicnode.com",
        chainId = 1L,
        usdtAddress = "0x5d9c63F12A4bf2091C703589466C4c2D78202565",
        decimals = 18
    )

    // شبکهٔ سفارشی برای هر چیز جدید
    data class Custom(
        override val id: String,
        override val displayName: String,
        override val rpcUrl: String,
        override val chainId: Long,
        override val usdtAddress: String,
        override val decimals: Int = 6
    ) : UsdtNetwork(
        id = id,
        displayName = displayName,
        rpcUrl = rpcUrl,
        chainId = chainId,
        usdtAddress = usdtAddress,
        decimals = decimals
    )

    companion object {
        val builtInNetworks: List<UsdtNetwork> = listOf(
            Ethereum,
            BSC,
            Polygon,
            Arbitrum,
            BazrkarToken1,
            BazrkarToken2
        )
    }
}
