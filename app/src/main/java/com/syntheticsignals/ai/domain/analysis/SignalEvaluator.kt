package com.syntheticsignals.ai.domain.analysis

import com.syntheticsignals.ai.domain.model.Candle
import com.syntheticsignals.ai.domain.model.SignalAction
import com.syntheticsignals.ai.domain.model.SignalOutcome
import com.syntheticsignals.ai.domain.model.TradingSignal
import com.syntheticsignals.ai.domain.model.TradingStrategy

data class EvaluationResult(
    val outcome: SignalOutcome,
    val evaluatedAtEpochMs: Long,
    val note: String
)

object SignalEvaluator {

    /**
     * Evaluates a recorded BUY or SELL signal against subsequent 5-minute market candles.
     * - Strictly inspects candles whose epoch is after the signal's candle epoch.
     * - If BOTH stop-loss and take-profit are touched in the same candle and intra-candle
     *   order cannot be established, marks the outcome as AMBIGUOUS rather than claiming a win.
     * - Unresolved signals after the strategy expiry horizon are marked EXPIRED, never WIN.
     */
    fun evaluateAgainstCandles(
        signal: TradingSignal,
        candles: List<Candle>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): EvaluationResult? {
        if (signal.action == SignalAction.WAIT) return null
        if (signal.outcome != SignalOutcome.PENDING) return null

        val sl = signal.suggestedStopLoss ?: return null
        val tp = signal.suggestedTakeProfit ?: return null

        val subsequentCandles = candles
            .filter { it.epochSeconds > signal.candleEpochSeconds }
            .sortedBy { it.epochSeconds }

        for (candle in subsequentCandles) {
            val slTouched: Boolean
            val tpTouched: Boolean

            if (signal.action == SignalAction.BUY) {
                slTouched = candle.low <= sl
                tpTouched = candle.high >= tp
            } else {
                slTouched = candle.high >= sl
                tpTouched = candle.low <= tp
            }

            if (slTouched && tpTouched) {
                return EvaluationResult(
                    outcome = SignalOutcome.AMBIGUOUS,
                    evaluatedAtEpochMs = candle.epochSeconds * 1000L,
                    note = "Both stop-loss and take-profit were touched within candle ${candle.epochSeconds}; execution order cannot be established from OHLC data."
                )
            }
            if (slTouched) {
                return EvaluationResult(
                    outcome = SignalOutcome.LOSS,
                    evaluatedAtEpochMs = candle.epochSeconds * 1000L,
                    note = "Stop-loss level reached on subsequent 5m candle."
                )
            }
            if (tpTouched) {
                return EvaluationResult(
                    outcome = SignalOutcome.WIN,
                    evaluatedAtEpochMs = candle.epochSeconds * 1000L,
                    note = "Take-profit level reached before stop-loss on subsequent 5m candle."
                )
            }
        }

        val maxCandles = if (signal.strategy == TradingStrategy.SCALPING) 24 else 48
        if (subsequentCandles.size >= maxCandles) {
            return EvaluationResult(
                outcome = SignalOutcome.EXPIRED,
                evaluatedAtEpochMs = nowEpochMs,
                note = "Neither stop-loss nor take-profit was reached within $maxCandles five-minute candles."
            )
        }

        return null
    }
}
