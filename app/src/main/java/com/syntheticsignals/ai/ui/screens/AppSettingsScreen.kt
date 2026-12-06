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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syntheticsignals.ai.data.remote.DerivWebSocketClient
import com.syntheticsignals.ai.domain.model.TradingStrategy
import com.syntheticsignals.ai.ui.theme.TradingColors
import com.syntheticsignals.ai.ui.viewmodel.MainUiState

@Composable
fun AppSettingsScreen(
    state: MainUiState,
    onSelectStrategy: (TradingStrategy) -> Unit,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onToggleEma: (Boolean) -> Unit,
    onOpenNotifications: () -> Unit,
    onClearHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TradingColors.Canvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("App Settings", color = TradingColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Default Strategy", color = TradingColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            TradingStrategy.entries.forEach { strat ->
                val active = state.settings.selectedStrategy == strat
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (active) TradingColors.SurfaceElevated else TradingColors.Canvas,
                            RoundedCornerShape(8.dp)
                        )
                        .border(
                            1.dp,
                            if (active) TradingColors.AccentSky else TradingColors.BorderHairline,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectStrategy(strat) }
                        .padding(10.dp)
                ) {
                    Text(strat.displayName, color = TradingColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(strat.description, color = TradingColors.TextSecondary, fontSize = 11.sp)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Auto-Reconnect WebSocket", color = TradingColors.TextPrimary, fontSize = 14.sp)
                Switch(checked = state.settings.autoReconnectEnabled, onCheckedChange = onToggleAutoReconnect)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show EMA 9 & EMA 21 Overlays", color = TradingColors.TextPrimary, fontSize = 14.sp)
                Switch(checked = state.settings.showEmaOverlays, onCheckedChange = onToggleEma)
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onOpenNotifications,
                colors = ButtonDefaults.buttonColors(containerColor = TradingColors.SurfaceElevated),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Configure Notification Preferences", color = TradingColors.AccentSky, fontSize = 13.sp)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Public Market Data Feed", color = TradingColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = DerivWebSocketClient.DERIV_PUBLIC_WS_URL,
                color = TradingColors.AccentSky,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Read-only public market data. No account login, trading token, deposit, withdrawal, or trade execution exists in this app.",
                color = TradingColors.TextSecondary,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onClearHistory,
                colors = ButtonDefaults.buttonColors(containerColor = TradingColors.SellRed.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Clear Local Signal History (Room DB)", color = TradingColors.SellRed, fontSize = 12.sp)
            }
        }
    }
}
