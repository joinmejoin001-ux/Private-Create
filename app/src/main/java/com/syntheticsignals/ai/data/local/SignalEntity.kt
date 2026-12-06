package com.syntheticsignals.ai.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.syntheticsignals.ai.domain.model.IndicatorSnapshot
import com.syntheticsignals.ai.domain.model.RuleEvaluationItem
import com.syntheticsignals.ai.domain.model.SignalAction
import com.syntheticsignals.ai.domain.model.SignalOutcome
import com.syntheticsignals.ai.domain.model.TradingSignal
import com.syntheticsignals.ai.domain.model.TradingStrategy
import org.json.JSONArray
import org.json.JSONObject

@Entity(
    tableName = "signals",
    indices = [Index(value = ["signalKey"], unique = true)]
)
data class SignalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val signalKey: String,
    val marketName: String,
    val symbol: String,
    val action: String,
    val timestampEpochMs: Long,
    val candleEpochSeconds: Long,
    val currentPrice: Double,
    val entryReferencePrice: Double?,
    val suggestedStopLoss: Double?,
    val suggestedTakeProfit: Double?,
    val riskRewardRatio: Double?,
    val timeframe: String,
    val strategy: String,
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
    val momentumState: String,
    val rulesPassed: Int,
    val totalRules: Int,
    val ruleChecklistJson: String,
    val confidenceLabel: String,
    val explanation: String,
    val invalidationConditions: String,
    val outcome: String,
    val evaluatedAtEpochMs: Long?,
    val evaluationNote: String?
) {
    fun toDomain(): TradingSignal {
        val checklist = buildList {
            val arr = runCatching { JSONArray(ruleChecklistJson) }.getOrNull() ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    RuleEvaluationItem(
                        label = obj.optString("label"),
                        passed = obj.optBoolean("passed"),
                        detail = obj.optString("detail")
                    )
                )
            }
        }
        return TradingSignal(
            id = id,
            signalKey = signalKey,
            marketName = marketName,
            symbol = symbol,
            action = SignalAction.valueOf(action),
            timestampEpochMs = timestampEpochMs,
            candleEpochSeconds = candleEpochSeconds,
            currentPrice = currentPrice,
            entryReferencePrice = entryReferencePrice,
            suggestedStopLoss = suggestedStopLoss,
            suggestedTakeProfit = suggestedTakeProfit,
            riskRewardRatio = riskRewardRatio,
            timeframe = timeframe,
            strategy = TradingStrategy.valueOf(strategy),
            indicators = IndicatorSnapshot(
                ema9 = ema9,
                ema21 = ema21,
                previousEma9 = previousEma9,
                previousEma21 = previousEma21,
                rsi14 = rsi14,
                macdLine = macdLine,
                macdSignal = macdSignal,
                macdHistogram = macdHistogram,
                previousMacdHistogram = previousMacdHistogram,
                atr14 = atr14,
                recentSupport = recentSupport,
                recentResistance = recentResistance,
                candlestickPattern = candlestickPattern,
                trendBias = trendBias,
                momentumState = momentumState
            ),
            rulesPassed = rulesPassed,
            totalRules = totalRules,
            ruleChecklist = checklist,
            confidenceLabel = confidenceLabel,
            explanation = explanation,
            invalidationConditions = invalidationConditions,
            outcome = SignalOutcome.valueOf(outcome),
            evaluatedAtEpochMs = evaluatedAtEpochMs,
            evaluationNote = evaluationNote
        )
    }

    companion object {
        fun fromDomain(signal: TradingSignal): SignalEntity {
            val checklistArr = JSONArray().apply {
                signal.ruleChecklist.forEach { item ->
                    put(JSONObject().apply {
                        put("label", item.label)
                        put("passed", item.passed)
                        put("detail", item.detail)
                    })
                }
            }
            return SignalEntity(
                id = signal.id,
                signalKey = signal.signalKey,
                marketName = signal.marketName,
                symbol = signal.symbol,
                action = signal.action.name,
                timestampEpochMs = signal.timestampEpochMs,
                candleEpochSeconds = signal.candleEpochSeconds,
                currentPrice = signal.currentPrice,
                entryReferencePrice = signal.entryReferencePrice,
                suggestedStopLoss = signal.suggestedStopLoss,
                suggestedTakeProfit = signal.suggestedTakeProfit,
                riskRewardRatio = signal.riskRewardRatio,
                timeframe = signal.timeframe,
                strategy = signal.strategy.name,
                ema9 = signal.indicators.ema9,
                ema21 = signal.indicators.ema21,
                previousEma9 = signal.indicators.previousEma9,
                previousEma21 = signal.indicators.previousEma21,
                rsi14 = signal.indicators.rsi14,
                macdLine = signal.indicators.macdLine,
                macdSignal = signal.indicators.macdSignal,
                macdHistogram = signal.indicators.macdHistogram,
                previousMacdHistogram = signal.indicators.previousMacdHistogram,
                atr14 = signal.indicators.atr14,
                recentSupport = signal.indicators.recentSupport,
                recentResistance = signal.indicators.recentResistance,
                candlestickPattern = signal.indicators.candlestickPattern,
                trendBias = signal.indicators.trendBias,
                momentumState = signal.indicators.momentumState,
                rulesPassed = signal.rulesPassed,
                totalRules = signal.totalRules,
                ruleChecklistJson = checklistArr.toString(),
                confidenceLabel = signal.confidenceLabel,
                explanation = signal.explanation,
                invalidationConditions = signal.invalidationConditions,
                outcome = signal.outcome.name,
                evaluatedAtEpochMs = signal.evaluatedAtEpochMs,
                evaluationNote = signal.evaluationNote
            )
        }
    }
}
