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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syntheticsignals.ai.ui.components.FeedStatusHeader
import com.syntheticsignals.ai.ui.components.fmt
import com.syntheticsignals.ai.ui.theme.TradingColors
import com.syntheticsignals.ai.ui.viewmodel.MainUiState

@Composable
fun MarketsScreen(
    state: MainUiState,
    onSelectMarket: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TradingColors.Canvas)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FeedStatusHeader(telemetry = state.telemetry)
        }
        item {
            Column {
                Text(
                    text = "Deriv Synthetic Indices",
                    color = TradingColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Symbols are resolved dynamically via active_symbols. Unavailable markets are flagged explicitly.",
                    color = TradingColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        items(state.markets, key = { it.requestedMarket.name }) { market ->
            val selected = market.requestedMarket.requestedName == state.settings.selectedMarketName
            val borderColor = when {
                selected -> TradingColors.AccentSky
                !market.isAvailable -> TradingColors.SellRed.copy(alpha = 0.35f)
                else -> TradingColors.BorderHairline
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                    .clickable(enabled = market.isAvailable) {
                        onSelectMarket(market.requestedMarket.requestedName)
                    }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = market.requestedMarket.requestedName,
                        color = if (market.isAvailable) TradingColors.TextPrimary else TradingColors.TextMuted,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (market.isAvailable) {
                            "${market.resolvedSymbol} · ${market.resolvedDisplayName}"
                        } else {
                            "Unavailable · ${market.unavailableReason ?: "Not returned by Deriv"}"
                        },
                        color = if (market.isAvailable) TradingColors.TextSecondary else TradingColors.SellRed,
                        fontSize = 11.sp
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (market.isAvailable) {
                            market.lastPrice?.let { fmt(it, market.decimals) } ?: "Tap to load"
                        } else {
                            "UNAVAILABLE"
                        },
                        color = if (market.isAvailable) TradingColors.TextPrimary else TradingColors.SellRed,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (selected) {
                        Text(
                            text = "ACTIVE",
                            color = TradingColors.AccentSky,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
