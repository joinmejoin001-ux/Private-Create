package com.syntheticsignals.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syntheticsignals.ai.domain.model.TradingSignal
import com.syntheticsignals.ai.ui.components.MetricMini
import com.syntheticsignals.ai.ui.components.actionColor
import com.syntheticsignals.ai.ui.components.fmt
import com.syntheticsignals.ai.ui.components.formatTimestamp
import com.syntheticsignals.ai.ui.components.outcomeColor
import com.syntheticsignals.ai.ui.theme.TradingColors

@Composable
fun SignalDetailsScreen(signal: TradingSignal?) {
    if (signal == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(TradingColors.Canvas)
                .padding(16.dp)
        ) {
            Text("Signal not available.", color = TradingColors.TextSecondary)
        }
        return
    }

    val decimals = 4
    val ind = signal.indicators

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TradingColors.Canvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Summary
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "${signal.action.name} · ${signal.marketName}",
                    color = actionColor(signal.action),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = signal.outcome.name,
                    color = outcomeColor(signal.outcome),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Strategy: ${signal.strategy.displayName} · Timeframe: ${signal.timeframe} · ${formatTimestamp(signal.timestampEpochMs)}",
                color = TradingColors.TextSecondary,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Rule Agreement: ${signal.confidenceLabel}",
                color = TradingColors.AccentSky,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        // Price Levels
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Reference Levels (Analysis Only)", color = TradingColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricMini("Current Price", fmt(signal.currentPrice, decimals))
                MetricMini("Entry Ref", signal.entryReferencePrice?.let { fmt(it, decimals) } ?: "N/A")
                MetricMini("Stop-Loss", signal.suggestedStopLoss?.let { fmt(it, decimals) } ?: "N/A")
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricMini("Take-Profit", signal.suggestedTakeProfit?.let { fmt(it, decimals) } ?: "N/A")
                MetricMini("Risk:Reward", signal.riskRewardRatio?.let { "1:${fmt(it, 2)}" } ?: "N/A")
                MetricMini("ATR (14)", fmt(ind.atr14, decimals))
            }
        }

        // Indicator Readings
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Indicator Readings", color = TradingColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricMini("EMA 9", fmt(ind.ema9, decimals))
                MetricMini("EMA 21", fmt(ind.ema21, decimals))
                MetricMini("RSI 14", fmt(ind.rsi14, 2))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricMini("MACD Line", fmt(ind.macdLine, 4))
                MetricMini("MACD Signal", fmt(ind.macdSignal, 4))
                MetricMini("MACD Hist", fmt(ind.macdHistogram, 4))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricMini("Support", fmt(ind.recentSupport, decimals))
                MetricMini("Resistance", fmt(ind.recentResistance, decimals))
                MetricMini("Candle", ind.candlestickPattern)
            }
        }

        // Explanation & Invalidation
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Why Signal Was Generated", color = TradingColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(signal.explanation, color = TradingColors.TextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
            Spacer(Modifier.height(4.dp))
            Text("Invalidation Conditions", color = TradingColors.WaitAmber, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(signal.invalidationConditions, color = TradingColors.TextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
            if (signal.evaluationNote != null) {
                Spacer(Modifier.height(4.dp))
                Text("Evaluation Log", color = TradingColors.AccentSky, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(signal.evaluationNote, color = TradingColors.TextSecondary, fontSize = 12.sp)
            }
        }

        Text(
            text = "Disclaimer: Market analysis only. No signal is guaranteed or certain. This application never executes trades or financial transactions.",
            color = TradingColors.TextMuted,
            fontSize = 11.sp
        )
    }
}
