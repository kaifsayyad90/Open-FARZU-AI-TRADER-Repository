package com.farzu.aitrader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private val http = OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { TraderScreen() } }
    }
}

@Composable
fun TraderScreen() {
    var symbol by remember { mutableStateOf("BTC/USDT") }
    var interval by remember { mutableStateOf("5t") }
    var data by remember { mutableStateOf<JSONObject?>(null) }
    var message by remember { mutableStateOf("Signal load karne ke liye Refresh dabayein.") }
    var loading by remember { mutableStateOf(false) }
    val symbols = listOf("BTC/USDT", "ETH/USDT", "SOL/USDT", "XRP/USDT", "DOGE/USDT")

    suspend fun refresh() {
        loading = true
        message = "Market data load ho raha hai…"
        try {
            val url = BuildConfig.API_BASE_URL.trimEnd('/') + "/signal?symbol=" +
                java.net.URLEncoder.encode(symbol, "UTF-8") + "&interval=$interval"
            val result = withContext(Dispatchers.IO) {
                val response = http.newCall(Request.Builder().url(url).get().build()).execute()
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) error("Backend HTTP ${response.code}: $body")
                JSONObject(body)
            }
            data = result
            message = "Updated: " + result.optString("updatedAt")
        } catch (e: Exception) {
            data = null
            message = "Connection/data error: ${e.message}"
        } finally { loading = false }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("FARZU AI TRADER", style = MaterialTheme.typography.headlineSmall)
        Text("Mudrex Futures • Signal + manual approval", color = Color(0xFF9FB2CE))
        Card { Column(Modifier.padding(14.dp)) {
            Text("PAPER / LIVE ORDER LOCKED", color = Color(0xFFFFC857))
            Text("Koi order abhi execute nahi hota. Pehle backend aur live-trading safety review zaroori hai.", style = MaterialTheme.typography.bodySmall)
        } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            var expanded by remember { mutableStateOf(false) }
            Box(Modifier.weight(1f)) {
                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(symbol) }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    symbols.forEach { s -> DropdownMenuItem(text = { Text(s) }, onClick = { symbol = s; expanded = false }) }
                }
            }
            var intervalExpanded by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { intervalExpanded = true }) { Text(if (interval == "5t") "5m" else "15m") }
                DropdownMenu(expanded = intervalExpanded, onDismissRequest = { intervalExpanded = false }) {
                    DropdownMenuItem(text = { Text("5m") }, onClick = { interval = "5t"; intervalExpanded = false })
                    DropdownMenuItem(text = { Text("15m") }, onClick = { interval = "15t"; intervalExpanded = false })
                }
            }
        }
        Button(onClick = { /* launched below */ }, enabled = false, modifier = Modifier.fillMaxWidth()) { Text("Loading…") }
        // Use a coroutine scope for the refresh action.
        val scope = rememberCoroutineScope()
        Button(onClick = { scope.launch { refresh() } }, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
            Text(if (loading) "Loading…" else "Refresh signal")
        }
        Text(message, style = MaterialTheme.typography.bodySmall, color = Color(0xFF9FB2CE))
        data?.let { d ->
            val side = d.optString("signal", "WAIT")
            Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SIGNAL", color = Color(0xFF9FB2CE))
                Text(side, style = MaterialTheme.typography.headlineMedium,
                    color = when(side) { "LONG" -> Color(0xFF32D296); "SHORT" -> Color(0xFFFF7185); else -> Color(0xFFFFC857) })
                Text(d.optString("reason"))
                Metric("Last price", d.optString("entryReference"))
                Metric("Stop loss", d.optString("stopLoss"))
                Metric("Take profit", d.optString("takeProfit"))
                Metric("RSI", d.optString("rsi"))
                Metric("Volume confirmation", d.optString("volumeConfirmed"))
            } }
        }
        Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("RISK LIMITS")
            Metric("Capital", "₹1,000")
            Metric("Max planned risk / trade", "₹20")
            Metric("Leverage ceiling", "10x")
            Text("Actual loss can exceed planned risk due to fees, slippage, gaps and liquidation.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFC857))
        } }
        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text("CONFIRM TRADE — LOCKED") }
        Text("Live trading is not enabled in this starter. Do not enter API secrets in the app.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9FB2CE))
    }
}

@Composable
fun Metric(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color(0xFF9FB2CE))
        Text(value)
    }
}
