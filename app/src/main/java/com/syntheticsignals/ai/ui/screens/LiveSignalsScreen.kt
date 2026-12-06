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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syntheticsignals.ai.domain.model.TradingSignal
import com.syntheticsignals.ai.domain.model.TradingStrategy
import com.syntheticsignals.ai.ui.components.FeedStatusHeader
import com.syntheticsignals.ai.ui.components.SignalSummaryCard
import com.syntheticsignals.ai.ui.components.actionColor
import com.syntheticsignals.ai.ui.theme.TradingColors
import com.syntheticsignals.ai.ui.viewmodel.MainUiState

@Composable
fun LiveSignalsScreen(
    state: MainUiState,
    onSelectStrategy: (TradingStrategy) -> Unit,
    onOpenSignalDetails: (TradingSignal) -> Unit
) {
    val decimals = state.selectedMarket?.decimals ?: 2
    val current = state.currentSignal

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TradingColors.Canvas)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FeedStatusHeader(telemetry = state.telemetry) }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

        if (current != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                        .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                        .clickable { onOpenSignalDetails(current) }
                        .padding(14.dp)
                ) {
                    Text("Active Market Rule Checklist", color = TradingColors.TextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${current.action.name} · ${current.marketName}",
                        color = actionColor(current.action),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = current.confidenceLabel,
                        color = TradingColors.AccentSky,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(Modifier.height(8.dp))
                    current.ruleChecklist.forEach { rule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${if (rule.passed) "[PASS]" else "[WAIT]"} ${rule.label}",
                                color = if (rule.passed) TradingColors.BuyGreen else TradingColors.TextMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tap to inspect full signal levels & invalidation criteria",
                        color = TradingColors.AccentSky,
                        fontSize = 11.sp
                    )
                }
            }
        }

        item {
            Text(
                text = "Triggered Actionable Signals",
                color = TradingColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        items(state.recentSignals.take(20), key = { it.id }) { sig ->
            SignalSummaryCard(
                signal = sig,
                decimals = decimals,
                onClick = { onOpenSignalDetails(sig) }
            )
        }
    }
}
