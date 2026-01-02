@file:Suppress("SpellCheckingInspection")

package com.bazrkar.perpwalletapp

import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.web3j.crypto.Credentials
import org.web3j.crypto.Keys
import java.math.BigDecimal
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ø§Ú¯Ø± Ù‚Ø¨Ù„Ø§Ù‹ Ù„Ø§Ú¯ÛŒÙ† Ú©Ø±Ø¯Ù‡ Ø¨ÙˆØ¯ÛŒÙ…ØŒ ØªÙˆÚ©Ù† Ø°Ø®ÛŒØ±Ù‡â€ŒØ´Ø¯Ù‡ Ø±Ø§ Ø±ÙˆÛŒ API Ø³Øª Ú©Ù†
        val savedToken = AuthManager.getToken(this)
        if (savedToken != null) {
            ExchangeApi.authToken = savedToken
        }

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BitunixRoot()
                }
            }
        }
    }
}

// --- ØªØ¨â€ŒÙ‡Ø§ÛŒ Ù¾Ø§ÛŒÛŒÙ† ---

private enum class MainBottomTab {
    HOME,
    MARKETS,
    FUTURES,
    TRADE,
    ASSETS,
    SUPPORT
}

@Composable
private fun BitunixRoot() {
    var currentTab by remember { mutableStateOf(MainBottomTab.HOME) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == MainBottomTab.HOME,
                    onClick = { currentTab = MainBottomTab.HOME },
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = currentTab == MainBottomTab.MARKETS,
                    onClick = { currentTab = MainBottomTab.MARKETS },
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Markets") },
                    label = { Text("Markets") }
                )
                NavigationBarItem(
                    selected = currentTab == MainBottomTab.FUTURES,
                    onClick = { currentTab = MainBottomTab.FUTURES },
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Futures") },
                    label = { Text("Futures") }
                )
                NavigationBarItem(
                    selected = currentTab == MainBottomTab.TRADE,
                    onClick = { currentTab = MainBottomTab.TRADE },
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Wallet") },
                    label = { Text("Wallet") }
                )
                NavigationBarItem(
                    selected = currentTab == MainBottomTab.ASSETS,
                    onClick = { currentTab = MainBottomTab.ASSETS },
                    icon = { Icon(Icons.Filled.Person, contentDescription = "Profile") },
                    label = { Text("Profile") }
                )
                NavigationBarItem(
                    selected = currentTab == MainBottomTab.SUPPORT,
                    onClick = { currentTab = MainBottomTab.SUPPORT },
                    icon = { Icon(Icons.Filled.Person, contentDescription = "Support") },
                    label = { Text("Support") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                MainBottomTab.HOME -> HomeScreenBitunix()
                MainBottomTab.MARKETS -> MarketsScreenBitunix()
                MainBottomTab.FUTURES -> FuturesScreenBitunix()
                MainBottomTab.TRADE -> WalletScreen()
                MainBottomTab.ASSETS -> AssetsScreenBitunix()
                MainBottomTab.SUPPORT -> SupportChatScreen()
            }
        }
    }
}

// --- Home ---

@Composable
private fun HomeScreenBitunix() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Perp Wallet",
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = "Summary",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                Text(
                    text = "BTC/USDT",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(8.dp)
                )
                BtcUsdtChart(
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                modifier = Modifier.weight(1f),
                onClick = { /* ØªØ±Ø§Ú©Ù†Ø´ ÙˆØ§Ù‚Ø¹ÛŒ Ø¯Ø± ØªØ¨ Wallet */ }
            ) { Text("Send / Receive") }

            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { /* Ø¯Ù…Ùˆ */ }
            ) { Text("Deposit USDT") }
        }
    }
}

// --- Markets ---

