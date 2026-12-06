package com.syntheticsignals.ai.domain.analysis

import com.syntheticsignals.ai.domain.model.Candle
import com.syntheticsignals.ai.domain.model.IndicatorSnapshot
import com.syntheticsignals.ai.domain.model.RuleEvaluationItem
import com.syntheticsignals.ai.domain.model.SignalAction
import com.syntheticsignals.ai.domain.model.TradingSignal
import com.syntheticsignals.ai.domain.model.TradingStrategy
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

object SignalEngine {

    private const val MIN_CANDLES_REQUIRED = 35

    fun analyze(
        marketName: String,
        symbol: String,
        candles: List<Candle>,
        livePrice: Double,
        strategy: TradingStrategy,
        decimals: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): TradingSignal? {
        if (candles.size < MIN_CANDLES_REQUIRED) return null

        val closes = candles.map { it.close }
        val ema9Series = TechnicalIndicators.calculateEmaSeries(closes, 9)
        val ema21Series = TechnicalIndicators.calculateEmaSeries(closes, 21)
        val rsiSeries = TechnicalIndicators.calculateRsiSeries(closes, 14)
        val macd = TechnicalIndicators.calculateMacd(closes, 12, 26, 9)
        val atrSeries = TechnicalIndicators.calculateAtrSeries(candles, 14)

        val lastIdx = candles.lastIndex
        val prevIdx = lastIdx - 1
        val lastCandle = candles[lastIdx]

        val ema9 = ema9Series[lastIdx]
        val ema21 = ema21Series[lastIdx]
        val prevEma9 = ema9Series[prevIdx]
        val prevEma21 = ema21Series[prevIdx]
        val rsi14 = rsiSeries[lastIdx]
        val macdLine = macd.macdSeries[lastIdx]
        val macdSignal = macd.signalSeries[lastIdx]
        val macdHist = macd.histogramSeries[lastIdx]
        val prevMacdHist = macd.histogramSeries[prevIdx]
        val atr14 = max(atrSeries[lastIdx], livePrice * 0.0005)

        val sr = TechnicalIndicators.findRecentSupportResistance(candles.dropLast(1), lookback = 24)
        val pattern = TechnicalIndicators.detectCandlestickPattern(candles)

        val trendBias = when {
            ema9 > ema21 && ema9 >= prevEma9 -> "Bullish (EMA 9 > EMA 21)"
            ema9 < ema21 && ema9 <= prevEma9 -> "Bearish (EMA 9 < EMA 21)"
            else -> "Mixed / Consolidating"
        }

        val momentumState = when {
            rsi14 >= 70.0 -> "Overbought (RSI ${fmt(rsi14, 1)})"
            rsi14 <= 30.0 -> "Oversold (RSI ${fmt(rsi14, 1)})"
            macdHist > 0 && macdHist >= prevMacdHist -> "Positive expanding momentum"
            macdHist < 0 && macdHist <= prevMacdHist -> "Negative expanding momentum"
            else -> "Neutral / Transitional"
        }

        val snapshot = IndicatorSnapshot(
            ema9 = ema9,
            ema21 = ema21,
            previousEma9 = prevEma9,
            previousEma21 = prevEma21,
            rsi14 = rsi14,
            macdLine = macdLine,
            macdSignal = macdSignal,
            macdHistogram = macdHist,
            previousMacdHistogram = prevMacdHist,
            atr14 = atr14,
            recentSupport = sr.support,
            recentResistance = sr.resistance,
            candlestickPattern = pattern,
            trendBias = trendBias,
            momentumState = momentumState
        )

        val buyChecklist = evaluateBuyRules(strategy, livePrice, lastCandle, snapshot)
        val sellChecklist = evaluateSellRules(strategy, livePrice, lastCandle, snapshot)

        val buyPassed = buyChecklist.count { it.passed }
        val sellPassed = sellChecklist.count { it.passed }
        val totalRules = buyChecklist.size

        // Strict rule-based gate: ALL required conditions must align; never force a signal.
        val action = when {
            buyPassed == totalRules && sellPassed < totalRules -> SignalAction.BUY
            sellPassed == totalRules && buyPassed < totalRules -> SignalAction.SELL
            else -> SignalAction.WAIT
        }

        val activeChecklist = when (action) {
            SignalAction.BUY -> buyChecklist
            SignalAction.SELL -> sellChecklist
            SignalAction.WAIT -> if (buyPassed >= sellPassed) buyChecklist else sellChecklist
        }

        val passedCount = activeChecklist.count { it.passed }
        val agreementPct = ((passedCount.toDouble() / totalRules.toDouble()) * 100.0).toInt()
        val confidenceLabel = "$passedCount/$totalRules rules aligned ($agreementPct% rule agreement)"

        val stopMultiplier = if (strategy == TradingStrategy.SCALPING) 1.25 else 1.75
        val targetMultiplier = if (strategy == TradingStrategy.SCALPING) 1.875 else 3.5

        val stopDistance = atr14 * stopMultiplier
        val targetDistance = atr14 * targetMultiplier

        val entryPrice: Double?
        val stopLoss: Double?
        val takeProfit: Double?
        val riskReward: Double?

        when (action) {
            SignalAction.BUY -> {
                entryPrice = livePrice
                stopLoss = livePrice - stopDistance
                takeProfit = livePrice + targetDistance
                riskReward = targetDistance / stopDistance
            }
            SignalAction.SELL -> {
                entryPrice = livePrice
                stopLoss = livePrice + stopDistance
                takeProfit = livePrice - targetDistance
                riskReward = targetDistance / stopDistance
            }
            SignalAction.WAIT -> {
                entryPrice = null
                stopLoss = null
                takeProfit = null
                riskReward = null
            }
        }

        val explanation = buildExplanation(action, strategy, activeChecklist, snapshot, decimals)
        val invalidation = buildInvalidation(action, stopLoss, snapshot, decimals)

        return TradingSignal(
            signalKey = "${symbol}_${strategy.name}_${lastCandle.epochSeconds}_${action.name}",
            marketName = marketName,
            symbol = symbol,
            action = action,
            timestampEpochMs = nowEpochMs,
            candleEpochSeconds = lastCandle.epochSeconds,
            currentPrice = livePrice,
            entryReferencePrice = entryPrice,
            suggestedStopLoss = stopLoss,
            suggestedTakeProfit = takeProfit,
            riskRewardRatio = riskReward,
            timeframe = "5m (300s)",
            strategy = strategy,
            indicators = snapshot,
            rulesPassed = passedCount,
            totalRules = totalRules,
            ruleChecklist = activeChecklist,
            confidenceLabel = confidenceLabel,
            explanation = explanation,
            invalidationConditions = invalidation
        )
    }

