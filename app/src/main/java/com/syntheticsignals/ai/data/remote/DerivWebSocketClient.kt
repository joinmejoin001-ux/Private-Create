package com.syntheticsignals.ai.data.remote

import com.syntheticsignals.ai.domain.model.Candle
import com.syntheticsignals.ai.domain.model.ConnectionStatus
import com.syntheticsignals.ai.domain.model.ConnectionTelemetry
import com.syntheticsignals.ai.domain.model.FeedDataMode
import com.syntheticsignals.ai.domain.model.MarketSymbol
import com.syntheticsignals.ai.domain.model.RequestedMarket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.min

sealed interface DerivWsEvent {
    data class ActiveSymbolsLoaded(val markets: List<MarketSymbol>) : DerivWsEvent
    data class CandlesHistoryLoaded(val symbol: String, val candles: List<Candle>) : DerivWsEvent
    data class TickReceived(val symbol: String, val quote: Double, val epochSeconds: Long) : DerivWsEvent
    data class ApiError(val message: String) : DerivWsEvent
}

class DerivWebSocketClient(
    private val endpointUrl: String = DERIV_PUBLIC_WS_URL
) {
    companion object {
        const val DERIV_PUBLIC_WS_URL = "wss://api.derivws.com/trading/v1/options/ws/public"
        const val CANDLE_GRANULARITY_SECONDS = 300
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var heartbeatJob: Job? = null
    private var isManuallyClosed = false
    private var reconnectAttempt = 0
    private var activeSubscribedSymbol: String? = null

    private val _telemetry = MutableStateFlow(ConnectionTelemetry())
    val telemetry: StateFlow<ConnectionTelemetry> = _telemetry.asStateFlow()

    private val _events = MutableSharedFlow<DerivWsEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<DerivWsEvent> = _events.asSharedFlow()

    fun connect() {
        isManuallyClosed = false
        reconnectJob?.cancel()
        openSocket(isReconnect = false)
    }

    fun requestActiveSymbols() {
        sendJson(JSONObject().apply {
            put("active_symbols", "brief")
        })
    }

    fun requestCandlesHistory(symbol: String, count: Int = 120) {
        sendJson(JSONObject().apply {
            put("ticks_history", symbol)
            put("adjust_start_time", 1)
            put("count", count)
            put("end", "latest")
            put("style", "candles")
            put("granularity", CANDLE_GRANULARITY_SECONDS)
        })
    }

    fun subscribeTicks(symbol: String) {
        if (activeSubscribedSymbol != null && activeSubscribedSymbol != symbol) {
            sendJson(JSONObject().apply {
                put("forget_all", "ticks")
            })
        }
        activeSubscribedSymbol = symbol
        sendJson(JSONObject().apply {
            put("ticks", symbol)
            put("subscribe", 1)
        })
    }

    fun unsubscribeAllTicks() {
        activeSubscribedSymbol = null
        sendJson(JSONObject().apply {
            put("forget_all", "ticks")
        })
    }

    fun disconnect() {
        isManuallyClosed = true
        reconnectJob?.cancel()
        heartbeatJob?.cancel()
        activeSubscribedSymbol = null
        webSocket?.close(1000, "Client lifecycle disconnect")
        webSocket = null
        _telemetry.value = ConnectionTelemetry(
            status = ConnectionStatus.DISCONNECTED,
            feedMode = FeedDataMode.NO_LIVE_FEED,
            lastUpdateEpochMs = _telemetry.value.lastUpdateEpochMs,
            errorMessage = null,
            reconnectAttempt = 0
        )
    }

    private fun openSocket(isReconnect: Boolean) {
        webSocket?.cancel()
        _telemetry.value = _telemetry.value.copy(
            status = if (isReconnect) ConnectionStatus.RECONNECTING else ConnectionStatus.CONNECTING,
            errorMessage = null
        )

        val request = Request.Builder().url(endpointUrl).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempt = 0
                _telemetry.value = ConnectionTelemetry(
                    status = ConnectionStatus.CONNECTED_LIVE,
                    feedMode = FeedDataMode.LIVE_DATA,
                    lastUpdateEpochMs = System.currentTimeMillis(),
                    errorMessage = null,
                    reconnectAttempt = 0
                )
                startHeartbeat()
                requestActiveSymbols()
                activeSubscribedSymbol?.let { sym ->
                    requestCandlesHistory(sym)
                    subscribeTicks(sym)
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                heartbeatJob?.cancel()
                if (!isManuallyClosed) {
                    scheduleReconnect("WebSocket closed ($code)")
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                heartbeatJob?.cancel()
                if (!isManuallyClosed) {
                    scheduleReconnect(t.message ?: "Network connection unavailable")
                }
            }
        })
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (true) {
                delay(20_000L)
                sendJson(JSONObject().apply { put("ping", 1) })
            }
        }
    }

    private fun scheduleReconnect(reason: String) {
        if (isManuallyClosed) return
        reconnectAttempt += 1
        _telemetry.value = _telemetry.value.copy(
            status = ConnectionStatus.RECONNECTING,
            feedMode = FeedDataMode.NO_LIVE_FEED,
            errorMessage = reason,
            reconnectAttempt = reconnectAttempt
        )
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            val backoffMs = min(30_000L, 1_500L * reconnectAttempt)
            delay(backoffMs)
            if (!isManuallyClosed) {
                openSocket(isReconnect = true)
            }
        }
    }

    private fun sendJson(obj: JSONObject) {
        webSocket?.send(obj.toString())
    }

    private fun handleMessage(raw: String) {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val now = System.currentTimeMillis()
        _telemetry.value = _telemetry.value.copy(
            status = ConnectionStatus.CONNECTED_LIVE,
            feedMode = FeedDataMode.LIVE_DATA,
            lastUpdateEpochMs = now,
            errorMessage = null
        )

        if (json.has("error")) {
            val errObj = json.optJSONObject("error")
            val msg = errObj?.optString("message") ?: "Deriv API error"
            _events.tryEmit(DerivWsEvent.ApiError(msg))
            return
        }

        when (json.optString("msg_type")) {
            "active_symbols" -> {
                val arr = json.optJSONArray("active_symbols") ?: JSONArray()
                val mapped = mapRequestedMarkets(arr)
                _events.tryEmit(DerivWsEvent.ActiveSymbolsLoaded(mapped))
            }
            "candles" -> {
                val echo = json.optJSONObject("echo_req")
                val symbol = echo?.optString("ticks_history").orEmpty()
                val arr = json.optJSONArray("candles") ?: JSONArray()
                val candles = buildList {
                    for (i in 0 until arr.length()) {
                        val c = arr.getJSONObject(i)
                        add(
                            Candle(
                                epochSeconds = c.optLong("epoch"),
                                open = c.optDouble("open"),
                                high = c.optDouble("high"),
                                low = c.optDouble("low"),
                                close = c.optDouble("close")
                            )
                        )
                    }
                }.sortedBy { it.epochSeconds }
                if (symbol.isNotBlank()) {
                    _events.tryEmit(DerivWsEvent.CandlesHistoryLoaded(symbol, candles))
                }
            }
            "tick" -> {
                val tick = json.optJSONObject("tick") ?: return
                val symbol = tick.optString("symbol")
                val quote = tick.optDouble("quote")
                val epoch = tick.optLong("epoch")
                if (symbol.isNotBlank() && !quote.isNaN()) {
                    _events.tryEmit(DerivWsEvent.TickReceived(symbol, quote, epoch))
                }
            }
        }
    }

    private fun mapRequestedMarkets(rawSymbols: JSONArray): List<MarketSymbol> {
        data class RawSym(
            val code: String,
            val name: String,
            val pip: Double,
            val isOpen: Boolean,
            val isSuspended: Boolean
        )

        val parsed = buildList {
            for (i in 0 until rawSymbols.length()) {
                val item = rawSymbols.optJSONObject(i) ?: continue
                val code = item.optString("underlying_symbol").ifBlank { item.optString("symbol") }
                val name = item.optString("underlying_symbol_name").ifBlank { item.optString("display_name") }
                if (code.isBlank() || name.isBlank()) continue
                val pip = item.optDouble("pip_size", item.optDouble("pip", 0.01))
                val open = item.optInt("exchange_is_open", 1) == 1
                val suspended = item.optInt("is_trading_suspended", 0) == 1
                add(RawSym(code, name, pip, open, suspended))
            }
        }

        return RequestedMarket.entries.map { requested ->
            val exact = parsed.firstOrNull { sym ->
                val lower = sym.name.trim().lowercase()
                requested.exactPatterns.any { lower == it }
            }
            val fallback = exact ?: parsed.firstOrNull { sym ->
                val lower = sym.name.trim().lowercase()
                requested.fallbackPatterns.any { pattern ->
                    lower.contains(pattern) && !lower.contains("(1s)")
                }
            } ?: parsed.firstOrNull { sym ->
                val lower = sym.name.trim().lowercase()
                requested.fallbackPatterns.any { lower.contains(it) }
            }

            if (fallback == null) {
                MarketSymbol(
                    requestedMarket = requested,
                    resolvedSymbol = null,
                    resolvedDisplayName = null,
                    isAvailable = false,
                    unavailableReason = "Not listed in Deriv active_symbols response",
                    pipSize = 0.01,
                    decimals = 2
                )
            } else if (!fallback.isOpen || fallback.isSuspended) {
                MarketSymbol(
                    requestedMarket = requested,
                    resolvedSymbol = fallback.code,
                    resolvedDisplayName = fallback.name,
                    isAvailable = false,
                    unavailableReason = if (fallback.isSuspended) "Trading suspended" else "Market currently closed",
                    pipSize = fallback.pip,
                    decimals = pipToDecimals(fallback.pip)
                )
            } else {
                MarketSymbol(
                    requestedMarket = requested,
                    resolvedSymbol = fallback.code,
                    resolvedDisplayName = fallback.name,
                    isAvailable = true,
                    unavailableReason = null,
                    pipSize = fallback.pip,
                    decimals = pipToDecimals(fallback.pip)
                )
            }
        }
    }

    private fun pipToDecimals(pip: Double): Int {
        if (pip <= 0.0 || pip >= 1.0) return 2
        val text = pip.toBigDecimal().toPlainString()
        val dotIdx = text.indexOf('.')
        return if (dotIdx >= 0) (text.length - dotIdx - 1).coerceIn(1, 5) else 2
    }
}