@Composable
private fun MarketsScreenBitunix() {
    var markets by remember { mutableStateOf<List<MarketDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            markets = ExchangeApi.getMarkets()
            error = null
        } catch (t: Throwable) {
            error = t.message ?: t.toString()
        } finally {
            loading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Markets",
            style = MaterialTheme.typography.titleLarge
        )

        if (loading) {
            Text(
                text = "Loading from server...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        error?.let { msg ->
            Text(
                text = "Error: $msg",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        markets.forEach { m ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(m.symbol, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${m.base}/${m.quote}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = m.price.toString(),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = String.format("%.2f%%", m.change24hDouble),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (m.change24hDouble >= 0)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

// --- Futures ---

@Composable
private fun FuturesScreenBitunix() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Futures (demo)",
            style = MaterialTheme.typography.titleLarge
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                Text(
                    text = "BTCUSDT Perpetual",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(8.dp)
                )
                BtcUsdtChart(
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Text(
            text = "ØªØ±Ø§Ú©Ù†Ø´ ÙˆØ§Ù‚Ø¹ÛŒ ÙÙ‚Ø· Ø¯Ø± ØªØ¨ Wallet Ø§Ù†Ø¬Ø§Ù… Ù…ÛŒâ€ŒØ´ÙˆØ¯.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// --- Profile / Assets + Ø­Ø³Ø§Ø¨ Ø³Ø±ÙˆØ± ---

@Composable
private fun AssetsScreenBitunix() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val walletAddress = remember { WalletManager.getStoredAddress(ctx) ?: "" }

    var email by rememberSaveable { mutableStateOf(AuthManager.getEmail(ctx) ?: "") }
    var password by rememberSaveable { mutableStateOf("") }
    var isLoggedIn by rememberSaveable { mutableStateOf(AuthManager.getToken(ctx) != null) }

    var balances by remember { mutableStateOf<List<BalanceDto>>(emptyList()) }
    var statusText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    // Ø§Ú¯Ø± Ù„Ø§Ú¯ÛŒÙ† Ù‡Ø³ØªÛŒÙ… Ù…ÙˆÙ‚Ø¹ ÙˆØ±ÙˆØ¯ Ø¨Ù‡ ØªØ¨ØŒ Ø¨Ø§Ù„Ø§Ù†Ø³ Ø±Ø§ Ø¨Ú¯ÛŒØ±
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            val token = AuthManager.getToken(ctx)
            if (token != null) {
                ExchangeApi.authToken = token
                try {
                    isLoading = true
                    balances = ExchangeApi.getBalances()
                    statusText = "Balances loaded from server."
                } catch (e: Exception) {
                    statusText = "Error loading balances: ${e.message}"
                } finally {
                    isLoading = false
                }
            }
        } else {
            balances = emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Profile / Assets",
            style = MaterialTheme.typography.titleLarge
        )

        // Ø¢Ø¯Ø±Ø³ Ú©ÛŒÙ Ù¾ÙˆÙ„ Ù„ÙˆÚ©Ø§Ù„
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Current address:", style = MaterialTheme.typography.titleMedium)
                Text(walletAddress.ifBlank { "-- no wallet yet --" })
            }
        }

        Text(
            text = "Ø¨Ø±Ø§ÛŒ Ù…Ø¯ÛŒØ±ÛŒØª Ú©Ø§Ù…Ù„ Ú©ÛŒÙ Ø±ÙˆÛŒ Ø´Ø¨Ú©Ù‡ØŒ Ø§Ø² ØªØ¨ Wallet Ø§Ø³ØªÙØ§Ø¯Ù‡ Ú©Ù†.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Divider()

        Text(
            text = "Exchange account (server)",
            style = MaterialTheme.typography.titleMedium
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = {
                    if (email.isBlank() || password.isBlank()) {
                        statusText = "Ø§ÛŒÙ…ÛŒÙ„ Ùˆ Ù¾Ø³ÙˆØ±Ø¯ Ø±Ø§ Ù¾Ø± Ú©Ù†."
                        return@Button
                    }
                    scope.launch {
                        try {
                            isLoading = true
                            val resp = ExchangeApi.login(email.trim(), password)
                            AuthManager.saveAuth(ctx, resp.email, resp.token)
                            ExchangeApi.authToken = resp.token
                            isLoggedIn = true
                            statusText = "Logged in."
                        } catch (e: Exception) {
                            statusText = "Login error: ${e.message}"
                        } finally {
                            isLoading = false
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Login")
            }

            Button(
                onClick = {
                    if (email.isBlank() || password.isBlank()) {
                        statusText = "Ø§ÛŒÙ…ÛŒÙ„ Ùˆ Ù¾Ø³ÙˆØ±Ø¯ Ø±Ø§ Ù¾Ø± Ú©Ù†."
                        return@Button
                    }
                    scope.launch {
                        try {
                            isLoading = true
                            val resp = ExchangeApi.register(email.trim(), password)
                            AuthManager.saveAuth(ctx, resp.email, resp.token)
                            ExchangeApi.authToken = resp.token
                            isLoggedIn = true
                            statusText = "Registered & logged in."
                        } catch (e: Exception) {
                            statusText = "Register error: ${e.message}"
                        } finally {
                            isLoading = false
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Register")
            }
        }

        if (isLoggedIn) {
            Text(
                text = "Logged in as: ${AuthManager.getEmail(ctx) ?: email}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                isLoading = true
                                balances = ExchangeApi.getBalances()
                                statusText = "Balances refreshed."
                            } catch (e: Exception) {
                                statusText = "Error refreshing: ${e.message}"
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Load balances from server")
                }

                OutlinedButton(
                    onClick = {
                        AuthManager.clear(ctx)
                        ExchangeApi.authToken = null
                        isLoggedIn = false
                        balances = emptyList()
                        password = ""
                        statusText = "Logged out."
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Logout")
                }
            }

            if (balances.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Server balances:", style = MaterialTheme.typography.titleSmall)
                    balances.forEach { b ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(b.symbol)
                            Text(b.balance.toString())
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Ù‡Ù†ÙˆØ² Ù„Ø§Ú¯ÛŒÙ† Ù†Ø´Ø¯Ù‡â€ŒØ§ÛŒ.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (statusText.isNotBlank()) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isLoading) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// --- Wallet ØªØ¨â€ŒÙ‡Ø§ ---

private enum class WalletTab(val title: String) {
    OVERVIEW("Overview"),
    SEND("Send"),
    RECEIVE("Receive"),
    SETTINGS("Settings")
}

@Suppress(
    "UNUSED_VALUE",
    "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE",
    "ASSIGNED_BUT_NEVER_ACCESSED_VALUE",
    "UNUSED_CHANGED_VALUE"
)
@Composable
private fun WalletScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    // PIN
    var hasPin by remember { mutableStateOf(WalletManager.hasPin(ctx)) }
    var unlocked by remember { mutableStateOf(!hasPin) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var failedPinAttempts by remember { mutableStateOf(0) }
    val maxPinAttempts = 5

    if (!unlocked) {
        UnlockScreen(
            pin = pinInput,
            errorMessage = pinError,
            isLocked = failedPinAttempts >= maxPinAttempts,
            onPinChange = {
                pinInput = it
                if (pinError != null) pinError = null
            },
            onUnlock = {
                if (failedPinAttempts >= maxPinAttempts) {
                    pinError = "Too many incorrect attempts. Please restart the app."
                } else if (WalletManager.verifyPin(ctx, pinInput)) {
                    unlocked = true
                    failedPinAttempts = 0
                    pinError = null
                } else {
                    pinInput = ""
                    failedPinAttempts++
                    pinError = if (failedPinAttempts >= maxPinAttempts) {
                        "Too many incorrect attempts. Please restart the app."
                    } else {
                        "PIN is incorrect."
                    }
                }
            }
        )
        return
    }

    // Ø´Ø¨Ú©Ù‡â€ŒÙ‡Ø§ÛŒ Ø³ÙØ§Ø±Ø´ÛŒ
    var customNetworks by remember {
        mutableStateOf(loadSavedCustomNetworks(ctx))
    }

    val allNetworks = remember(customNetworks) {
        UsdtNetwork.builtInNetworks + customNetworks
    }

    var selectedNetwork by remember {
        mutableStateOf<UsdtNetwork>(UsdtNetwork.Polygon)
    }

    LaunchedEffect(allNetworks) {
        if (selectedNetwork !in allNetworks) {
            selectedNetwork = allNetworks.firstOrNull() ?: UsdtNetwork.Polygon
        }
    }

    val rpc = selectedNetwork.rpcUrl
    val token = selectedNetwork.usdtAddress
    val tokenDecimals = selectedNetwork.decimals
    val chainId = selectedNetwork.chainId

    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var address by remember {
        mutableStateOf(WalletManager.getStoredAddress(ctx) ?: "")
    }
    var tokenBalance by remember { mutableStateOf<BigInteger?>(null) }
    var nativeBalance by remember { mutableStateOf<BigInteger?>(null) }

    var to by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var log by remember { mutableStateOf("") }

    fun logln(s: String) {
        log = s
    }

    fun generateRandomPrivateKeyHex(): String {
        val keyPair = Keys.createEcKeyPair()
        val priv = keyPair.privateKey
        return priv.toString(16).padStart(64, '0')
    }

    var exportedPrivateKey by remember { mutableStateOf<String?>(null) }
    var showExportPkDialog by remember { mutableStateOf(false) }
    var importPrivateKeyText by remember { mutableStateOf("") }

    var showAddNetworkDialog by remember { mutableStateOf(false) }
    var newNetName by remember { mutableStateOf("") }
    var newNetRpc by remember { mutableStateOf("") }
    var newNetChainId by remember { mutableStateOf("") }
    var newNetUsdtAddr by remember { mutableStateOf("") }
    var newNetDecimals by remember { mutableStateOf("6") }

    var estimatedFee by remember { mutableStateOf<BigDecimal?>(null) }

    var localTxHistory by remember {
        mutableStateOf(loadLocalTxHistory(ctx))
    }

    var showSetPinDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showRemovePinDialog by remember { mutableStateOf(false) }

    var selectedTab by remember { mutableStateOf(WalletTab.OVERVIEW) }

    LaunchedEffect(selectedNetwork, address) {
        if (address.isBlank()) {
            tokenBalance = null
            nativeBalance = null
            return@LaunchedEffect
        }
        try {
            val balToken = Erc20Client.erc20Balance(
                selectedNetwork.rpcUrl,
                selectedNetwork.usdtAddress,
                address
            )
            tokenBalance = balToken

            val balNative = Erc20Client.nativeBalance(
                selectedNetwork.rpcUrl,
                address
            )
            nativeBalance = balNative

            logln(
                "[${selectedNetwork.displayName}] Token balance: ${
                    toHuman(
                        balToken,
                        selectedNetwork.decimals
                    )
                } | Native: ${toHuman(balNative, 18)}"
            )
        } catch (t: Throwable) {
            log = "Error fetching balances: ${t.message}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "USDT Wallet (MVP)",
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = "Ethereum â€¢ BSC â€¢ Polygon â€¢ Arbitrum â€¢ Bazrkar tokens â€¢ Custom RPC",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(8.dp))

        TabRow(selectedTabIndex = selectedTab.ordinal) {
            WalletTab.values().forEachIndexed { index, tab ->
                Tab(
                    selected = selectedTab.ordinal == index,
                    onClick = { selectedTab = tab },
                    text = { Text(tab.title) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        when (selectedTab) {
            WalletTab.OVERVIEW -> {
                // Overview UI (Ø®Ù„Ø§ØµÙ‡ Ø´Ø¯Ù‡ Ø¨Ø±Ø§ÛŒ Ø¬Ø§Ø› Ù‡Ù…ÙˆÙ† Ø³Ø§Ø®ØªØ§Ø± Ø§ØµÙ„ÛŒ Ø®ÙˆØ¯Øª)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            text = "Network & token",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            allNetworks.forEach { net ->
                                FilterChip(
                                    selected = selectedNetwork.id == net.id,
                                    onClick = { selectedNetwork = net },
                                    label = { Text(net.displayName) }
                                )
                            }

                            OutlinedButton(onClick = { showAddNetworkDialog = true }) {
                                Text("+ Add RPC")
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text("Selected: ${selectedNetwork.displayName}")
                        Text("RPC: ${selectedNetwork.rpcUrl}")
                        Text("Token: ${selectedNetwork.usdtAddress}")
                        Text("ChainId: ${selectedNetwork.chainId}")
                        Text("Decimals: ${selectedNetwork.decimals}")
                    }
                }

                Spacer(Modifier.height(12.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = "Current address",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(8.dp))

                        OutlinedTextField(
                            value = address,
                            onValueChange = {},
                            label = { Text("Address") },
                            modifier = Modifier.fillMaxWidth(),
                            readOnly = true
                        )

                        Spacer(Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                if (address.isNotBlank()) {
                                    clipboard.setText(AnnotatedString(address))
                                    logln("Address copied to clipboard.")
                                } else {
                                    logln("No address yet. Create or load a wallet.")
                                }
                            }
                        ) { Text("Copy address") }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            text = "Balances",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(8.dp))

                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (address.isBlank()) {
                                    logln("No address. Create or load wallet first.")
                                    return@Button
                                }
                                scope.launch {
                                    try {
                                        val balToken = Erc20Client.erc20Balance(
                                            selectedNetwork.rpcUrl,
                                            selectedNetwork.usdtAddress,
                                            address
                                        )
                                        tokenBalance = balToken

                                        val balNative = Erc20Client.nativeBalance(
                                            selectedNetwork.rpcUrl,
                                            address
                                        )
                                        nativeBalance = balNative

                                        logln(
                                            "[${selectedNetwork.displayName}] Token balance: ${
                                                toHuman(
                                                    balToken,
                                                    selectedNetwork.decimals
                                                )
                                            } | Native: ${toHuman(balNative, 18)}"
                                        )
                                    } catch (_: CancellationException) {
                                    } catch (t: Throwable) {
                                        logln("Error fetching balances: ${t.message}")
                                    }
                                }
                            }
                        ) { Text("Refresh balances") }

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "Token balance: ${
                                tokenBalance?.let { toHuman(it, selectedNetwork.decimals) } ?: "--"
                            }"
                        )
                        Text(
                            "Native balance: ${
                                nativeBalance?.let { toHuman(it, 18) } ?: "--"
                            }"
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = "BTC/USDT Live Chart",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(8.dp)
                        )

                        BtcUsdtChart(
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            WalletTab.SEND -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            text = "Send tokens (demo UI)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        // Ø§ÛŒÙ†Ø¬Ø§ Ù…ÛŒâ€ŒØªÙˆÙ†ÛŒ Ù‡Ù…Ø§Ù† UI Ø§Ø±Ø³Ø§Ù„ Ù‚Ø¨Ù„ÛŒâ€ŒØ§Øª Ø±Ø§ Ø¨Ø±Ú¯Ø±Ø¯Ø§Ù†ÛŒ
                    }
                }
            }

            WalletTab.RECEIVE -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Receive",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(8.dp))
                        if (address.isBlank()) {
                            Text(
                                text = "No address yet. Create or load a wallet.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            Text("Your address:")
                            Spacer(Modifier.height(4.dp))
                            Text(address)

                            Spacer(Modifier.height(8.dp))

                            val qrBitmap = remember(address) {
                                generateQrBitmap(address)
                            }

                            qrBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Address QR",
                                    modifier = Modifier.size(180.dp)
                                )
                            }

                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(address))
                                    logln("Address copied to clipboard.")
                                }
                            ) {
                                Text("Copy address")
                            }
                        }
                    }
                }
            }

            WalletTab.SETTINGS -> {
                // ØªÙ†Ø¸ÛŒÙ…Ø§Øª ÙˆØ§Ù„Øª (Ø§ÛŒÙ†Ø¬Ø§ Ù…ÛŒâ€ŒØªÙˆÙ†ÛŒ Ú©Ø¯ Ú©Ø§Ù…Ù„ Ù‚Ø¨Ù„ÛŒâ€ŒØ§Øª Ø±Ø§ Ø¯ÙˆØ¨Ø§Ø±Ù‡ Ù‚Ø±Ø§Ø± Ø¨Ø¯Ù‡ÛŒ)
            }
        }
    }
}