    private fun evaluateBuyRules(
        strategy: TradingStrategy,
        price: Double,
        candle: Candle,
        s: IndicatorSnapshot
    ): List<RuleEvaluationItem> {
        val bullishCandle = candle.isBullish && (
            s.candlestickPattern.contains("Bullish", ignoreCase = true) ||
                candle.bodySize >= candle.totalRange * 0.35
            )
        val nearSupportOrAboveEma = price >= s.ema21 &&
            (s.recentResistance - price) > s.atr14 * 0.6

        return when (strategy) {
            TradingStrategy.SCALPING -> listOf(
                RuleEvaluationItem(
                    label = "EMA 9 > EMA 21 Alignment",
                    passed = s.ema9 > s.ema21,
                    detail = "EMA9=${fmt(s.ema9, 4)} vs EMA21=${fmt(s.ema21, 4)}"
                ),
                RuleEvaluationItem(
                    label = "RSI 14 Bullish Pullback Zone (45–68)",
                    passed = s.rsi14 in 45.0..68.0,
                    detail = "RSI=${fmt(s.rsi14, 2)} (avoids overbought >70)"
                ),
                RuleEvaluationItem(
                    label = "MACD Histogram Positive & Rising",
                    passed = s.macdHistogram > 0.0 && s.macdHistogram >= s.previousMacdHistogram,
                    detail = "Hist=${fmt(s.macdHistogram, 4)} (prev ${fmt(s.previousMacdHistogram, 4)})"
                ),
                RuleEvaluationItem(
                    label = "Bullish Candlestick Confirmation",
                    passed = bullishCandle,
                    detail = s.candlestickPattern
                ),
                RuleEvaluationItem(
                    label = "Room Below Resistance",
                    passed = nearSupportOrAboveEma,
                    detail = "Price vs Resistance=${fmt(s.recentResistance - price, 4)} (>0.6 ATR)"
                )
            )
            TradingStrategy.TREND_FOLLOWING -> listOf(
                RuleEvaluationItem(
                    label = "EMA 9 > EMA 21 & Rising Slope",
                    passed = s.ema9 > s.ema21 && s.ema9 > s.previousEma9 && s.ema21 >= s.previousEma21,
                    detail = "EMA9 slope ${fmt(s.ema9 - s.previousEma9, 4)}"
                ),
                RuleEvaluationItem(
                    label = "Price Holding Above EMA 9",
                    passed = price > s.ema9 && candle.close > s.ema21,
                    detail = "Price=${fmt(price, 4)} > EMA9=${fmt(s.ema9, 4)}"
                ),
                RuleEvaluationItem(
                    label = "MACD Line > Signal & Positive Histogram",
                    passed = s.macdLine > s.macdSignal && s.macdHistogram > 0.0,
                    detail = "MACD=${fmt(s.macdLine, 4)} vs Sig=${fmt(s.macdSignal, 4)}"
                ),
                RuleEvaluationItem(
                    label = "RSI 14 Trend Strength (52–72)",
                    passed = s.rsi14 in 52.0..72.0,
                    detail = "RSI=${fmt(s.rsi14, 2)}"
                ),
                RuleEvaluationItem(
                    label = "Bullish Candle Confirmation",
                    passed = bullishCandle,
                    detail = s.candlestickPattern
                )
            )
        }
    }

