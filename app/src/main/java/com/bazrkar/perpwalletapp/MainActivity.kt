@file:Suppress("SpellCheckingInspection")

package com.bazrkar.perpwalletapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

// ---------- Bitunix-like Dark Theme (local, no Gradle changes) ----------
private val BitunixDarkScheme = darkColorScheme(
    background = Color(0xFF0B0F14),
    surface = Color(0xFF101621),
    onSurface = Color(0xFFE6E8EE),
    onSurfaceVariant = Color(0xFF9AA4B2),
    primary = Color(0xFF22C55E), // سبز شبیه Bitunix
    onPrimary = Color(0xFF07120B),
    error = Color(0xFFF87171)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AuthManager.getToken(this)?.let { savedToken ->
            ExchangeApi.authToken = savedToken
        }

        setContent {
            MaterialTheme(colorScheme = BitunixDarkScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppEntry()
                }
            }
        }
    }
}

@Composable
private fun AppEntry() {
    val ctx = LocalContext.current

    var authed by remember {
        mutableStateOf(!AuthManager.getToken(ctx).isNullOrBlank())
    }

    if (!authed) {
        LoginScreen(
            onLoggedIn = { email, token ->
                ExchangeApi.authToken = token
                AuthManager.saveAuth(ctx, email = email, token = token)
                authed = true
            }
        )
    } else {
        BitunixLikeRoot(
            onLogout = {
                AuthManager.clear(ctx)
                ExchangeApi.authToken = null
                authed = false
            }
        )
    }
}

private enum class MainTab { HOME, MARKETS, FUTURES, TRADE, ASSETS }

@Composable
private fun BitunixLikeRoot(onLogout: () -> Unit) {
    var currentTab by remember { mutableStateOf(MainTab.HOME) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF0F1520),
                tonalElevation = 0.dp
            ) {
                val itemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = Color(0xFF9AA4B2),
                    unselectedTextColor = Color(0xFF9AA4B2),
                    indicatorColor = Color(0xFF151C28)
                )

                NavigationBarItem(
                    selected = currentTab == MainTab.HOME,
                    onClick = { currentTab = MainTab.HOME },
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = currentTab == MainTab.MARKETS,
                    onClick = { currentTab = MainTab.MARKETS },
                    icon = { Icon(Icons.Filled.Star, contentDescription = "Markets") },
                    label = { Text("Markets") },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = currentTab == MainTab.FUTURES,
                    onClick = { currentTab = MainTab.FUTURES },
                    icon = { Icon(Icons.Filled.Info, contentDescription = "Futures") },
                    label = { Text("Futures") },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = currentTab == MainTab.TRADE,
                    onClick = { currentTab = MainTab.TRADE },
                    icon = { Icon(Icons.Filled.Info, contentDescription = "Trade") },
                    label = { Text("Trade") },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = currentTab == MainTab.ASSETS,
                    onClick = { currentTab = MainTab.ASSETS },
                    icon = { Icon(Icons.Filled.Person, contentDescription = "Assets") },
                    label = { Text("Assets") },
                    colors = itemColors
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
                MainTab.HOME -> HomeScreen()
                MainTab.MARKETS -> MarketsScreen()
                MainTab.FUTURES -> FuturesScreen()
                MainTab.TRADE -> TradeScreen()
                MainTab.ASSETS -> AssetsScreen(onLogout = onLogout)
            }
        }
    }
}

private fun parseDecimalSafe(value: String?): BigDecimal {
    if (value.isNullOrBlank()) return BigDecimal.ZERO
    return try {
        BigDecimal(value.trim())
    } catch (_: Throwable) {
        BigDecimal.ZERO
    }
}

private fun formatUsdt(value: BigDecimal): String {
    // Bitunix-like: show 2 decimals
    val rounded = value.setScale(2, RoundingMode.DOWN)
    return "$" + rounded.toPlainString()
}

