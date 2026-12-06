package com.syntheticsignals.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syntheticsignals.ai.domain.model.SignalOutcome
import com.syntheticsignals.ai.domain.model.TradingSignal
import com.syntheticsignals.ai.ui.components.SignalSummaryCard
import com.syntheticsignals.ai.ui.theme.TradingColors
import com.syntheticsignals.ai.ui.viewmodel.MainUiState

@Composable
fun SignalHistoryScreen(
    state: MainUiState,
    onOpenSignalDetails: (TradingSignal) -> Unit
) {
    var filterOutcome by remember { mutableStateOf<SignalOutcome?>(null) }
    val filtered = remember(state.recentSignals, filterOutcome) {
        if (filterOutcome == null) state.recentSignals
        else state.recentSignals.filter { it.outcome == filterOutcome }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TradingColors.Canvas)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text("Signal History (Room DB)", color = TradingColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${state.recentSignals.size} signals saved locally",
                    color = TradingColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val options: List<Pair<String, SignalOutcome?>> = listOf(
                    "All" to null,
                    "WIN" to SignalOutcome.WIN,
                    "LOSS" to SignalOutcome.LOSS,
                    "AMB" to SignalOutcome.AMBIGUOUS,
                    "OPEN" to SignalOutcome.PENDING
                )
                options.forEach { (label, outcome) ->
                    val active = filterOutcome == outcome
                    Text(
                        text = label,
                        color = if (active) TradingColors.Canvas else TradingColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .background(
                                if (active) TradingColors.AccentSky else TradingColors.SurfaceElevated,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { filterOutcome = outcome }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text("No signals match this filter.", color = TradingColors.TextMuted, fontSize = 12.sp)
            }
        } else {
            items(filtered, key = { it.id }) { sig ->
                SignalSummaryCard(
                    signal = sig,
                    decimals = 4,
                    onClick = { onOpenSignalDetails(sig) }
                )
            }
        }
    }
}