    private fun evaluateSellRules(
        strategy: TradingStrategy,
        price: Double,
        candle: Candle,
        s: IndicatorSnapshot
    ): List<RuleEvaluationItem> {
        val bearishCandle = !candle.isBullish && (
            s.candlestickPattern.contains("Bearish", ignoreCase = true) ||
                candle.bodySize >= candle.totalRange * 0.35
            )
        val roomAboveSupport = price <= s.ema21 &&
            (price - s.recentSupport) > s.atr14 * 0.6

        return when (strategy) {
            TradingStrategy.SCALPING -> listOf(
                RuleEvaluationItem(
                    label = "EMA 9 < EMA 21 Alignment",
                    passed = s.ema9 < s.ema21,
                    detail = "EMA9=${fmt(s.ema9, 4)} vs EMA21=${fmt(s.ema21, 4)}"
                ),
                RuleEvaluationItem(
                    label = "RSI 14 Bearish Momentum Zone (32–55)",
                    passed = s.rsi14 in 32.0..55.0,
                    detail = "RSI=${fmt(s.rsi14, 2)} (avoids oversold <30)"
                ),
                RuleEvaluationItem(
                    label = "MACD Histogram Negative & Falling",
                    passed = s.macdHistogram < 0.0 && s.macdHistogram <= s.previousMacdHistogram,
                    detail = "Hist=${fmt(s.macdHistogram, 4)} (prev ${fmt(s.previousMacdHistogram, 4)})"
                ),
                RuleEvaluationItem(
                    label = "Bearish Candlestick Confirmation",
                    passed = bearishCandle,
                    detail = s.candlestickPattern
                ),
                RuleEvaluationItem(
                    label = "Room Above Support",
                    passed = roomAboveSupport,
                    detail = "Price vs Support=${fmt(price - s.recentSupport, 4)} (>0.6 ATR)"
                )
            )
            TradingStrategy.TREND_FOLLOWING -> listOf(
                RuleEvaluationItem(
                    label = "EMA 9 < EMA 21 & Falling Slope",
                    passed = s.ema9 < s.ema21 && s.ema9 < s.previousEma9 && s.ema21 <= s.previousEma21,
                    detail = "EMA9 slope ${fmt(s.ema9 - s.previousEma9, 4)}"
                ),
                RuleEvaluationItem(
                    label = "Price Holding Below EMA 9",
                    passed = price < s.ema9 && candle.close < s.ema21,
                    detail = "Price=${fmt(price, 4)} < EMA9=${fmt(s.ema9, 4)}"
                ),
                RuleEvaluationItem(
                    label = "MACD Line < Signal & Negative Histogram",
                    passed = s.macdLine < s.macdSignal && s.macdHistogram < 0.0,
                    detail = "MACD=${fmt(s.macdLine, 4)} vs Sig=${fmt(s.macdSignal, 4)}"
                ),
                RuleEvaluationItem(
                    label = "RSI 14 Bearish Strength (28–48)",
                    passed = s.rsi14 in 28.0..48.0,
                    detail = "RSI=${fmt(s.rsi14, 2)}"
                ),
                RuleEvaluationItem(
                    label = "Bearish Candle Confirmation",
                    passed = bearishCandle,
                    detail = s.candlestickPattern
                )
            )
        }
    }