// --- ØµÙØ­Ù‡ Ù„Ø§Ú© Ø¨Ø§ PIN ---

@Composable
private fun UnlockScreen(
    pin: String,
    errorMessage: String?,
    isLocked: Boolean,
    onPinChange: (String) -> Unit,
    onUnlock: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Enter PIN",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = {
                    if (!isLocked) {
                        onPinChange(it.filter { ch -> ch.isDigit() }.take(10))
                    }
                },
                label = { Text("PIN") },
                enabled = !isLocked,
                visualTransformation = PasswordVisualTransformation()
            )
            Spacer(Modifier.height(16.dp))

            errorMessage?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
            }

            Button(
                onClick = { if (!isLocked) onUnlock() },
                enabled = !isLocked
            ) {
                Text("Unlock")
            }

            if (isLocked) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Too many incorrect attempts. Please restart the app.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

// ----- Ø°Ø®ÛŒØ±Ù‡ Ø´Ø¨Ú©Ù‡â€ŒÙ‡Ø§ÛŒ Ø³ÙØ§Ø±Ø´ÛŒ -----

private const val PREFS_CUSTOM_NETS = "custom_rpc_networks_prefs"
private const val KEY_CUSTOM_NETS_JSON = "custom_rpc_networks_json"

private data class CustomNetSerializable(
    val id: String,
    val displayName: String,
    val rpcUrl: String,
    val chainId: Long,
    val usdtAddress: String,
    val decimals: Int
)