@Composable
private fun HomeScreen() {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    var totalUsdt by remember { mutableStateOf<BigDecimal?>(null) }
    var meEmail by remember { mutableStateOf<String?>(null) }

    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey) {
        loading = true
        try {
            val home = ExchangeApi.getHome()

            // For now, mimic Bitunix total using USDT balance.
            // Later: full valuation across assets using market prices.
            val usdt = home.balances.firstOrNull { it.symbol.equals("USDT", ignoreCase = true) }
            val usdtBal = parseDecimalSafe(usdt?.balance)

            totalUsdt = usdtBal
            meEmail = home.me?.email
            error = null
        } catch (t: Throwable) {
            error = t.message ?: t.toString()
            totalUsdt = null
            meEmail = null
        } finally {
            loading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Home",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                meEmail?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            TextButton(onClick = { reloadKey++ }) {
                Text("Refresh", color = MaterialTheme.colorScheme.primary)
            }
        }

        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        error?.let { msg ->
            Text("Error: $msg", color = MaterialTheme.colorScheme.error)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF101621),
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Total Balance (USDT)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val totalText = when {
                    loading -> "Loading…"
                    totalUsdt != null -> formatUsdt(totalUsdt!!)
                    else -> "—"
                }

                Text(totalText, style = MaterialTheme.typography.headlineMedium)

                Text(
                    "Today's PnL: —",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                modifier = Modifier.weight(1f),
                onClick = { /* later: navigate to Deposit/Assets */ },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text("Add Funds") }

            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { /* later */ }
            ) { Text("Tasks") }
        }
    }
}

@Composable
private fun MarketsScreen() {
    var markets by remember { mutableStateOf<List<MarketDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey) {
        loading = true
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Markets",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            TextButton(onClick = { reloadKey++ }) {
                Text("Refresh", color = MaterialTheme.colorScheme.primary)
            }
        }

        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        error?.let { msg ->
            Text("Error: $msg", color = MaterialTheme.colorScheme.error)
        }

        if (!loading && error == null && markets.isEmpty()) {
            Text("No markets yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(markets) { m ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF101621),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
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
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(m.price, style = MaterialTheme.typography.bodyMedium)
                            val ch = m.change24hDouble
                            Text(
                                String.format(Locale.US, "%.2f%%", ch),
                                color = if (ch >= 0)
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
}

@Composable
private fun FuturesScreen() {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            "Futures",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            "بعداً Positions / PnL / Leverage مثل Bitunix اضافه می‌شود.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TradeScreen() {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            "Trade",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            "بعداً OrderBook + Buy/Sell panel مثل Bitunix اضافه می‌شود.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AssetsScreen(onLogout: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Assets",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            "بعداً Balances + Deposit/Withdraw history مثل Bitunix اضافه می‌شود.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Logout")
        }
    }
}

/**
 * Minimal Auth UI (fast, low-risk):
 * - Login/Register
 * - Saves token using AuthManager
 * - Sets ExchangeApi.authToken
 */
@Composable
private fun LoginScreen(onLoggedIn: (email: String, token: String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var email by remember { mutableStateOf("test@example.com") }
    var password by remember { mutableStateOf("password") }

    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Sign in",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            "Use your exchange account to see balances.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF101621),
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    )
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    )
                )

                if (loading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                error?.let {
                    Text("Error: $it", color = MaterialTheme.colorScheme.error)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        modifier = Modifier.weight(1f),
                        enabled = !loading,
                        onClick = {
                            error = null
                            loading = true
                            scope.launch {
                                try {
                                    val resp = ExchangeApi.login(email.trim(), password)
                                    // Save and notify
                                    AuthManager.saveAuth(ctx, resp.email, resp.token)
                                    onLoggedIn(resp.email, resp.token)
                                } catch (t: Throwable) {
                                    error = t.message ?: t.toString()
                                } finally {
                                    loading = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) { Text("Login") }

                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        enabled = !loading,
                        onClick = {
                            error = null
                            loading = true
                            scope.launch {
                                try {
                                    val resp = ExchangeApi.register(email.trim(), password)
                                    AuthManager.saveAuth(ctx, resp.email, resp.token)
                                    onLoggedIn(resp.email, resp.token)
                                } catch (t: Throwable) {
                                    error = t.message ?: t.toString()
                                } finally {
                                    loading = false
                                }
                            }
                        }
                    ) { Text("Register") }
                }
            }
        }

        Text(
            "Dev default: test@example.com / password",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
