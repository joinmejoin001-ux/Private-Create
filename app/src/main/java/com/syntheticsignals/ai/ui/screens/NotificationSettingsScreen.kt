package com.syntheticsignals.ai.ui.screens

import android.os.Build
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syntheticsignals.ai.domain.model.RequestedMarket
import com.syntheticsignals.ai.ui.theme.TradingColors
import com.syntheticsignals.ai.ui.viewmodel.MainUiState

@Composable
fun NotificationSettingsScreen(
    state: MainUiState,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleBuy: (Boolean) -> Unit,
    onToggleSell: (Boolean) -> Unit,
    onToggleMarket: (String) -> Unit
) {
    val s = state.settings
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
                    .padding(14.dp)
            ) {
                Text("Signal Notifications", color = TradingColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Alerts fire only once per unique candle/strategy BUY or SELL signal to avoid duplicate spam. Continuous background monitoring while the app is closed requires a dedicated foreground service or WorkManager scheduling.",
                    color = TradingColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = TradingColors.AccentSky)
                    ) {
                        Text("Grant Android 13+ Notification Permission", color = TradingColors.Canvas, fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TradingColors.Surface, RoundedCornerShape(12.dp))
                    .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToggleRow("Enable Signal Alerts", s.notificationsEnabled, onToggleEnabled)
                ToggleRow("Notify on BUY Signals", s.notifyBuySignals, onToggleBuy)
                ToggleRow("Notify on SELL Signals", s.notifySellSignals, onToggleSell)
            }
        }

        item {
            Text("Followed Markets", color = TradingColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }

        items(RequestedMarket.entries, key = { it.name }) { market ->
            val followed = s.followedMarkets.contains(market.requestedName)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TradingColors.Surface, RoundedCornerShape(10.dp))
                    .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(10.dp))
                    .clickable { onToggleMarket(market.requestedName) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(market.requestedName, color = TradingColors.TextPrimary, fontSize = 14.sp)
                Checkbox(checked = followed, onCheckedChange = { onToggleMarket(market.requestedName) })
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TradingColors.TextPrimary, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
