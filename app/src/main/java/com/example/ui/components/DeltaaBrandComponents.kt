package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Candle
import com.example.data.model.FeedConnectionStatus
import com.example.data.model.OrderBookLevel
import com.example.data.model.OrderBookSnapshot
import com.example.ui.theme.DeltaAmber
import com.example.ui.theme.DeltaCrimson
import com.example.ui.theme.DeltaCrimsonContainer
import com.example.ui.theme.DeltaIconOrange
import com.example.ui.theme.DeltaMint
import com.example.ui.theme.DeltaMintContainer
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoPriceStyle
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCard
import com.google.firebase.Timestamp
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object Formatters {
    private val usdFmt = DecimalFormat("#,##0.00")
    private val priceHighFmt = DecimalFormat("#,##0.00")
    private val priceMidFmt = DecimalFormat("#,##0.000")
    private val priceLowFmt = DecimalFormat("0.0000")
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val dateTimeFmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())

    fun formatPrice(price: Double): String = when {
        price <= 0.0 -> "--"
        price >= 100.0 -> priceHighFmt.format(price)
        price >= 1.0 -> priceMidFmt.format(price)
        else -> priceLowFmt.format(price)
    }

    fun formatUsd(value: Double): String = "$${usdFmt.format(value)}"

    fun formatSignedUsd(value: Double): String {
        val sign = if (value >= 0.0) "+" else "-"
        return "$sign$${usdFmt.format(abs(value))}"
    }

    fun formatPercent(pct: Double): String {
        val sign = if (pct >= 0.0) "+" else ""
        return "$sign${String.format(Locale.US, "%.2f", pct)}%"
    }

    fun formatQty(qty: Double): String = when {
        qty >= 100.0 -> String.format(Locale.US, "%.2f", qty)
        qty >= 1.0 -> String.format(Locale.US, "%.3f", qty)
        else -> String.format(Locale.US, "%.5f", qty)
    }

    fun formatCompactVol(vol: Double): String = when {
        vol >= 1_000_000_000.0 -> String.format(Locale.US, "$%.2fB", vol / 1_000_000_000.0)
        vol >= 1_000_000.0 -> String.format(Locale.US, "$%.1fM", vol / 1_000_000.0)
        vol >= 1_000.0 -> String.format(Locale.US, "$%.1fK", vol / 1_000.0)
        else -> String.format(Locale.US, "$%.0f", vol)
    }

    fun formatTimeMs(ms: Long): String = timeFmt.format(Date(ms))

    fun formatTimestamp(ts: Timestamp?): String {
        val date = ts?.toDate() ?: Date()
        return dateTimeFmt.format(date)
    }
}

@Composable
fun DeltaaHeaderBrand(
    connectionStatus: FeedConnectionStatus,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_deltaa_logo),
            contentDescription = "Deltaa Exchange Logo",
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .border(1.dp, DeltaIconOrange.copy(alpha = 0.5f), RoundedCornerShape(9.dp)),
            contentScale = ContentScale.Crop
        )
        Column {
            Text(
                text = "DELTAA EXCHANGE",
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            LiveStatusBadge(status = connectionStatus)
        }
    }
}

@Composable
fun LiveStatusBadge(status: FeedConnectionStatus) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val (dotColor, label) = when (status) {
        FeedConnectionStatus.LIVE_STREAM -> DeltaMint to "LIVE STREAM"
        FeedConnectionStatus.LIVE_POLLING -> DeltaMint to "LIVE FEED"
        FeedConnectionStatus.CONNECTING -> DeltaAmber to "CONNECTING"
        FeedConnectionStatus.RECONNECTING -> DeltaCrimson to "RETRYING"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .alpha(pulseAlpha)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = dotColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp
        )
    }
}