    private fun buildExplanation(
        action: SignalAction,
        strategy: TradingStrategy,
        checklist: List<RuleEvaluationItem>,
        s: IndicatorSnapshot,
        decimals: Int
    ): String {
        return when (action) {
            SignalAction.BUY -> "All ${checklist.size} ${strategy.displayName} bullish rules aligned on the 5m timeframe: EMA 9 (${fmt(s.ema9, decimals)}) sits above EMA 21 (${fmt(s.ema21, decimals)}), RSI(14) is ${fmt(s.rsi14, 1)}, MACD histogram is positive (${fmt(s.macdHistogram, 4)}), and ${s.candlestickPattern} confirmed buyer pressure. Analysis only; not a guaranteed outcome."
            SignalAction.SELL -> "All ${checklist.size} ${strategy.displayName} bearish rules aligned on the 5m timeframe: EMA 9 (${fmt(s.ema9, decimals)}) sits below EMA 21 (${fmt(s.ema21, decimals)}), RSI(14) is ${fmt(s.rsi14, 1)}, MACD histogram is negative (${fmt(s.macdHistogram, 4)}), and ${s.candlestickPattern} confirmed seller pressure. Analysis only; not a guaranteed outcome."
            SignalAction.WAIT -> {
                val failed = checklist.filter { !it.passed }.joinToString("; ") { it.label }
                "Market conditions are inconclusive for ${strategy.displayName} (${checklist.count { it.passed }}/${checklist.size} rules aligned). Unmet conditions: $failed. Standing aside avoids forced entries."
            }
        }
    }

    private fun buildInvalidation(
        action: SignalAction,
        stopLoss: Double?,
        s: IndicatorSnapshot,
        decimals: Int
    ): String {
        val slText = stopLoss?.let { fmt(it, decimals) } ?: "N/A"
        return when (action) {
            SignalAction.BUY -> "Invalidated if price closes below stop-loss ($slText), EMA 9 crosses back below EMA 21 (${fmt(s.ema21, decimals)}), MACD histogram flips negative, or price rejects strongly at resistance (${fmt(s.recentResistance, decimals)})."
            SignalAction.SELL -> "Invalidated if price closes above stop-loss ($slText), EMA 9 crosses back above EMA 21 (${fmt(s.ema21, decimals)}), MACD histogram turns positive, or price bounces off support (${fmt(s.recentSupport, decimals)})."
            SignalAction.WAIT -> "Setup remains inactive until EMA 9/21 trend alignment, RSI momentum, MACD histogram, and candlestick structure all confirm on a 5m close."
        }
    }

    private fun fmt(value: Double, decimals: Int): String {
        val d = abs(decimals).coerceIn(1, 5)
        return String.format(Locale.US, "%.${d}f", value)
    }
}
