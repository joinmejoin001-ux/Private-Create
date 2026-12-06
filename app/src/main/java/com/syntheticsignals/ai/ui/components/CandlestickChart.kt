package com.syntheticsignals.ai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syntheticsignals.ai.domain.analysis.TechnicalIndicators
import com.syntheticsignals.ai.domain.model.Candle
import com.syntheticsignals.ai.ui.theme.TradingColors
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

@Composable
fun CandlestickAndIndicatorPanel(
    candles: List<Candle>,
    showEmaOverlays: Boolean,
    decimals: Int,
    modifier: Modifier = Modifier,
    chartHeightDp: Int = 220
) {
    val visibleCandles = remember(candles) { candles.takeLast(48) }
    val closes = remember(candles) { candles.map { it.close } }
    val ema9Full = remember(closes) { TechnicalIndicators.calculateEmaSeries(closes, 9) }
    val ema21Full = remember(closes) { TechnicalIndicators.calculateEmaSeries(closes, 21) }
    val rsiFull = remember(closes) { TechnicalIndicators.calculateRsiSeries(closes, 14) }
    val macdFull = remember(closes) { TechnicalIndicators.calculateMacd(closes) }

    val sliceStart = max(0, candles.size - visibleCandles.size)
    val ema9 = ema9Full.drop(sliceStart)
    val ema21 = ema21Full.drop(sliceStart)
    val rsi = rsiFull.drop(sliceStart)
    val macdLine = macdFull.macdSeries.drop(sliceStart)
    val macdSig = macdFull.signalSeries.drop(sliceStart)
    val macdHist = macdFull.histogramSeries.drop(sliceStart)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(TradingColors.Surface, RoundedCornerShape(12.dp))
            .border(1.dp, TradingColors.BorderHairline, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        if (visibleCandles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeightDp.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Waiting for 5-minute candle history from Deriv WebSocket...",
                    color = TradingColors.TextMuted,
                    fontSize = 12.sp
                )
            }
            return@Column
        }

        // Price + EMA header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("5m Candlesticks", color = TradingColors.TextSecondary, fontSize = 11.sp)
            if (showEmaOverlays && ema9.isNotEmpty() && ema21.isNotEmpty()) {
                Text(
                    text = "EMA9 ${fmt(ema9.last(), decimals)} · EMA21 ${fmt(ema21.last(), decimals)}",
                    color = TradingColors.AccentSky,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        // Main Candlestick Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeightDp.dp)
        ) {
            val minPrice = visibleCandles.minOf { it.low }
            val maxPrice = visibleCandles.maxOf { it.high }
            val range = max(maxPrice - minPrice, 1e-6)
            val count = visibleCandles.size
            val slotWidth = size.width / count.toFloat()
            val bodyWidth = max(3f, slotWidth * 0.62f)

            fun yFor(price: Double): Float {
                val norm = ((price - minPrice) / range).toFloat()
                return size.height - (norm * (size.height - 12f)) - 6f
            }

            // Grid lines
            for (g in 1..3) {
                val y = size.height * (g / 4f)
                drawLine(Color(0x14FFFFFF), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }

            visibleCandles.forEachIndexed { idx, c ->
                val centerX = idx * slotWidth + slotWidth / 2f
                val color = if (c.isBullish) TradingColors.BuyGreen else TradingColors.SellRed
                drawLine(
                    color = color,
                    start = Offset(centerX, yFor(c.high)),
                    end = Offset(centerX, yFor(c.low)),
                    strokeWidth = 2f
                )
                val topY = yFor(max(c.open, c.close))
                val botY = yFor(min(c.open, c.close))
                val rectH = max(2f, botY - topY)
                drawRect(
                    color = color,
                    topLeft = Offset(centerX - bodyWidth / 2f, topY),
                    size = Size(bodyWidth, rectH)
                )
            }

            if (showEmaOverlays && ema9.size == count && ema21.size == count) {
                val p9 = Path()
                val p21 = Path()
                for (i in 0 until count) {
                    val x = i * slotWidth + slotWidth / 2f
                    val y9 = yFor(ema9[i])
                    val y21 = yFor(ema21[i])
                    if (i == 0) {
                        p9.moveTo(x, y9)
                        p21.moveTo(x, y21)
                    } else {
                        p9.lineTo(x, y9)
                        p21.lineTo(x, y21)
                    }
                }
                drawPath(p9, TradingColors.AccentSky, style = Stroke(width = 2.5f))
                drawPath(p21, TradingColors.Ema21Violet, style = Stroke(width = 2.5f))
            }
        }

        Spacer(Modifier.height(10.dp))

        // RSI 14 Panel
        val latestRsi = rsi.lastOrNull() ?: 50.0
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("RSI (14)", color = TradingColors.TextSecondary, fontSize = 11.sp)
            Text(
                text = fmt(latestRsi, 2),
                color = when {
                    latestRsi >= 70.0 -> TradingColors.SellRed
                    latestRsi <= 30.0 -> TradingColors.BuyGreen
                    else -> TradingColors.TextPrimary
                },
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(top = 4.dp)
        ) {
            val y70 = size.height * 0.30f
            val y30 = size.height * 0.70f
            drawLine(Color(0x33EF4444), Offset(0f, y70), Offset(size.width, y70), strokeWidth = 1f)
            drawLine(Color(0x3310B981), Offset(0f, y30), Offset(size.width, y30), strokeWidth = 1f)

            if (rsi.size > 1) {
                val slot = size.width / rsi.size.toFloat()
                val path = Path()
                rsi.forEachIndexed { idx, value ->
                    val x = idx * slot + slot / 2f
                    val y = size.height - ((value.toFloat() / 100f) * size.height)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, TradingColors.WaitAmber, style = Stroke(width = 2f))
            }
        }

        Spacer(Modifier.height(10.dp))

        // MACD (12, 26, 9) Panel
        val latestHist = macdHist.lastOrNull() ?: 0.0
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("MACD (12,26,9)", color = TradingColors.TextSecondary, fontSize = 11.sp)
            Text(
                text = "Hist ${fmt(latestHist, 4)}",
                color = if (latestHist >= 0) TradingColors.BuyGreen else TradingColors.SellRed,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(top = 4.dp)
        ) {
            val maxAbs = max(
                max(
                    macdHist.maxOfOrNull { kotlin.math.abs(it) } ?: 0.0,
                    macdLine.maxOfOrNull { kotlin.math.abs(it) } ?: 0.0
                ),
                1e-6
            )
            val midY = size.height / 2f
            drawLine(Color(0x22FFFFFF), Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1f)

            if (macdHist.isNotEmpty()) {
                val slot = size.width / macdHist.size.toFloat()
                val barW = max(2f, slot * 0.55f)
                val pathM = Path()
                val pathS = Path()

                macdHist.forEachIndexed { idx, h ->
                    val x = idx * slot + slot / 2f
                    val barH = ((h / maxAbs) * (size.height * 0.45)).toFloat()
                    val col = if (h >= 0) TradingColors.BuyGreen else TradingColors.SellRed
                    if (barH >= 0) {
                        drawRect(col, Offset(x - barW / 2f, midY - barH), Size(barW, barH))
                    } else {
                        drawRect(col, Offset(x - barW / 2f, midY), Size(barW, -barH))
                    }

                    val ym = midY - ((macdLine[idx] / maxAbs) * (size.height * 0.45)).toFloat()
                    val ys = midY - ((macdSig[idx] / maxAbs) * (size.height * 0.45)).toFloat()
                    if (idx == 0) {
                        pathM.moveTo(x, ym)
                        pathS.moveTo(x, ys)
                    } else {
                        pathM.lineTo(x, ym)
                        pathS.lineTo(x, ys)
                    }
                }
                drawPath(pathM, TradingColors.AccentSky, style = Stroke(width = 1.8f))
                drawPath(pathS, TradingColors.Ema21Violet, style = Stroke(width = 1.8f))
            }
        }
    }
}

private fun formatChartValue(v: Double, decimals: Int): String =
    String.format(Locale.US, "%.${decimals.coerceIn(1, 5)}f", v)
