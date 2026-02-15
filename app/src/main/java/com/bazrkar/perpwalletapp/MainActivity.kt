@file:Suppress("SpellCheckingInspection")

package com.bazrkar.perpwalletapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.absoluteValue

// ---------- Bitunix-like Dark Theme (local, no Gradle changes) ----------
private val BitunixDarkScheme = darkColorScheme(
    background = Color(0xFF0B0F14),
    surface = Color(0xFF101621),
    onSurface = Color(0xFFE6E8EE),
    onSurfaceVariant = Color(0xFF9AA4B2),
    primary = Color(0xFF22C55E), // Bitunix-like green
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
    var authed by remember { mutableStateOf(!AuthManager.getToken(ctx).isNullOrBlank()) }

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

// ------------------------ helpers ------------------------

private fun parseDecimalSafe(value: String?): BigDecimal {
    if (value.isNullOrBlank()) return BigDecimal.ZERO
    return try {
        BigDecimal(value.trim())
    } catch (_: Throwable) {
        BigDecimal.ZERO
    }
}

private fun formatUsdt2(value: BigDecimal): String {
    val rounded = value.setScale(2, RoundingMode.DOWN)
    return "$" + rounded.toPlainString()
}

private fun formatQty(value: BigDecimal): String {
    val scaled = value.setScale(8, RoundingMode.DOWN).stripTrailingZeros()
    return scaled.toPlainString()
}

private fun buildPriceMap(markets: List<MarketDto>): Map<String, BigDecimal> {
    val map = HashMap<String, BigDecimal>()
    for (m in markets) {
        map[m.symbol.uppercase(Locale.US)] = parseDecimalSafe(m.price)
    }
    return map
}

private fun estimateUsdtValue(
    assetSymbol: String,
    amount: BigDecimal,
    priceMap: Map<String, BigDecimal>
): BigDecimal {
    val sym = assetSymbol.uppercase(Locale.US)
    if (sym == "USDT") return amount
    val pair = sym + "USDT"
    val px = priceMap[pair] ?: BigDecimal.ZERO
    return amount.multiply(px)
}

private fun formatSignedAmount(amount: BigDecimal): String {
    return if (amount.signum() >= 0) "+${amount.toPlainString()}" else amount.toPlainString()
}

private fun maskAddressLike(value: String?): String? {
    if (value.isNullOrBlank()) return null
    val s = value.trim()
    if (s.length <= 10) return s
    return s.take(3) + "***" + s.takeLast(4)
}

private fun parseSymbolParts(symbol: String): Pair<String, String> {
    val s = symbol.trim()
    return if (s.contains("/")) {
        val p = s.split("/")
        (p.getOrNull(0) ?: s).uppercase(Locale.US) to (p.getOrNull(1) ?: "USDT").uppercase(Locale.US)
    } else {
        if (s.uppercase(Locale.US).endsWith("USDT") && s.length > 4) {
            s.dropLast(4).uppercase(Locale.US) to "USDT"
        } else {
            s.uppercase(Locale.US) to "USDT"
        }
    }
}

// ------------------------ UI blocks (Bitunix-like) ------------------------

@Composable
private fun TopValueCard(
    title: String,
    valueText: String,
    pnlText: String,
    showValue: Boolean,
    onToggleShow: () -> Unit,
    onRefresh: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF101621),
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "Toggle",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onToggleShow() }
                    )
                    if (onRefresh != null) {
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = onRefresh) {
                            Text("Refresh", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            Text(
                if (showValue) valueText else "••••",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                pnlText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChangeChip(changePercent: Double) {
    val positive = changePercent >= 0
    val bg = if (positive) Color(0xFF123A22) else Color(0xFF3A1616)
    val fg = if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error

    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            String.format(Locale.US, "%.2f%%", changePercent),
            color = fg,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun QuickActionsRow(labels: List<String>) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(labels) { label ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF101621))
                        .clickable { /* later */ },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label.take(1),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SectionHeader(
    left: String,
    right: String? = null,
    onRightClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(left, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        if (right != null) {
            Text(
                right,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.clickable(enabled = onRightClick != null) {
                    onRightClick?.invoke()
                }
            )
        }
    }
}

// ------------------------ Screens ------------------------

@Composable
private fun HomeScreen() {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    var meEmail by remember { mutableStateOf<String?>(null) }
    var markets by remember { mutableStateOf<List<MarketDto>>(emptyList()) }
    var balances by remember { mutableStateOf<List<BalanceDto>>(emptyList()) }

    var totalUsdt by remember { mutableStateOf<BigDecimal?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey) {
        loading = true
        try {
            val home = ExchangeApi.getHome()
            meEmail = home.me?.email
            markets = home.markets
            balances = home.balances

            val priceMap = buildPriceMap(home.markets)
            val total = home.balances.fold(BigDecimal.ZERO) { acc, b ->
                acc + estimateUsdtValue(
                    assetSymbol = b.symbol,
                    amount = parseDecimalSafe(b.balance),
                    priceMap = priceMap
                )
            }

            totalUsdt = total
            error = null
        } catch (t: Throwable) {
            error = t.message ?: t.toString()
            totalUsdt = null
            markets = emptyList()
            balances = emptyList()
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

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "Overview",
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

        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        error?.let { Text("Error: $it", color = MaterialTheme.colorScheme.error) }

        val totalText = when {
            loading -> "Loading…"
            totalUsdt != null -> formatUsdt2(totalUsdt!!)
            else -> "—"
        }

        var showValue by remember { mutableStateOf(true) }

        TopValueCard(
            title = "Total Assets (USDT)",
            valueText = totalText,
            pnlText = "Today's PnL: +$0.00 (0.00%)",
            showValue = showValue,
            onToggleShow = { showValue = !showValue },
            onRefresh = { reloadKey++ }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                modifier = Modifier.weight(1f),
                onClick = { /* later */ },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text("Add Funds") }

            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { /* later */ },
                shape = RoundedCornerShape(999.dp)
            ) { Text("Tasks") }
        }

        Spacer(Modifier.height(2.dp))

        Text(
            "Hot Spot",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (!loading && error == null && markets.isEmpty()) {
            Text("No markets yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(markets.take(10)) { m ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101621))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(m.symbol, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${m.base}/${m.quote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(m.price, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            ChangeChip(m.change24hDouble)
                        }
                    }
                }
            }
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
            Text("Markets", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            TextButton(onClick = { reloadKey++ }) {
                Text("Refresh", color = MaterialTheme.colorScheme.primary)
            }
        }

        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        error?.let { Text("Error: $it", color = MaterialTheme.colorScheme.error) }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(markets) { m ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101621))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(m.symbol, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${m.vol24h ?: "0"} vol",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(m.price, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            ChangeChip(m.change24hDouble)
                        }
                    }
                }
            }
        }
    }
}

