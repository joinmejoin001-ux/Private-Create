package com.syntheticsignals.ai.domain.analysis

import com.syntheticsignals.ai.domain.model.Candle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class MacdResult(
    val macdSeries: List<Double>,
    val signalSeries: List<Double>,
    val histogramSeries: List<Double>
)

data class SupportResistanceLevels(
    val support: Double,
    val resistance: Double
)

object TechnicalIndicators {

    fun calculateEmaSeries(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty() || period <= 0) return emptyList()
        val result = MutableList(values.size) { values[0] }
        val multiplier = 2.0 / (period + 1).toDouble()

        if (values.size < period) {
            var running = values[0]
            for (i in 1 until values.size) {
                running = (values[i] - running) * multiplier + running
                result[i] = running
            }
            return result
        }

        val initialSma = values.take(period).average()
        for (i in 0 until period) {
            result[i] = initialSma
        }
        var prevEma = initialSma
        for (i in period until values.size) {
            val current = (values[i] - prevEma) * multiplier + prevEma
            result[i] = current
            prevEma = current
        }
        return result
    }

    fun calculateRsiSeries(closes: List<Double>, period: Int = 14): List<Double> {
        if (closes.size <= period) return List(closes.size) { 50.0 }
        val rsi = MutableList(closes.size) { 50.0 }

        var gainSum = 0.0
        var lossSum = 0.0
        for (i in 1..period) {
            val change = closes[i] - closes[i - 1]
            if (change >= 0) gainSum += change else lossSum += abs(change)
        }
        var avgGain = gainSum / period
        var avgLoss = lossSum / period

        rsi[period] = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))

        for (i in (period + 1) until closes.size) {
            val change = closes[i] - closes[i - 1]
            val gain = if (change > 0) change else 0.0
            val loss = if (change < 0) abs(change) else 0.0
            avgGain = ((avgGain * (period - 1)) + gain) / period
            avgLoss = ((avgLoss * (period - 1)) + loss) / period
            rsi[i] = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))
        }
        return rsi
    }

    fun calculateMacd(
        closes: List<Double>,
        fastPeriod: Int = 12,
        slowPeriod: Int = 26,
        signalPeriod: Int = 9
    ): MacdResult {
        if (closes.isEmpty()) return MacdResult(emptyList(), emptyList(), emptyList())
        val fastEma = calculateEmaSeries(closes, fastPeriod)
        val slowEma = calculateEmaSeries(closes, slowPeriod)
        val macdLine = fastEma.zip(slowEma) { f, s -> f - s }
        val signalLine = calculateEmaSeries(macdLine, signalPeriod)
        val histogram = macdLine.zip(signalLine) { m, s -> m - s }
        return MacdResult(macdLine, signalLine, histogram)
    }

    fun calculateAtrSeries(candles: List<Candle>, period: Int = 14): List<Double> {
        if (candles.isEmpty()) return emptyList()
        val trueRanges = MutableList(candles.size) { candles[0].high - candles[0].low }
        for (i in 1 until candles.size) {
            val curr = candles[i]
            val prevClose = candles[i - 1].close
            val tr = max(
                curr.high - curr.low,
                max(abs(curr.high - prevClose), abs(curr.low - prevClose))
            )
            trueRanges[i] = tr
        }

        val atr = MutableList(candles.size) { trueRanges[0] }
        if (candles.size <= period) {
            var sum = 0.0
            for (i in candles.indices) {
                sum += trueRanges[i]
                atr[i] = sum / (i + 1)
            }
            return atr
        }

        var prevAtr = trueRanges.take(period).average()
        for (i in 0 until period) {
            atr[i] = prevAtr
        }
        for (i in period until trueRanges.size) {
            prevAtr = ((prevAtr * (period - 1)) + trueRanges[i]) / period
            atr[i] = prevAtr
        }
        return atr
    }

    fun findRecentSupportResistance(candles: List<Candle>, lookback: Int = 24): SupportResistanceLevels {
        val window = candles.takeLast(min(lookback, candles.size))
        if (window.isEmpty()) return SupportResistanceLevels(0.0, 0.0)
        val support = window.minOf { it.low }
        val resistance = window.maxOf { it.high }
        return SupportResistanceLevels(support = support, resistance = resistance)
    }

    fun detectCandlestickPattern(candles: List<Candle>): String {
        if (candles.size < 2) return "Insufficient candles"
        val prev = candles[candles.size - 2]
        val curr = candles.last()

        val isBullishEngulfing = !prev.isBullish && curr.isBullish &&
            curr.open <= prev.close && curr.close >= prev.open && curr.bodySize > prev.bodySize * 0.9
        if (isBullishEngulfing) return "Bullish Engulfing"

        val isBearishEngulfing = prev.isBullish && !curr.isBullish &&
            curr.open >= prev.close && curr.close <= prev.open && curr.bodySize > prev.bodySize * 0.9
        if (isBearishEngulfing) return "Bearish Engulfing"

        val bodyRatio = curr.bodySize / curr.totalRange
        if (curr.lowerWick >= curr.bodySize * 2.0 && curr.upperWick <= curr.totalRange * 0.25 && curr.isBullish) {
            return "Bullish Pin Bar / Hammer"
        }
        if (curr.upperWick >= curr.bodySize * 2.0 && curr.lowerWick <= curr.totalRange * 0.25 && !curr.isBullish) {
            return "Bearish Shooting Star"
        }
        if (bodyRatio >= 0.6) {
            return if (curr.isBullish) "Bullish Momentum Candle" else "Bearish Momentum Candle"
        }
        return "Indecision / Neutral Candle"
    }
}