private val customNetMapper by lazy { jacksonObjectMapper() }

private fun loadSavedCustomNetworks(ctx: Context): List<UsdtNetwork.Custom> {
    val prefs = ctx.getSharedPreferences(PREFS_CUSTOM_NETS, Context.MODE_PRIVATE)
    val json = prefs.getString(KEY_CUSTOM_NETS_JSON, null) ?: return emptyList()
    return try {
        val list: List<CustomNetSerializable> = customNetMapper.readValue(json)
        list.map {
            UsdtNetwork.Custom(
                id = it.id,
                displayName = it.displayName,
                rpcUrl = it.rpcUrl,
                chainId = it.chainId,
                usdtAddress = it.usdtAddress,
                decimals = it.decimals
            )
        }
    } catch (_: Throwable) {
        emptyList()
    }
}

private fun saveCustomNetworks(ctx: Context, custom: List<UsdtNetwork.Custom>) {
    val prefs = ctx.getSharedPreferences(PREFS_CUSTOM_NETS, Context.MODE_PRIVATE)
    val list = custom.map {
        CustomNetSerializable(
            id = it.id,
            displayName = it.displayName,
            rpcUrl = it.rpcUrl,
            chainId = it.chainId,
            usdtAddress = it.usdtAddress,
            decimals = it.decimals
        )
    }
    val json = customNetMapper.writeValueAsString(list)
    prefs.edit {
        putString(KEY_CUSTOM_NETS_JSON, json)
    }
}

