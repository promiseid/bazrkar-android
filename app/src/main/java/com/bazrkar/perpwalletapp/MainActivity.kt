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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AuthManager.getToken(this)?.let { savedToken ->
            ExchangeApi.authToken = savedToken
        }

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BitunixLikeRoot()
                }
            }
        }
    }
}

private enum class MainTab { HOME, MARKETS, FUTURES, TRADE, ASSETS }

@Composable
private fun BitunixLikeRoot() {
    var currentTab by remember { mutableStateOf(MainTab.HOME) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == MainTab.HOME,
                    onClick = { currentTab = MainTab.HOME },
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = currentTab == MainTab.MARKETS,
                    onClick = { currentTab = MainTab.MARKETS },
                    icon = { Icon(Icons.Filled.Star, contentDescription = "Markets") },
                    label = { Text("Markets") }
                )
                NavigationBarItem(
                    selected = currentTab == MainTab.FUTURES,
                    onClick = { currentTab = MainTab.FUTURES },
                    icon = { Icon(Icons.Filled.Info, contentDescription = "Futures") },
                    label = { Text("Futures") }
                )
                NavigationBarItem(
                    selected = currentTab == MainTab.TRADE,
                    onClick = { currentTab = MainTab.TRADE },
                    icon = { Icon(Icons.Filled.Info, contentDescription = "Trade") },
                    label = { Text("Trade") }
                )
                NavigationBarItem(
                    selected = currentTab == MainTab.ASSETS,
                    onClick = { currentTab = MainTab.ASSETS },
                    icon = { Icon(Icons.Filled.Person, contentDescription = "Assets") },
                    label = { Text("Assets") }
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
                MainTab.ASSETS -> AssetsScreen()
            }
        }
    }
}

@Composable
private fun HomeScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Home", style = MaterialTheme.typography.titleLarge)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Total Balance (USDT)", style = MaterialTheme.typography.labelMedium)
                Text("—", style = MaterialTheme.typography.headlineMedium)
                Text("Today's PnL: —", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(modifier = Modifier.weight(1f), onClick = { }) { Text("Add Funds") }
            OutlinedButton(modifier = Modifier.weight(1f), onClick = { }) { Text("Tasks") }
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
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Markets", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { reloadKey++ }) { Text("Refresh") }
        }

        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

        error?.let { msg ->
            Text("Error: $msg", color = MaterialTheme.colorScheme.error)
        }

        if (!loading && error == null && markets.isEmpty()) {
            Text("No markets yet.")
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(markets) { m ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(m.symbol, style = MaterialTheme.typography.titleMedium)
                            Text("${m.base}/${m.quote}", style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(m.price, style = MaterialTheme.typography.bodyMedium)
                            val ch = m.change24hDouble
                            Text(
                                String.format(Locale.US, "%.2f%%", ch),
                                color = if (ch >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun FuturesScreen() {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Futures", style = MaterialTheme.typography.titleLarge)
        Text("بعداً Positions / PnL / Leverage مثل Bitunix اضافه می‌شود.")
    }
}

@Composable private fun TradeScreen() {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Trade", style = MaterialTheme.typography.titleLarge)
        Text("بعداً OrderBook + Buy/Sell panel مثل Bitunix اضافه می‌شود.")
    }
}

@Composable private fun AssetsScreen() {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Assets", style = MaterialTheme.typography.titleLarge)
        Text("بعداً Balances + Deposit/Withdraw history مثل Bitunix اضافه می‌شود.")
    }
}
