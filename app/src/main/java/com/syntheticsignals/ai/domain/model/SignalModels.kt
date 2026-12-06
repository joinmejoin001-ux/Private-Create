package com.syntheticsignals.ai.domain.model

enum class SignalAction {
    BUY,
    SELL,
    WAIT
}

enum class TradingStrategy(val displayName: String, val description: String) {
    SCALPING(
        displayName = "Scalping",
        description = "Short-horizon EMA 9/21 alignment, RSI 14 momentum pullbacks, MACD histogram confirmation, and 1.5x ATR target."
    ),
    TREND_FOLLOWING(
        displayName = "Trend Following",
        description = "Sustained EMA 9/21 trend slope, MACD directional alignment, breakout above/below S/R, and 2.0x ATR target."
    )
}

enum class SignalOutcome {
    PENDING,
    WIN,
    LOSS,
    AMBIGUOUS,
    EXPIRED
}

data class IndicatorSnapshot(
    val ema9: Double,
    val ema21: Double,
    val previousEma9: Double,
    val previousEma21: Double,
    val rsi14: Double,
    val macdLine: Double,
    val macdSignal: Double,
    val macdHistogram: Double,
    val previousMacdHistogram: Double,
    val atr14: Double,
    val recentSupport: Double,
    val recentResistance: Double,
    val candlestickPattern: String,
    val trendBias: String,
    val momentumState: String
)

data class RuleEvaluationItem(
    val label: String,
    val passed: Boolean,
    val detail: String
)

data class TradingSignal(
    val id: Long = 0L,
    val signalKey: String,
    val marketName: String,
    val symbol: String,
    val action: SignalAction,
    val timestampEpochMs: Long,
    val candleEpochSeconds: Long,
    val currentPrice: Double,
    val entryReferencePrice: Double?,
    val suggestedStopLoss: Double?,
    val suggestedTakeProfit: Double?,
    val riskRewardRatio: Double?,
    val timeframe: String = "5m (300s)",
    val strategy: TradingStrategy,
    val indicators: IndicatorSnapshot,
    val rulesPassed: Int,
    val totalRules: Int,
    val ruleChecklist: List<RuleEvaluationItem>,
    val confidenceLabel: String,
    val explanation: String,
    val invalidationConditions: String,
    val outcome: SignalOutcome = SignalOutcome.PENDING,
    val evaluatedAtEpochMs: Long? = null,
    val evaluationNote: String? = null
)

data class MarketPerformance(
    val marketName: String,
    val totalSignals: Int,
    val wins: Int,
    val losses: Int,
    val ambiguous: Int,
    val expired: Int,
    val pending: Int
) {
    val resolvedDecisive: Int get() = wins + losses
    val winRatePercent: Double?
        get() = if (resolvedDecisive > 0) (wins.toDouble() / resolvedDecisive.toDouble()) * 100.0 else null
}

data class StrategyPerformance(
    val strategy: TradingStrategy,
    val totalSignals: Int,
    val wins: Int,
    val losses: Int,
    val ambiguous: Int,
    val expired: Int,
    val pending: Int
) {
    val resolvedDecisive: Int get() = wins + losses
    val winRatePercent: Double?
        get() = if (resolvedDecisive > 0) (wins.toDouble() / resolvedDecisive.toDouble()) * 100.0 else null
}

data class PerformanceSummary(
    val totalActionableSignals: Int = 0,
    val buySignals: Int = 0,
    val sellSignals: Int = 0,
    val winningSignals: Int = 0,
    val losingSignals: Int = 0,
    val ambiguousSignals: Int = 0,
    val unresolvedOrExpiredSignals: Int = 0,
    val winRatePercent: Double? = null,
    val byMarket: List<MarketPerformance> = emptyList(),
    val byStrategy: List<StrategyPerformance> = emptyList()
)
