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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syntheticsignals.ai.ui.components.MetricMini
import com.syntheticsignals.ai.ui.components.fmt
import com.syntheticsignals.ai.ui.theme.TradingColors
import com.syntheticsignals.ai.ui.viewmodel.MainUiState

@Composable
fun PerformanceStatsScreen(state: MainUiState) {
    val perf = state.performance

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TradingColors.Canvas)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                    .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Evaluated Signal Performance", color = TradingColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Evaluated strictly against subsequent 5m candles. Unresolved and AMBIGUOUS signals are never counted as wins.",
                    color = TradingColors.TextSecondary,
                    fontSize = 12.sp
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricMini("Total", perf.totalActionableSignals.toString())
                    MetricMini("BUY", perf.buySignals.toString())
                    MetricMini("SELL", perf.sellSignals.toString())
                    MetricMini("Win Rate", perf.winRatePercent?.let { "${fmt(it, 1)}%" } ?: "—")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricMini("Winning", perf.winningSignals.toString())
                    MetricMini("Losing", perf.losingSignals.toString())
                    MetricMini("Ambiguous", perf.ambiguousSignals.toString())
                    MetricMini("Open/Exp", perf.unresolvedOrExpiredSignals.toString())
                }
            }
        }

        item {
            Text("Results by Strategy", color = TradingColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }

        items(perf.byStrategy, key = { it.strategy.name }) { stratPerf ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                    .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stratPerf.strategy.displayName, color = TradingColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = stratPerf.winRatePercent?.let { "Win Rate ${fmt(it, 1)}%" } ?: "No decisive results",
                        color = TradingColors.AccentSky,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Total ${stratPerf.totalSignals} · W ${stratPerf.wins} · L ${stratPerf.losses} · Ambiguous ${stratPerf.ambiguous} · Pending/Exp ${stratPerf.pending + stratPerf.expired}",
                    color = TradingColors.TextSecondary,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        item {
            Text("Results by Market", color = TradingColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }

        if (perf.byMarket.isEmpty()) {
            item {
                Text("No signals have been stored locally yet.", color = TradingColors.TextMuted, fontSize = 12.sp)
            }
        } else {
            items(perf.byMarket, key = { it.marketName }) { mPerf ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TradingColors.Surface, RoundedCornerShape(10.dp))
                        .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(mPerf.marketName, color = TradingColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "W ${mPerf.wins} · L ${mPerf.losses} · Amb ${mPerf.ambiguous} · Exp/Open ${mPerf.expired + mPerf.pending}",
                            color = TradingColors.TextSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        text = mPerf.winRatePercent?.let { "${fmt(it, 1)}%" } ?: "—",
                        color = TradingColors.AccentSky,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