private enum class AssetsTab { OVERVIEW, SPOT }
private enum class SpotListTab { CRYPTO, FIAT }

@Composable
private fun AssetsScreen(onLogout: () -> Unit) {
    var tab by remember { mutableStateOf(AssetsTab.OVERVIEW) }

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
            Text("Assets", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(999.dp)
            ) { Text("Logout") }
        }

        TabRow(
            selectedTabIndex = if (tab == AssetsTab.OVERVIEW) 0 else 1,
            containerColor = Color(0xFF0F1520),
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = tab == AssetsTab.OVERVIEW,
                onClick = { tab = AssetsTab.OVERVIEW },
                text = { Text("Overview") }
            )
            Tab(
                selected = tab == AssetsTab.SPOT,
                onClick = { tab = AssetsTab.SPOT },
                text = { Text("Spot") }
            )
        }

        when (tab) {
            AssetsTab.OVERVIEW -> AssetsOverviewPanel()
            AssetsTab.SPOT -> SpotWalletPanel()
        }
    }
}

@Composable
private fun AssetsOverviewPanel() {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    var markets by remember { mutableStateOf<List<MarketDto>>(emptyList()) }
    var balances by remember { mutableStateOf<List<BalanceDto>>(emptyList()) }
    var totalUsdt by remember { mutableStateOf<BigDecimal?>(null) }

    var reloadKey by remember { mutableIntStateOf(0) }
    var showValue by remember { mutableStateOf(true) }

    LaunchedEffect(reloadKey) {
        loading = true
        try {
            val home = ExchangeApi.getHome()
            markets = home.markets
            balances = home.balances

            val priceMap = buildPriceMap(home.markets)
            val total = home.balances.fold(BigDecimal.ZERO) { acc, b ->
                acc + estimateUsdtValue(b.symbol, parseDecimalSafe(b.balance), priceMap)
            }
            totalUsdt = total
            error = null
        } catch (t: Throwable) {
            error = t.message ?: t.toString()
            totalUsdt = null
            markets = emptyList()
            balances = emptyList()
        } finally {
            loading = false
        }
    }

    if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    error?.let { Text("Error: $it", color = MaterialTheme.colorScheme.error) }

    val totalText = when {
        loading -> "Loading…"
        totalUsdt != null -> formatUsdt2(totalUsdt!!)
        else -> "—"
    }

    TopValueCard(
        title = "Total Assets (USDT)",
        valueText = totalText,
        pnlText = "Today's PnL: +$0.00 (0.00%)",
        showValue = showValue,
        onToggleShow = { showValue = !showValue },
        onRefresh = { reloadKey++ }
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101621))
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Assets", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            HorizontalDivider(color = Color(0xFF1B2433))

            val priceMap = buildPriceMap(markets)
            val spotUsdt = balances.fold(BigDecimal.ZERO) { acc, b ->
                acc + estimateUsdtValue(b.symbol, parseDecimalSafe(b.balance), priceMap)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Spot", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatUsdt2(spotUsdt), color = MaterialTheme.colorScheme.onSurface)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Futures", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$0.00", color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun SpotWalletPanel() {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    var markets by remember { mutableStateOf<List<MarketDto>>(emptyList()) }
    var balances by remember { mutableStateOf<List<BalanceDto>>(emptyList()) }
    var entries by remember { mutableStateOf<List<WalletEntryDto>>(emptyList()) }

    var spotUsdt by remember { mutableStateOf<BigDecimal?>(null) }

    var hideZero by remember { mutableStateOf(true) }
    var queryOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    var listTab by remember { mutableStateOf(SpotListTab.CRYPTO) }

    var reloadKey by remember { mutableIntStateOf(0) }
    var showValue by remember { mutableStateOf(true) }

    LaunchedEffect(reloadKey) {
        loading = true
        try {
            val home = ExchangeApi.getHome()
            markets = home.markets
            balances = home.balances

            entries = try {
                ExchangeApi.getWalletEntries()
            } catch (_: Throwable) {
                emptyList()
            }

            val priceMap = buildPriceMap(home.markets)
            val total = home.balances.fold(BigDecimal.ZERO) { acc, b ->
                acc + estimateUsdtValue(b.symbol, parseDecimalSafe(b.balance), priceMap)
            }
            spotUsdt = total
            error = null
        } catch (t: Throwable) {
            error = t.message ?: t.toString()
            markets = emptyList()
            balances = emptyList()
            entries = emptyList()
            spotUsdt = null
        } finally {
            loading = false
        }
    }

    if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    error?.let { Text("Error: $it", color = MaterialTheme.colorScheme.error) }

    val spotText = when {
        loading -> "Loading…"
        spotUsdt != null -> formatUsdt2(spotUsdt!!)
        else -> "—"
    }

    TopValueCard(
        title = "Spot Value (USDT)",
        valueText = spotText,
        pnlText = "Today's PnL: +$0.00 (0.00%)",
        showValue = showValue,
        onToggleShow = { showValue = !showValue },
        onRefresh = { reloadKey++ }
    )

    QuickActionsRow(labels = listOf("Deposit", "Withdraw", "Transfer", "Convert", "Auto"))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101621))
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Hide 0 balance assets",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.width(10.dp))
                    Switch(checked = hideZero, onCheckedChange = { hideZero = it })
                }

                Icon(
                    Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .clickable { queryOpen = !queryOpen }
                )
            }

            if (queryOpen) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Search asset") }
                )
            }
        }
    }

    TabRow(
        selectedTabIndex = if (listTab == SpotListTab.CRYPTO) 0 else 1,
        containerColor = Color(0xFF0F1520),
        contentColor = MaterialTheme.colorScheme.primary
    ) {
        Tab(
            selected = listTab == SpotListTab.CRYPTO,
            onClick = { listTab = SpotListTab.CRYPTO },
            text = { Text("Crypto") }
        )
        Tab(
            selected = listTab == SpotListTab.FIAT,
            onClick = { listTab = SpotListTab.FIAT },
            text = { Text("Fiat") }
        )
    }

    val priceMap = buildPriceMap(markets)

    val cryptoOnly = balances
        .filter { it.symbol.uppercase(Locale.US) != "IRR" && it.symbol.uppercase(Locale.US) != "USD" }

    val filtered = cryptoOnly
        .map { b ->
            val amount = parseDecimalSafe(b.balance)
            val usdtValue = estimateUsdtValue(b.symbol, amount, priceMap)
            Triple(b, amount, usdtValue)
        }
        .filter { (b, amount, _) ->
            val okZero = if (hideZero) amount > BigDecimal.ZERO else true
            val okQuery = query.isBlank() || b.symbol.contains(query.trim(), ignoreCase = true)
            okZero && okQuery
        }
        .sortedByDescending { it.third }

    when (listTab) {
        SpotListTab.CRYPTO -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF101621))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(left = "Assets", right = "Tiny Swap")
                    HorizontalDivider(color = Color(0xFF1B2433))
                    if (filtered.isEmpty()) {
                        Text("No assets", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered) { (b, amount, usdtValue) ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF101621))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0F1520)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        b.symbol.take(1).uppercase(),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        b.symbol,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        formatQty(amount),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    if (showValue) "≈ ${formatUsdt2(usdtValue)}" else "≈ ••••",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    if (showValue) formatQty(amount) else "••••",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        SpotListTab.FIAT -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF101621))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Fiat (coming soon)", color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "مثل Bitunix فعلاً خالی می‌مونه تا فیات را اضافه کنیم.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (entries.isNotEmpty()) {
        Spacer(Modifier.height(6.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101621))
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(left = "Recent", right = "View all")
                HorizontalDivider(color = Color(0xFF1B2433))

                val recent = entries.take(3)
                recent.forEachIndexed { idx, e ->
                    val asset = (e.asset ?: "—").uppercase(Locale.US)
                    val amount = parseDecimalSafe(e.amount)
                    val signed = formatSignedAmount(amount)
                    val type = e.type ?: "entry"
                    val time = e.created_at ?: ""
                    val metaText = when (val m = e.meta) {
                        is String -> maskAddressLike(m)
                        else -> null
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                metaText ?: type,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                time,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            "$signed $asset",
                            color = if (amount.signum() >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (idx != recent.lastIndex) HorizontalDivider(color = Color(0xFF1B2433))
                }
            }
        }
    }
}

