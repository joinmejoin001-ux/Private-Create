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
import com.syntheticsignals.ai.ui.components.CandlestickAndIndicatorPanel
import com.syntheticsignals.ai.ui.components.FeedStatusHeader
import com.syntheticsignals.ai.ui.components.MetricMini
import com.syntheticsignals.ai.ui.components.fmt
import com.syntheticsignals.ai.ui.theme.TradingColors
import com.syntheticsignals.ai.ui.viewmodel.MainUiState

@Composable
fun MarketChartScreen(state: MainUiState) {
    val market = state.selectedMarket
    val decimals = market?.decimals ?: 2
    val indicators = state.currentSignal?.indicators

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TradingColors.Canvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FeedStatusHeader(telemetry = state.telemetry)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Text(
                text = "${market?.requestedMarket?.requestedName ?: "Market"} · 5m (300s)",
                color = TradingColors.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Live Quote: ${market?.lastPrice?.let { fmt(it, decimals) } ?: "—"} · Candles loaded: ${state.candles.size}",
                color = TradingColors.TextSecondary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        CandlestickAndIndicatorPanel(
            candles = state.candles,
            showEmaOverlays = state.settings.showEmaOverlays,
            decimals = decimals,
            chartHeightDp = 260
        )

        if (indicators != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                    .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Live Technical Readings", color = TradingColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricMini("EMA 9", fmt(indicators.ema9, decimals))
                    MetricMini("EMA 21", fmt(indicators.ema21, decimals))
                    MetricMini("RSI 14", fmt(indicators.rsi14, 2))
                    MetricMini("ATR 14", fmt(indicators.atr14, decimals))
                }
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricMini("Support", fmt(indicators.recentSupport, decimals))
                    MetricMini("Resistance", fmt(indicators.recentResistance, decimals))
                    MetricMini("MACD Hist", fmt(indicators.macdHistogram, 4))
                }
                Text(
                    text = "Pattern: ${indicators.candlestickPattern} · Bias: ${indicators.trendBias}",
                    color = TradingColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}
