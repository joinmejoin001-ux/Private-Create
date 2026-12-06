package com.syntheticsignals.ai.domain.model

enum class RequestedMarket(
    val requestedName: String,
    val exactPatterns: List<String>,
    val fallbackPatterns: List<String>
) {
    VOLATILITY_75(
        requestedName = "Volatility 75",
        exactPatterns = listOf("volatility 75 index", "volatility 75"),
        fallbackPatterns = listOf("volatility 75")
    ),
    VOLATILITY_100(
        requestedName = "Volatility 100",
        exactPatterns = listOf("volatility 100 index", "volatility 100"),
        fallbackPatterns = listOf("volatility 100")
    ),
    VOLATILITY_50(
        requestedName = "Volatility 50",
        exactPatterns = listOf("volatility 50 index", "volatility 50"),
        fallbackPatterns = listOf("volatility 50")
    ),
    STEP_INDEX(
        requestedName = "Step Index",
        exactPatterns = listOf("step index", "step index 100"),
        fallbackPatterns = listOf("step index")
    ),
    BOOM_1000(
        requestedName = "Boom 1000",
        exactPatterns = listOf("boom 1000 index", "boom 1000"),
        fallbackPatterns = listOf("boom 1000")
    ),
    CRASH_500(
        requestedName = "Crash 500",
        exactPatterns = listOf("crash 500 index", "crash 500"),
        fallbackPatterns = listOf("crash 500")
    ),
    BOOM_500(
        requestedName = "Boom 500",
        exactPatterns = listOf("boom 500 index", "boom 500"),
        fallbackPatterns = listOf("boom 500")
    ),
    CRASH_1000(
        requestedName = "Crash 1000",
        exactPatterns = listOf("crash 1000 index", "crash 1000"),
        fallbackPatterns = listOf("crash 1000")
    ),
    VOLATILITY_25(
        requestedName = "Volatility 25",
        exactPatterns = listOf("volatility 25 index", "volatility 25"),
        fallbackPatterns = listOf("volatility 25")
    ),
    VOLATILITY_10(
        requestedName = "Volatility 10",
        exactPatterns = listOf("volatility 10 index", "volatility 10"),
        fallbackPatterns = listOf("volatility 10")
    );
}

data class MarketSymbol(
    val requestedMarket: RequestedMarket,
    val resolvedSymbol: String?,
    val resolvedDisplayName: String?,
    val isAvailable: Boolean,
    val unavailableReason: String?,
    val pipSize: Double,
    val decimals: Int,
    val lastPrice: Double? = null,
    val previousPrice: Double? = null,
    val lastTickEpochSec: Long? = null
) {
    val priceDelta: Double?
        get() = if (lastPrice != null && previousPrice != null) lastPrice - previousPrice else null

    val priceDeltaPercent: Double?
        get() = if (lastPrice != null && previousPrice != null && previousPrice != 0.0) {
            ((lastPrice - previousPrice) / previousPrice) * 100.0
        } else null
}

data class Candle(
    val epochSeconds: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double
) {
    val isBullish: Boolean get() = close >= open
    val bodySize: Double get() = kotlin.math.abs(close - open)
    val totalRange: Double get() = kotlin.math.max(high - low, 1e-9)
    val upperWick: Double get() = high - kotlin.math.max(open, close)
    val lowerWick: Double get() = kotlin.math.min(open, close) - low
}

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED_LIVE,
    RECONNECTING,
    ERROR
}

enum class FeedDataMode {
    LIVE_DATA,
    NO_LIVE_FEED
}

data class ConnectionTelemetry(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val feedMode: FeedDataMode = FeedDataMode.NO_LIVE_FEED,
    val lastUpdateEpochMs: Long? = null,
    val errorMessage: String? = null,
    val reconnectAttempt: Int = 0
)