// ------------------------ Trade (Spot like Bitunix) ------------------------

private enum class TradeSide { BUY, SELL }
private enum class TradeType { LIMIT, MARKET }

private data class BookRow(
    val price: BigDecimal,
    val qty: BigDecimal,
    val isAsk: Boolean
)

private fun seededFloat(seed: Int): Double {
    val x = (seed * 1103515245 + 12345)
    val v = (x ushr 16) and 0x7FFF
    return v / 32767.0
}

private fun generatePseudoOrderBook(symbol: String, mid: BigDecimal): List<BookRow> {
    val (base, _) = parseSymbolParts(symbol)
    val midD = mid.toDouble().takeIf { it > 0 } ?: 1.0
    val step = (midD * 0.00015).coerceAtLeast(0.01)
    val levels = 12

    val sHash = symbol.hashCode().absoluteValue + base.hashCode().absoluteValue
    val asks = (1..levels).map { i ->
        val px = midD + step * i
        val r = seededFloat(sHash + i * 19)
        val q = (r * 0.8 + 0.05)
        BookRow(
            price = BigDecimal(px).setScale(2, RoundingMode.DOWN),
            qty = BigDecimal(q).setScale(5, RoundingMode.DOWN),
            isAsk = true
        )
    }.reversed()

    val bids = (1..levels).map { i ->
        val px = midD - step * i
        val r = seededFloat(sHash + i * 23)
        val q = (r * 0.8 + 0.05)
        BookRow(
            price = BigDecimal(px).setScale(2, RoundingMode.DOWN),
            qty = BigDecimal(q).setScale(5, RoundingMode.DOWN),
            isAsk = false
        )
    }

    return asks + bids
}