@Composable
fun SparklineChart(
    points: List<Double>,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val strokeColor = if (isPositive) DeltaMint else DeltaCrimson
    Canvas(modifier = modifier) {
        if (points.size < 2) {
            drawLine(
                color = strokeColor.copy(alpha = 0.4f),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2f
            )
            return@Canvas
        }

        val minVal = points.minOrNull() ?: 0.0
        val maxVal = points.maxOrNull() ?: 1.0
        val range = (maxVal - minVal).takeIf { it > 1e-9 } ?: 1.0
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()

        points.forEachIndexed { idx, value ->
            val x = idx * stepX
            val normalizedY = ((value - minVal) / range).toFloat()
            val y = size.height - (normalizedY * size.height * 0.8f + size.height * 0.1f)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(strokeColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = strokeColor,
            style = Stroke(width = 2.2f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun CandlestickChart(
    candles: List<Candle>,
    livePrice: Double,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(candles.size) { mutableStateOf<Int?>(null) }

    val inspected = selectedIndex?.let { candles.getOrNull(it) } ?: candles.lastOrNull()

    Column(modifier = modifier) {
        // OHLC Readout strip
        if (inspected != null) {
            val isBull = inspected.close >= inspected.open
            val candleColor = if (isBull) DeltaMint else DeltaCrimson
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OhlcTag("O", Formatters.formatPrice(inspected.open), candleColor)
                OhlcTag("H", Formatters.formatPrice(inspected.high), candleColor)
                OhlcTag("L", Formatters.formatPrice(inspected.low), candleColor)
                OhlcTag("C", Formatters.formatPrice(inspected.close), candleColor)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(TerminalCard)
                .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
                .padding(8.dp)
        ) {
            if (candles.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Streaming live candlesticks...",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            } else {
                val minLow = candles.minOf { it.low }
                val maxHigh = candles.maxOf { it.high }
                val priceRange = (maxHigh - minLow).takeIf { it > 1e-9 } ?: 1.0
                val maxVol = candles.maxOf { it.volume }.takeIf { it > 1e-9 } ?: 1.0

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(candles) {
                            detectTapGestures { offset ->
                                val idx = ((offset.x / size.width) * candles.size)
                                    .roundToInt()
                                    .coerceIn(0, candles.lastIndex)
                                selectedIndex = if (selectedIndex == idx) null else idx
                            }
                        }
                        .pointerInput(candles) {
                            detectHorizontalDragGestures(
                                onDragEnd = { selectedIndex = null },
                                onDragCancel = { selectedIndex = null }
                            ) { change, _ ->
                                val idx = ((change.position.x / size.width) * candles.size)
                                    .roundToInt()
                                    .coerceIn(0, candles.lastIndex)
                                selectedIndex = idx
                            }
                        }
                ) {
                    val chartHeight = size.height * 0.78f
                    val volumeTop = size.height * 0.82f
                    val volumeHeight = size.height * 0.17f
                    val rightLabelPadding = 6.dp.toPx()
                    val drawableWidth = size.width - rightLabelPadding

                    // Subtle horizontal gridlines
                    val gridSteps = 4
                    for (g in 0..gridSteps) {
                        val y = (chartHeight / gridSteps) * g
                        drawLine(
                            color = TerminalBorder.copy(alpha = 0.5f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                    }

                    val slotWidth = drawableWidth / candles.size.coerceAtLeast(1)
                    val bodyWidth = (slotWidth * 0.62f).coerceIn(3f, 18f)

                    candles.forEachIndexed { idx, candle ->
                        val centerX = idx * slotWidth + slotWidth / 2f
                        val isBull = candle.close >= candle.open
                        val color = if (isBull) DeltaMint else DeltaCrimson

                        fun yForPrice(p: Double): Float {
                            val norm = ((p - minLow) / priceRange).toFloat()
                            return chartHeight - (norm * (chartHeight - 12f) + 6f)
                        }

                        val highY = yForPrice(candle.high)
                        val lowY = yForPrice(candle.low)
                        val openY = yForPrice(candle.open)
                        val closeY = yForPrice(candle.close)

                        // Wick
                        drawLine(
                            color = color,
                            start = Offset(centerX, highY),
                            end = Offset(centerX, lowY),
                            strokeWidth = 2f
                        )

                        // Candle body
                        val topY = minOf(openY, closeY)
                        val bodyH = abs(closeY - openY).coerceAtLeast(2.5f)
                        drawRect(
                            color = color,
                            topLeft = Offset(centerX - bodyWidth / 2f, topY),
                            size = Size(bodyWidth, bodyH)
                        )

                        // Volume bar
                        val volH = ((candle.volume / maxVol).toFloat() * volumeHeight).coerceAtLeast(2f)
                        drawRect(
                            color = color.copy(alpha = 0.30f),
                            topLeft = Offset(centerX - bodyWidth / 2f, volumeTop + volumeHeight - volH),
                            size = Size(bodyWidth, volH)
                        )
                    }

                    // Live price dashed horizontal marker
                    if (livePrice in minLow..maxHigh) {
                        val norm = ((livePrice - minLow) / priceRange).toFloat()
                        val liveY = chartHeight - (norm * (chartHeight - 12f) + 6f)
                        drawLine(
                            color = DeltaMint.copy(alpha = 0.85f),
                            start = Offset(0f, liveY),
                            end = Offset(size.width, liveY),
                            strokeWidth = 1.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        )
                    }

                    // Crosshair vertical line if scrubbing
                    selectedIndex?.let { idx ->
                        val cx = idx * slotWidth + slotWidth / 2f
                        drawLine(
                            color = InkPrimary.copy(alpha = 0.45f),
                            start = Offset(cx, 0f),
                            end = Offset(cx, size.height),
                            strokeWidth = 1.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                        )
                    }
                }

                // High / Low price labels overlay on right
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = Formatters.formatPrice(maxHigh),
                        style = MonoPriceStyle.copy(fontSize = 10.sp),
                        color = InkMuted
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 36.dp, end = 4.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = Formatters.formatPrice(minLow),
                        style = MonoPriceStyle.copy(fontSize = 10.sp),
                        color = InkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun OhlcTag(label: String, value: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted
        )
        Text(
            text = value,
            style = MonoPriceStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

@Composable
fun OrderBookPanel(
    orderBook: OrderBookSnapshot,
    onPriceClick: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Price (USDT)", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                Text("Size", style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
            Spacer(modifier = Modifier.height(6.dp))

            val asks = orderBook.asks.take(6).reversed()
            val bids = orderBook.bids.take(6)

            if (asks.isEmpty() && bids.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Loading depth...", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
            } else {
                asks.forEach { level ->
                    OrderBookRow(level = level, isBid = false, onClick = { onPriceClick(level.price) })
                }

                // Spread divider
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Spread",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                    Text(
                        text = "${Formatters.formatPrice(orderBook.spread)} (${String.format(Locale.US, "%.3f", orderBook.spreadPct)}%)",
                        style = MonoPriceStyle.copy(fontSize = 10.sp),
                        color = InkSecondary
                    )
                }

                bids.forEach { level ->
                    OrderBookRow(level = level, isBid = true, onClick = { onPriceClick(level.price) })
                }
            }
        }
    }
}

@Composable
private fun OrderBookRow(
    level: OrderBookLevel,
    isBid: Boolean,
    onClick: () -> Unit
) {
    val textColor = if (isBid) DeltaMint else DeltaCrimson
    val barColor = if (isBid) DeltaMintContainer else DeltaCrimsonContainer

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(level.depthRatio)
                .align(Alignment.CenterEnd)
                .background(barColor.copy(alpha = 0.7f))
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = Formatters.formatPrice(level.price),
                style = MonoPriceStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = textColor
            )
            Text(
                text = Formatters.formatQty(level.quantity),
                style = MonoPriceStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = InkPrimary,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
fun AnimatedPriceText(
    price: Double,
    previousPrice: Double,
    fontSizeSp: Int = 16,
    fontWeight: FontWeight = FontWeight.Bold
) {
    val targetColor = when {
        price > previousPrice && previousPrice > 0.0 -> DeltaMint
        price < previousPrice && previousPrice > 0.0 -> DeltaCrimson
        else -> InkPrimary
    }
    val color by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(450),
        label = "tick_color"
    )
    Text(
        text = "$${Formatters.formatPrice(price)}",
        style = MonoPriceStyle.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = fontSizeSp.sp,
            fontWeight = fontWeight
        ),
        color = color
    )
}

@Composable
fun TickerBadge(baseAsset: String, size: Dp = 36.dp) {
    val bgColor = when (baseAsset) {
        "BTC" -> Color(0xFFF7931A)
        "ETH" -> Color(0xFF627EEA)
        "SOL" -> Color(0xFF14F195)
        "BNB" -> Color(0xFFF3BA2F)
        "XRP" -> Color(0xFF38BDF8)
        "DOGE" -> Color(0xFFC2A633)
        "AVAX" -> Color(0xFFE84142)
        "ADA" -> Color(0xFF0033AD)
        "SUI" -> Color(0xFF4DA2FF)
        "XAU" -> Color(0xFFF5B700)
        "XAG" -> Color(0xFFCBD5E1)
        "AAPL" -> Color(0xFFE2E8F0)
        "NVDA" -> Color(0xFF76B900)
        "TSLA" -> Color(0xFFE31937)
        "MSFT" -> Color(0xFF00A4EF)
        "AMZN" -> Color(0xFFFF9900)
        "GOOGL" -> Color(0xFF4285F4)
        "META" -> Color(0xFF0668E1)
        "AMD" -> Color(0xFFED1C24)
        "TSM" -> Color(0xFF60A5FA)
        "ASML" -> Color(0xFF3B82F6)
        "BABA" -> Color(0xFFFF6A00)
        else -> DeltaMint
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor.copy(alpha = 0.16f))
            .border(1.dp, bgColor.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = baseAsset.take(3),
            style = MaterialTheme.typography.labelSmall,
            color = bgColor,
            fontWeight = FontWeight.Bold
        )
    }
}