// ----- ØªØ§Ø±ÛŒØ®Ú†Ù‡ ØªØ±Ø§Ú©Ù†Ø´ Ù„ÙˆÚ©Ø§Ù„ -----

data class LocalTxEntry(
    val hash: String,
    val to: String,
    val amountHuman: String,
    val networkId: String,
    val timestampMillis: Long
)

private const val PREF_TX_HISTORY = "tx_history_json"
private val txHistoryMapper by lazy { jacksonObjectMapper() }

private fun saveLocalTxHistory(ctx: Context, list: List<LocalTxEntry>) {
    val prefs = ctx.getSharedPreferences("tx_history_prefs", Context.MODE_PRIVATE)
    val json = txHistoryMapper.writeValueAsString(list)
    prefs.edit {
        putString(PREF_TX_HISTORY, json)
    }
}

private fun loadLocalTxHistory(ctx: Context): List<LocalTxEntry> {
    val prefs = ctx.getSharedPreferences("tx_history_prefs", Context.MODE_PRIVATE)
    val json = prefs.getString(PREF_TX_HISTORY, null) ?: return emptyList()
    return try {
        txHistoryMapper.readValue(json)
    } catch (_: Throwable) {
        emptyList()
    }
}

@Composable
private fun TxHistoryRow(tx: LocalTxEntry) {
    val date = remember(tx.timestampMillis) {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        sdf.format(Date(tx.timestampMillis))
    }
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = date,
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                text = "To: ${tx.to}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Amount: ${tx.amountHuman}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Network: ${tx.networkId}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Hash: ${tx.hash.take(18)}...",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

// ----- Ú†Ø§Ø±Øª Ø¢ÙÙ„Ø§ÛŒÙ† BTC/USDT -----

@Composable
fun BtcUsdtChart(modifier: Modifier = Modifier) {
    val prices = remember {
        val base = 86000f
        List(60) { i ->
            val drift = (i - 30) * 80f
            val noise = (kotlin.random.Random(i).nextFloat() - 0.5f) * 400f
            base + drift + noise
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        if (prices.isEmpty()) return@Canvas

        val min = prices.minOrNull() ?: 0f
        val max = prices.maxOrNull() ?: 0f
        val range = (max - min).takeIf { it > 0f } ?: 1f

        val width = size.width
        val height = size.height

        val paddingX = 32f
        val paddingY = 16f

        drawRect(color = Color(0xFFF5F5F5))

        drawLine(
            color = Color(0xFFDDDDDD),
            start = Offset(paddingX, paddingY),
            end = Offset(paddingX, height - paddingY),
            strokeWidth = 2f
        )
        drawLine(
            color = Color(0xFFDDDDDD),
            start = Offset(paddingX, height - paddingY),
            end = Offset(width - paddingX, height - paddingY),
            strokeWidth = 2f
        )

        val stepX = (width - 2 * paddingX) / (prices.size - 1).coerceAtLeast(1)

        val path = Path()
        prices.forEachIndexed { index, p ->
            val x = paddingX + stepX * index
            val norm = (p - min) / range
            val y = height - paddingY - norm * (height - 2 * paddingY)
            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }

        drawPath(
            path = path,
            color = Color(0xFF6B4DF6),
            style = Stroke(
                width = 4f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

// ----- HelperÙ‡Ø§ -----

private fun isValidEthAddress(addr: String): Boolean {
    return addr.length == 42 && addr.startsWith("0x")
}

private fun toHuman(value: BigInteger?, decimals: Int): String {
    if (value == null) return "--"
    val bd = BigDecimal(value).movePointLeft(decimals)
    return bd.stripTrailingZeros().toPlainString()
}

private fun toWei(amountStr: String, decimals: Int): BigInteger {
    val bd = BigDecimal(amountStr)
    val base = BigDecimal.TEN.pow(decimals)
    return bd.multiply(base).toBigIntegerExact()
}

private fun generateQrBitmap(content: String, size: Int = 512): Bitmap? {
    return try {
        val writer = QRCodeWriter()
        val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bmp.setPixel(
                    x,
                    y,
                    if (bitMatrix[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
                )
            }
        }
        bmp
    } catch (_: Throwable) {
        null
    }
}

// --- Support Chat ---

@Composable
private fun SupportChatScreen() {
    val scope = rememberCoroutineScope()

    var threadId by remember { mutableStateOf<Long?>(null) }
    var messages by remember { mutableStateOf<List<SupportMessageDto>>(emptyList()) }

    var inputText by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("Ø¯Ø± Ø­Ø§Ù„ Ø§ØªØµØ§Ù„ Ø¨Ù‡ Ù¾Ø´ØªÛŒØ¨Ø§Ù†ÛŒ...") }
    var loading by remember { mutableStateOf(false) }

    // Ù…ÙˆÙ‚Ø¹ ÙˆØ±ÙˆØ¯ Ø¨Ù‡ ØµÙØ­Ù‡ØŒ Ù‡Ù…ÛŒØ´Ù‡ ÛŒÚ© ØªØ±Ø¯ Ø¬Ø¯ÛŒØ¯ Ù…ÛŒâ€ŒØ³Ø§Ø²ÛŒÙ…
    LaunchedEffect(Unit) {
        try {
            loading = true
            val thread = ExchangeApi.createSupportThread(
                subject = "App support",
                channel = "app"
            )
            threadId = thread.id
            statusText = "Ù…ÛŒâ€ŒØªÙˆÙ†ÛŒ Ø³Ø¤Ø§Ù„â€ŒØª Ø±Ùˆ Ø¨Ù¾Ø±Ø³ÛŒ."
        } catch (t: Throwable) {
            statusText = "Ø®Ø·Ø§ Ø¯Ø± Ø§ÛŒØ¬Ø§Ø¯ ØªÛŒÚ©Øª: ${t.message}"
        } finally {
            loading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "AI Support",
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            text = statusText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Divider()

        // Ù„ÛŒØ³Øª Ù¾ÛŒØ§Ù…â€ŒÙ‡Ø§
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            messages.forEach { msg ->
                val isUser = msg.sender_type == "user"
                val bgColor = if (isUser)
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                else
                    MaterialTheme.colorScheme.surfaceVariant

                val align = if (isUser) Alignment.CenterEnd else Alignment.CenterStart

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = align
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = bgColor
                        )
                    ) {
                        Text(
                            text = msg.message,
                            modifier = Modifier.padding(8.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // Ø§ÛŒÙ†Ù¾ÙˆØª Ùˆ Ø¯Ú©Ù…Ù‡ Ø§Ø±Ø³Ø§Ù„
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier.weight(1f),
                maxLines = 4,
                label = { Text("Ù¾ÛŒØ§Ù… Ø®ÙˆØ¯Øª Ø±Ø§ Ø¨Ù†ÙˆÛŒØ³...") }
            )
            Button(
                onClick = {
                    val tid = threadId ?: run {
                        statusText = "ØªØ±Ø¯ Ù¾Ø´ØªÛŒØ¨Ø§Ù†ÛŒ Ù‡Ù†ÙˆØ² Ø¢Ù…Ø§Ø¯Ù‡ Ù†ÛŒØ³Øª."
                        return@Button
                    }
                    if (inputText.isBlank()) return@Button

                    val msgToSend = inputText.trim()
                    inputText = ""

                    scope.launch {
                        try {
                            loading = true
                            val reply = ExchangeApi.sendSupportMessage(tid, msgToSend)
                            messages = messages + listOf(
                                reply.user_message,
                                reply.ai_message
                            )
                            statusText = "Ù¾Ø§Ø³Ø® AI Ø¯Ø±ÛŒØ§ÙØª Ø´Ø¯."
                        } catch (t: Throwable) {
                            statusText = "Ø®Ø·Ø§ Ø¯Ø± Ø§Ø±Ø³Ø§Ù„/Ø¯Ø±ÛŒØ§ÙØª: ${t.message}"
                        } finally {
                            loading = false
                        }
                    }
                },
                enabled = !loading
            ) {
                Text(if (loading) "..." else "Ø§Ø±Ø³Ø§Ù„")
            }
        }
    }
}
