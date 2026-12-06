package com.syntheticsignals.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syntheticsignals.ai.domain.model.TradingSignal
import com.syntheticsignals.ai.domain.model.TradingStrategy
import com.syntheticsignals.ai.ui.components.CandlestickAndIndicatorPanel
import com.syntheticsignals.ai.ui.components.FeedStatusHeader
import com.syntheticsignals.ai.ui.components.SignalSummaryCard
import com.syntheticsignals.ai.ui.components.actionColor
import com.syntheticsignals.ai.ui.components.fmt
import com.syntheticsignals.ai.ui.theme.TradingColors
import com.syntheticsignals.ai.ui.viewmodel.MainUiState

@Composable
fun HomeDashboardScreen(
    state: MainUiState,
    onSelectStrategy: (TradingStrategy) -> Unit,
    onOpenMarkets: () -> Unit,
    onOpenFullChart: () -> Unit,
    onOpenSignalDetails: (TradingSignal) -> Unit,
    onReconnect: () -> Unit
) {
    val market = state.selectedMarket
    val decimals = market?.decimals ?: 2
    val delta = market?.priceDelta
    val deltaPct = market?.priceDeltaPercent

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TradingColors.Canvas)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FeedStatusHeader(telemetry = state.telemetry)
        }

        if (state.telemetry.errorMessage != null || state.lastError != null) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TradingColors.SurfaceElevated, RoundedCornerShape(10.dp))
                        .border(1.dp, TradingColors.SellRed.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.telemetry.errorMessage ?: state.lastError ?: "Connection issue",
                        color = TradingColors.SellRed,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onReconnect,
                        colors = ButtonDefaults.buttonColors(containerColor = TradingColors.AccentSky)
                    ) {
                        Text("Retry", color = TradingColors.Canvas, fontSize = 12.sp)
                    }
                }
            }
        }

        // Selected Market Price Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                    .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = market?.requestedMarket?.requestedName ?: "Select Market",
                            color = TradingColors.TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = market?.resolvedSymbol?.let { "$it · ${market.resolvedDisplayName}" }
                                ?: (market?.unavailableReason ?: "Resolving symbol..."),
                            color = TradingColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = "Switch",
                        color = TradingColors.AccentSky,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable(onClick = onOpenMarkets)
                            .padding(8.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = market?.lastPrice?.let { fmt(it, decimals) } ?: "—",
                        color = TradingColors.TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    if (delta != null && deltaPct != null) {
                        val sign = if (delta >= 0) "+" else ""
                        val dColor = if (delta >= 0) TradingColors.BuyGreen else TradingColors.SellRed
                        Text(
                            text = "$sign${fmt(delta, decimals)} ($sign${fmt(deltaPct, 3)}%)",
                            color = dColor,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Strategy Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TradingStrategy.entries.forEach { strat ->
                        val active = state.settings.selectedStrategy == strat
                        Text(
                            text = strat.displayName,
                            color = if (active) TradingColors.Canvas else TradingColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (active) TradingColors.AccentSky else TradingColors.SurfaceElevated,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectStrategy(strat) }
                                .padding(vertical = 10.dp, horizontal = 12.dp)
                        )
                    }
                }
            }
        }

        // Candlestick & Indicator Panel
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Market Chart & Indicators", color = TradingColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Expand",
                        color = TradingColors.AccentSky,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable(onClick = onOpenFullChart).padding(4.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                CandlestickAndIndicatorPanel(
                    candles = state.candles,
                    showEmaOverlays = state.settings.showEmaOverlays,
                    decimals = decimals,
                    chartHeightDp = 185
                )
            }
        }

        // Current Signal Box
        item {
            val sig = state.currentSignal
            if (sig != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                        .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                        .clickable { onOpenSignalDetails(sig) }
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Current Analysis Signal", color = TradingColors.TextSecondary, fontSize = 12.sp)
                        Text(sig.confidenceLabel, color = TradingColors.AccentSky, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${sig.action.name} · ${sig.strategy.displayName}",
                        color = actionColor(sig.action),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(sig.explanation, color = TradingColors.TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
        }

        // Recent Recorded Signals
        item {
            Text(
                text = "Recent Signals (${state.recentSignals.size})",
                color = TradingColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (state.recentSignals.isEmpty()) {
            item {
                Text(
                    text = "No BUY or SELL signals recorded yet. Rule-based engine stays on WAIT until all conditions align.",
                    color = TradingColors.TextMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            items(state.recentSignals.take(5), key = { it.id }) { sig ->
                SignalSummaryCard(
                    signal = sig,
                    decimals = decimals,
                    onClick = { onOpenSignalDetails(sig) }
                )
            }
        }
    }
}
