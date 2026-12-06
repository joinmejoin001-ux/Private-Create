package com.syntheticsignals.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syntheticsignals.ai.domain.model.ConnectionStatus
import com.syntheticsignals.ai.domain.model.ConnectionTelemetry
import com.syntheticsignals.ai.domain.model.FeedDataMode
import com.syntheticsignals.ai.domain.model.SignalAction
import com.syntheticsignals.ai.domain.model.SignalOutcome
import com.syntheticsignals.ai.domain.model.TradingSignal
import com.syntheticsignals.ai.ui.theme.TradingColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FeedStatusHeader(
    telemetry: ConnectionTelemetry,
    modifier: Modifier = Modifier
) {
    val isLive = telemetry.feedMode == FeedDataMode.LIVE_DATA &&
        telemetry.status == ConnectionStatus.CONNECTED_LIVE
    val statusText = when (telemetry.status) {
        ConnectionStatus.CONNECTED_LIVE -> "LIVE DATA · Deriv Public WS"
        ConnectionStatus.CONNECTING -> "CONNECTING · Deriv WS"
        ConnectionStatus.RECONNECTING -> "RECONNECTING (#${telemetry.reconnectAttempt}) · NO LIVE FEED"
        ConnectionStatus.ERROR -> "ERROR · NO LIVE FEED"
        ConnectionStatus.DISCONNECTED -> "DISCONNECTED · NO LIVE FEED"
    }
    val statusColor = if (isLive) TradingColors.BuyGreen else TradingColors.WaitAmber
    val updatedText = telemetry.lastUpdateEpochMs?.let { formatTimestamp(it) } ?: "No ticks yet"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(TradingColors.Surface, RoundedCornerShape(10.dp))
            .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = statusText,
            color = statusColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = updatedText,
            color = TradingColors.TextMuted,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun SignalSummaryCard(
    signal: TradingSignal,
    decimals: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val actionColor = actionColor(signal.action)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(TradingColors.Surface, RoundedCornerShape(12.dp))
            .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${signal.action.name} · ${signal.marketName}",
                color = actionColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = signal.outcome.name,
                color = outcomeColor(signal.outcome),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${signal.strategy.displayName} · ${signal.timeframe} · ${formatTimestamp(signal.timestampEpochMs)}",
            color = TradingColors.TextSecondary,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MetricMini("Entry Ref", signal.entryReferencePrice?.let { fmt(it, decimals) } ?: "Wait")
            MetricMini("Stop-Loss", signal.suggestedStopLoss?.let { fmt(it, decimals) } ?: "—")
            MetricMini("Take-Profit", signal.suggestedTakeProfit?.let { fmt(it, decimals) } ?: "—")
            MetricMini("R:R", signal.riskRewardRatio?.let { "1:${fmt(it, 2)}" } ?: "—")
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = signal.confidenceLabel,
            color = TradingColors.AccentSky,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun MetricMini(label: String, value: String) {
    Column {
        Text(label, color = TradingColors.TextMuted, fontSize = 10.sp)
        Text(
            text = value,
            color = TradingColors.TextPrimary,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium
        )
    }
}

fun actionColor(action: SignalAction): Color = when (action) {
    SignalAction.BUY -> TradingColors.BuyGreen
    SignalAction.SELL -> TradingColors.SellRed
    SignalAction.WAIT -> TradingColors.WaitAmber
}

fun outcomeColor(outcome: SignalOutcome): Color = when (outcome) {
    SignalOutcome.WIN -> TradingColors.BuyGreen
    SignalOutcome.LOSS -> TradingColors.SellRed
    SignalOutcome.AMBIGUOUS -> TradingColors.WaitAmber
    SignalOutcome.EXPIRED -> TradingColors.TextMuted
    SignalOutcome.PENDING -> TradingColors.AccentSky
}

fun fmt(value: Double, decimals: Int): String =
    String.format(Locale.US, "%.${decimals.coerceIn(1, 5)}f", value)

fun formatTimestamp(epochMs: Long): String {
    val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
    return sdf.format(Date(epochMs))
}