@Composable
private fun TradeScreen() {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    var markets by remember { mutableStateOf<List<MarketDto>>(emptyList()) }
    var balances by remember { mutableStateOf<List<BalanceDto>>(emptyList()) }

    var reloadKey by remember { mutableIntStateOf(0) }

    var selectedSymbol by remember { mutableStateOf("BTCUSDT") }
    var symbolMenuOpen by remember { mutableStateOf(false) }

    var side by remember { mutableStateOf(TradeSide.BUY) }
    var type by remember { mutableStateOf(TradeType.LIMIT) }

    var limitPriceText by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var usePercent by remember { mutableStateOf(0f) }

    // order UI state
    var orderLoading by remember { mutableStateOf(false) }
    var orderMessage by remember { mutableStateOf<String?>(null) }
    var orderError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reloadKey) {
        loading = true
        try {
            val home = ExchangeApi.getHome()
            markets = home.markets
            balances = home.balances

            if (markets.isNotEmpty()) {
                val normalized = selectedSymbol.uppercase(Locale.US)
                val exists = markets.any { it.symbol.uppercase(Locale.US) == normalized }
                if (!exists) selectedSymbol = markets.first().symbol.uppercase(Locale.US)
            }

            error = null
        } catch (t: Throwable) {
            error = t.message ?: t.toString()
            markets = emptyList()
            balances = emptyList()
        } finally {
            loading = false
        }
    }

    val normalized = selectedSymbol.uppercase(Locale.US)
    val selectedMarket = markets.firstOrNull { it.symbol.uppercase(Locale.US) == normalized }
    val marketId = selectedMarket?.id
    val mid = parseDecimalSafe(selectedMarket?.price)

    val (base, quote) = parseSymbolParts(normalized)

    val baseBal = balances.firstOrNull { it.symbol.uppercase(Locale.US) == base }?.balance
    val quoteBal = balances.firstOrNull { it.symbol.uppercase(Locale.US) == quote }?.balance
    val baseAvail = parseDecimalSafe(baseBal)
    val quoteAvail = parseDecimalSafe(quoteBal)

    val book = remember(normalized, mid) { generatePseudoOrderBook(normalized, mid) }

    LaunchedEffect(usePercent, side, type, mid, quoteAvail, baseAvail, limitPriceText) {
        val p = usePercent.coerceIn(0f, 1f)
        if (p <= 0f) return@LaunchedEffect

        if (side == TradeSide.BUY) {
            val spend = quoteAvail.multiply(BigDecimal(p.toDouble()))
            if (type == TradeType.MARKET) {
                // برای Market Buy بهتره spend (quote) داشته باشیم؛ ولی چون UI amountText "Amount(base)" هست،
                // ما baseQty رو از روی mid تخمین می‌زنیم.
                val qty = if (mid > BigDecimal.ZERO) spend.divide(mid, 8, RoundingMode.DOWN) else BigDecimal.ZERO
                amountText = qty.toPlainString()
            } else {
                val lp = parseDecimalSafe(limitPriceText).takeIf { it > BigDecimal.ZERO } ?: mid
                val qty = if (lp > BigDecimal.ZERO) spend.divide(lp, 8, RoundingMode.DOWN) else BigDecimal.ZERO
                amountText = qty.toPlainString()
            }
        } else {
            val qty = baseAvail.multiply(BigDecimal(p.toDouble())).setScale(8, RoundingMode.DOWN)
            amountText = qty.toPlainString()
        }
    }

    val scope = rememberCoroutineScope()

    fun submitOrder() {
        orderMessage = null
        orderError = null

        val mId = marketId
        if (mId == null) {
            orderError = "Market ID is missing (markets API must include id)."
            return
        }

        val qtyBase = parseDecimalSafe(amountText)
        if (qtyBase <= BigDecimal.ZERO) {
            orderError = "Amount must be > 0"
            return
        }

        if (type == TradeType.LIMIT) {
            val px = parseDecimalSafe(limitPriceText)
            if (px <= BigDecimal.ZERO) {
                orderError = "Limit price must be > 0"
                return
            }
        }

        orderLoading = true
        scope.launch {
            try {
                val res = if (type == TradeType.LIMIT) {
                    // limit: amount=base qty, price=quote
                    val px = parseDecimalSafe(limitPriceText).setScale(8, RoundingMode.DOWN).stripTrailingZeros().toPlainString()
                    ExchangeApi.placeLimitOrder(
                        marketId = mId,
                        side = if (side == TradeSide.BUY) "buy" else "sell",
                        amount = qtyBase.setScale(8, RoundingMode.DOWN).stripTrailingZeros().toPlainString(),
                        price = px,
                        clientOrderId = null,
                        idempotencyKey = null
                    )
                } else {
                    // market:
                    if (side == TradeSide.BUY) {
                        // API expects quote_amount; UI gives base qty => تبدیل به quote با mid
                        val quoteAmount = qtyBase.multiply(mid).setScale(8, RoundingMode.DOWN)
                            .stripTrailingZeros().toPlainString()
                        ExchangeApi.placeMarketBuy(
                            marketId = mId,
                            quoteAmount = quoteAmount,
                            clientOrderId = null,
                            idempotencyKey = null
                        )
                    } else {
                        ExchangeApi.placeMarketSell(
                            marketId = mId,
                            amount = qtyBase.setScale(8, RoundingMode.DOWN).stripTrailingZeros().toPlainString(),
                            clientOrderId = null,
                            idempotencyKey = null
                        )
                    }
                }

                val oid = res.order?.id?.toString() ?: "—"
                orderMessage = "Order placed. id=$oid"
            } catch (t: Throwable) {
                orderError = "Order error: ${t.message ?: t.toString()}"
            } finally {
                orderLoading = false
            }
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
            Column {
                Text("Spot", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "Trade like Bitunix (UI-first)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { reloadKey++ }) {
                Text("Refresh", color = MaterialTheme.colorScheme.primary)
            }
        }

        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        error?.let { Text("Error: $it", color = MaterialTheme.colorScheme.error) }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101621))
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0F1520))
                                .clickable { symbolMenuOpen = true }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                normalized,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("▼", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        DropdownMenu(
                            expanded = symbolMenuOpen,
                            onDismissRequest = { symbolMenuOpen = false },
                            containerColor = Color(0xFF101621)
                        ) {
                            val list = markets.map { it.symbol.uppercase(Locale.US) }
                                .distinct()
                                .sorted()
                                .take(60)

                            list.forEach { sym ->
                                DropdownMenuItem(
                                    text = { Text(sym, color = MaterialTheme.colorScheme.onSurface) },
                                    onClick = {
                                        selectedSymbol = sym
                                        symbolMenuOpen = false
                                        usePercent = 0f
                                        orderMessage = null
                                        orderError = null
                                    }
                                )
                            }

                            if (markets.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("No markets", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                    onClick = { symbolMenuOpen = false }
                                )
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            selectedMarket?.price ?: "—",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (selectedMarket != null) {
                            ChangeChip(selectedMarket.change24hDouble)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = { /* later */ },
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("Chart") }

                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = { /* later */ },
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("More") }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= 520.dp

            if (wide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SpotOrderBookPanel(
                        modifier = Modifier.weight(1f),
                        book = book,
                        mid = mid
                    )

                    SpotOrderFormPanel(
                        modifier = Modifier.weight(1f),
                        base = base,
                        quote = quote,
                        baseAvail = baseAvail,
                        quoteAvail = quoteAvail,
                        mid = mid,
                        side = side,
                        onSideChange = { side = it; usePercent = 0f; orderMessage = null; orderError = null },
                        type = type,
                        onTypeChange = { type = it; usePercent = 0f; orderMessage = null; orderError = null },
                        limitPriceText = limitPriceText,
                        onLimitPriceText = { limitPriceText = it },
                        amountText = amountText,
                        onAmountText = { amountText = it },
                        percent = usePercent,
                        onPercentChange = { usePercent = it },
                        isSubmitting = orderLoading,
                        message = orderMessage,
                        error = orderError,
                        onSubmit = { submitOrder() }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SpotOrderBookPanel(
                            modifier = Modifier.fillMaxWidth(),
                            book = book,
                            mid = mid
                        )
                    }
                    item {
                        SpotOrderFormPanel(
                            modifier = Modifier.fillMaxWidth(),
                            base = base,
                            quote = quote,
                            baseAvail = baseAvail,
                            quoteAvail = quoteAvail,
                            mid = mid,
                            side = side,
                            onSideChange = { side = it; usePercent = 0f; orderMessage = null; orderError = null },
                            type = type,
                            onTypeChange = { type = it; usePercent = 0f; orderMessage = null; orderError = null },
                            limitPriceText = limitPriceText,
                            onLimitPriceText = { limitPriceText = it },
                            amountText = amountText,
                            onAmountText = { amountText = it },
                            percent = usePercent,
                            onPercentChange = { usePercent = it },
                            isSubmitting = orderLoading,
                            message = orderMessage,
                            error = orderError,
                            onSubmit = { submitOrder() }
                        )
                    }
                    item {
                        SpotOpenOrdersPanel(marketId = marketId)
                    }
                    item { Spacer(Modifier.height(18.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SpotOrderBookPanel(
    modifier: Modifier,
    book: List<BookRow>,
    mid: BigDecimal
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101621))
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Orderbook", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                Text(
                    "Mid: ${if (mid > BigDecimal.ZERO) mid.setScale(2, RoundingMode.DOWN).toPlainString() else "—"}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Price", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Text("Amount", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }

            HorizontalDivider(color = Color(0xFF1B2433))

            val asks = book.filter { it.isAsk }
            val bids = book.filter { !it.isAsk }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                asks.forEach { r ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            r.price.toPlainString(),
                            color = Color(0xFFF87171),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            r.qty.toPlainString(),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFF1B2433))

                bids.forEach { r ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            r.price.toPlainString(),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            r.qty.toPlainString(),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    "Orderbook is local/mock until we add spot orderbook API.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun SpotOrderFormPanel(
    modifier: Modifier,
    base: String,
    quote: String,
    baseAvail: BigDecimal,
    quoteAvail: BigDecimal,
    mid: BigDecimal,
    side: TradeSide,
    onSideChange: (TradeSide) -> Unit,
    type: TradeType,
    onTypeChange: (TradeType) -> Unit,
    limitPriceText: String,
    onLimitPriceText: (String) -> Unit,
    amountText: String,
    onAmountText: (String) -> Unit,
    percent: Float,
    onPercentChange: (Float) -> Unit,
    isSubmitting: Boolean,
    message: String?,
    error: String?,
    onSubmit: () -> Unit
) {
    val buySelected = side == TradeSide.BUY
    val buyColor = MaterialTheme.colorScheme.primary
    val sellColor = MaterialTheme.colorScheme.error

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101621))
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { onSideChange(TradeSide.BUY) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (buySelected) buyColor else Color(0xFF0F1520),
                        contentColor = if (buySelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                ) { Text("Buy") }

                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { onSideChange(TradeSide.SELL) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!buySelected) sellColor else Color(0xFF0F1520),
                        contentColor = if (!buySelected) Color(0xFF0B0F14) else MaterialTheme.colorScheme.onSurface
                    )
                ) { Text("Sell") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { onTypeChange(TradeType.LIMIT) },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        "Limit",
                        color = if (type == TradeType.LIMIT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { onTypeChange(TradeType.MARKET) },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        "Market",
                        color = if (type == TradeType.MARKET) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (type == TradeType.LIMIT) {
                OutlinedTextField(
                    value = limitPriceText,
                    onValueChange = { onLimitPriceText(it) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Order price ($quote)") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    )
                )
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1520))
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Market Price", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        Text(
                            if (mid > BigDecimal.ZERO) mid.setScale(2, RoundingMode.DOWN).toPlainString() else "—",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { onAmountText(it) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Amount ($base)") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                )
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Slider(
                    value = percent,
                    onValueChange = { onPercentChange(it.coerceIn(0f, 1f)) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%").forEach { (p, label) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0F1520))
                                .clickable { onPercentChange(p) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1520))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Available", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$quote:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatQty(quoteAvail), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$base:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatQty(baseAvail), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            message?.let {
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }

            val btnText = if (buySelected) "Buy $base" else "Sell $base"
            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSubmitting,
                onClick = onSubmit,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (buySelected) buyColor else sellColor,
                    contentColor = if (buySelected) MaterialTheme.colorScheme.onPrimary else Color(0xFF0B0F14)
                )
            ) {
                Text(if (isSubmitting) "Submitting..." else btnText, fontWeight = FontWeight.SemiBold)
            }

            Text(
                "Now connected to /api/orders (limit/market).",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun SpotOpenOrdersPanel(marketId: Long?) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var orders by remember { mutableStateOf<List<OrderDto>>(emptyList()) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey, marketId) {
        loading = true
        error = null
        try {
            orders = ExchangeApi.getOpenOrders(marketId = marketId, perPage = 20)
        } catch (t: Throwable) {
            error = t.message ?: t.toString()
            orders = emptyList()
        } finally {
            loading = false
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101621))
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(
                left = "Open Orders",
                right = if (loading) "…" else orders.size.toString(),
                onRightClick = { reloadKey++ }
            )
            HorizontalDivider(color = Color(0xFF1B2433))

            error?.let { Text("Error: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            if (!loading && error == null && orders.isEmpty()) {
                Text("No open orders.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            orders.take(10).forEachIndexed { idx, o ->
                val side = (o.side ?: "—").uppercase(Locale.US)
                val type = (o.type ?: "—").uppercase(Locale.US)
                val status = (o.status ?: "—").uppercase(Locale.US)
                val px = o.price ?: "—"
                val amt = o.amount ?: (o.quote_amount ?: "—")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("$side $type", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        Text("status: $status", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("px: $px", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        Text("amt: $amt", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (idx != orders.take(10).lastIndex) HorizontalDivider(color = Color(0xFF1B2433))
            }

            TextButton(
                onClick = { scope.launch { reloadKey++ } },
                enabled = !loading
            ) { Text("Refresh", color = MaterialTheme.colorScheme.primary) }
        }
    }
}

@Composable
private fun FuturesScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Futures", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(
            "فاز بعدی: Positions / PnL / Leverage دقیقاً مثل Bitunix (با API های futures).",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Minimal Auth UI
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
            shape = RoundedCornerShape(16.dp),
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

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        modifier = Modifier.weight(1f),
                        enabled = !loading,
                        onClick = {
                            error = null
                            loading = true
                            scope.launch {
                                try {
                                    val resp = ExchangeApi.login(email.trim(), password)
                                    AuthManager.saveAuth(ctx, resp.email, resp.token)
                                    onLoggedIn(resp.email, resp.token)
                                } catch (t: Throwable) {
                                    error = t.message ?: t.toString()
                                } finally {
                                    loading = false
                                }
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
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
                        },
                        shape = RoundedCornerShape(999.dp)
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
