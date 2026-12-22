package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MarketInstrument
import com.example.data.model.OptionPricingEngine
import com.example.data.model.OrderSide
import com.example.data.model.OrderStatus
import com.example.data.model.Position
import com.example.data.model.PositionSide
import com.example.data.model.PositionStatus
import com.example.data.model.TradeOrder
import com.example.ui.components.Formatters
import com.example.ui.components.TickerBadge
import com.example.ui.theme.DeltaAmber
import com.example.ui.theme.DeltaAmberContainer
import com.example.ui.theme.DeltaCrimson
import com.example.ui.theme.DeltaCrimsonContainer
import com.example.ui.theme.DeltaMint
import com.example.ui.theme.DeltaMintContainer
import com.example.ui.theme.DeltaOrange
import com.example.ui.theme.DeltaOrangeContainer
import com.example.ui.theme.OnDeltaOrange
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoPriceStyle
import com.example.ui.theme.OnDeltaMint
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCard
import com.example.ui.theme.TerminalElevated
import com.example.ui.viewmodel.PortfolioSummary
import com.example.ui.viewmodel.UiState

private enum class PositionsTab(val label: String) {
    OPEN_POSITIONS("Positions"),
    OPEN_ORDERS("Open Orders"),
    HISTORY("History")
}

@Composable
fun PositionsScreen(
    positionsState: UiState<List<Position>>,
    ordersState: UiState<List<TradeOrder>>,
    instruments: List<MarketInstrument>,
    portfolio: PortfolioSummary,
    isBusy: Boolean,
    openHistorySignal: Int = 0,
    onClosePosition: (Position) -> Unit,
    onCancelOrder: (TradeOrder) -> Unit,
    onGoToTrade: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(PositionsTab.OPEN_POSITIONS) }
    androidx.compose.runtime.LaunchedEffect(openHistorySignal) {
        if (openHistorySignal > 0) {
            selectedTab = PositionsTab.HISTORY
        }
    }
    var selectedExpiryFilter by remember { mutableStateOf<String?>(null) }
    val priceMap = remember(instruments) { instruments.associateBy({ it.symbol }, { it.lastPrice }) }

    val allPositions = (positionsState as? UiState.Success)?.data.orEmpty()
    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()

    val availableOptionExpiries = remember(allPositions, allOrders) {
        (allPositions.mapNotNull { OptionPricingEngine.parseExpiryDisplay(it.symbol) } +
            allOrders.mapNotNull { OptionPricingEngine.parseExpiryDisplay(it.symbol) })
            .distinct()
    }

    val openPositions = remember(allPositions, selectedExpiryFilter) {
        allPositions.filter {
            it.status == PositionStatus.OPEN.name &&
                (selectedExpiryFilter == null || OptionPricingEngine.parseExpiryDisplay(it.symbol) == selectedExpiryFilter)
        }
    }
    val openOrders = remember(allOrders, selectedExpiryFilter) {
        allOrders.filter {
            it.status == OrderStatus.OPEN.name &&
                (selectedExpiryFilter == null || OptionPricingEngine.parseExpiryDisplay(it.symbol) == selectedExpiryFilter)
        }
    }
    val historyOrders = remember(allOrders, selectedExpiryFilter) {
        allOrders.filter {
            it.status != OrderStatus.OPEN.name &&
                (selectedExpiryFilter == null || OptionPricingEngine.parseExpiryDisplay(it.symbol) == selectedExpiryFilter)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "POSITIONS & TRADES",
                style = MaterialTheme.typography.headlineSmall,
                color = InkPrimary
            )
        }

        // Live Unrealized PnL Summary Banner
        item {
            val pnlColor = if (portfolio.unrealizedPnl >= 0.0) DeltaMint else DeltaCrimson
            Surface(
                color = TerminalCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, TerminalBorder, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("UNREALIZED PNL (LIVE)", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatSignedUsd(portfolio.unrealizedPnl),
                            style = MonoPriceStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                            color = pnlColor
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("ACTIVE MARGIN", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatUsd(portfolio.usedMargin),
                            style = MonoPriceStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                            color = InkPrimary
                        )
                    }
                }
            }
        }

        // Tab Switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TerminalCard)
                    .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PositionsTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    val countSuffix = when (tab) {
                        PositionsTab.OPEN_POSITIONS -> " (${openPositions.size})"
                        PositionsTab.OPEN_ORDERS -> " (${openOrders.size})"
                        PositionsTab.HISTORY -> " (${historyOrders.size})"
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) DeltaOrangeContainer else Color.Transparent)
                            .clickable { selectedTab = tab }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${tab.label}$countSuffix",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) DeltaOrange else InkSecondary
                        )
                    }
                }
            }
        }

        if (availableOptionExpiries.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        val selected = selectedExpiryFilter == null
                        FilterChip(
                            selected = selected,
                            onClick = { selectedExpiryFilter = null },
                            label = { Text("All Expiries") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeltaOrangeContainer,
                                selectedLabelColor = DeltaOrange,
                                containerColor = TerminalCard,
                                labelColor = InkSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = TerminalBorder,
                                selectedBorderColor = DeltaOrange.copy(alpha = 0.7f)
                            )
                        )
                    }
                    items(availableOptionExpiries, key = { "pos_exp_$it" }) { exp ->
                        val selected = selectedExpiryFilter == exp
                        FilterChip(
                            selected = selected,
                            onClick = { selectedExpiryFilter = if (selected) null else exp },
                            label = { Text("Exp: $exp") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeltaAmberContainer,
                                selectedLabelColor = DeltaAmber,
                                containerColor = TerminalCard,
                                labelColor = InkSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = TerminalBorder,
                                selectedBorderColor = DeltaAmber.copy(alpha = 0.6f)
                            )
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            PositionsTab.OPEN_POSITIONS -> {
                when (positionsState) {
                    is UiState.Loading -> item { LoadingCard() }
                    is UiState.Error -> item { ErrorBanner(positionsState.message) }
                    is UiState.Success -> {
                        if (openPositions.isEmpty()) {
                            item {
                                EmptyTradeState(
                                    title = "No Open Positions",
                                    subtitle = "Open a Buy (Long) or Sell (Short) position on the live terminal.",
                                    ctaLabel = "Go to Live Trade",
                                    onCtaClick = onGoToTrade
                                )
                            }
                        } else {
                            items(openPositions, key = { it.id }) { pos ->
                                val markPrice = priceMap[pos.symbol]?.takeIf { it > 0.0 }
                                    ?: OptionPricingEngine.markPriceForSymbol(pos.symbol, instruments)
                                    ?: pos.entryPrice
                                OpenPositionCard(
                                    position = pos,
                                    markPrice = markPrice,
                                    isBusy = isBusy,
                                    onClose = { onClosePosition(pos) }
                                )
                            }
                        }
                    }
                }
            }

            PositionsTab.OPEN_ORDERS -> {
                when (ordersState) {
                    is UiState.Loading -> item { LoadingCard() }
                    is UiState.Error -> item { ErrorBanner(ordersState.message) }
                    is UiState.Success -> {
                        if (openOrders.isEmpty()) {
                            item {
                                EmptyTradeState(
                                    title = "No Open Limit Orders",
                                    subtitle = "Place a Limit Buy or Limit Sell order and it will auto-fill when live market hits your price.",
                                    ctaLabel = "Place Limit Order",
                                    onCtaClick = onGoToTrade
                                )
                            }
                        } else {
                            items(openOrders, key = { it.id }) { order ->
                                OrderCard(
                                    order = order,
                                    isBusy = isBusy,
                                    onCancel = { onCancelOrder(order) }
                                )
                            }
                        }
                    }
                }
            }

            PositionsTab.HISTORY -> {
                when (ordersState) {
                    is UiState.Loading -> item { LoadingCard() }
                    is UiState.Error -> item { ErrorBanner(ordersState.message) }
                    is UiState.Success -> {
                        if (historyOrders.isEmpty()) {
                            item {
                                EmptyTradeState(
                                    title = "No Trade History Yet",
                                    subtitle = "Executed buy and sell trades will appear here.",
                                    ctaLabel = "Start Trading",
                                    onCtaClick = onGoToTrade
                                )
                            }
                        } else {
                            items(historyOrders, key = { it.id }) { order ->
                                OrderCard(order = order, isBusy = isBusy, onCancel = null)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenPositionCard(
    position: Position,
    markPrice: Double,
    isBusy: Boolean,
    onClose: () -> Unit
) {
    val isLong = PositionSide.safeValueOf(position.side) == PositionSide.LONG
    val pnl = position.unrealizedPnl(markPrice)
    val roe = position.roePercent(markPrice)
    val pnlColor = if (pnl >= 0.0) DeltaMint else DeltaCrimson

    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TerminalBorder, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val expiryTag = remember(position.symbol) { OptionPricingEngine.parseExpiryDisplay(position.symbol) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TickerBadge(baseAsset = position.baseAsset, size = 30.dp)
                    Column {
                        Text(position.symbol, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                color = if (isLong) DeltaMintContainer else DeltaCrimsonContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${position.side} ${position.leverage}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isLong) DeltaMint else DeltaCrimson,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            if (expiryTag != null) {
                                Surface(
                                    color = DeltaAmberContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Exp: $expiryTag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeltaAmber,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatSignedUsd(pnl),
                        style = MonoPriceStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        color = pnlColor
                    )
                    Text(
                        text = Formatters.formatPercent(roe),
                        style = MonoPriceStyle.copy(fontSize = 11.sp),
                        color = pnlColor
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCol("Qty (${position.baseAsset})", Formatters.formatQty(position.quantity))
                MetricCol("Entry Price", "$${Formatters.formatPrice(position.entryPrice)}")
                MetricCol("Live Mark", "$${Formatters.formatPrice(markPrice)}")
                MetricCol("Margin", Formatters.formatUsd(position.marginUsed))
            }

            OutlinedButton(
                onClick = onClose,
                enabled = !isBusy,
                border = BorderStroke(1.dp, DeltaCrimson.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaCrimson),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("close_position_button")
            ) {
                Text("Close Position @ Market ($${Formatters.formatPrice(markPrice)})", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun OrderCard(
    order: TradeOrder,
    isBusy: Boolean,
    onCancel: (() -> Unit)?
) {
    val isBuy = OrderSide.safeValueOf(order.side) == OrderSide.BUY
    val status = OrderStatus.safeValueOf(order.status)
    val (statusBg, statusFg) = when (status) {
        OrderStatus.FILLED -> DeltaMintContainer to DeltaMint
        OrderStatus.OPEN -> DeltaAmberContainer to DeltaAmber
        OrderStatus.CANCELLED -> DeltaCrimsonContainer to DeltaCrimson
    }

    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val orderExpiryTag = remember(order.symbol) { OptionPricingEngine.parseExpiryDisplay(order.symbol) }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = if (isBuy) DeltaMintContainer else DeltaCrimsonContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${order.side} ${order.orderType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isBuy) DeltaMint else DeltaCrimson,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(order.symbol, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                    if (orderExpiryTag != null) {
                        Surface(color = DeltaAmberContainer, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = orderExpiryTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = DeltaAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text("${order.leverage}x", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                }

                Surface(color = statusBg, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = order.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCol("Price", "$${Formatters.formatPrice(order.price)}")
                MetricCol("Qty", Formatters.formatQty(order.quantity))
                MetricCol("Value", Formatters.formatUsd(order.totalValue))
                MetricCol("Time", Formatters.formatTimestamp(order.createdAt))
            }

            if (order.realizedPnl != 0.0) {
                val pnlColor = if (order.realizedPnl >= 0.0) DeltaMint else DeltaCrimson
                Text(
                    text = "Realized PnL: ${Formatters.formatSignedUsd(order.realizedPnl)}",
                    style = MonoPriceStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    color = pnlColor
                )
            }

            if (onCancel != null && status == OrderStatus.OPEN) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, TerminalBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .testTag("cancel_order_button")
                ) {
                    Text("Cancel Limit Order & Refund Margin")
                }
            }
        }
    }
}

@Composable
private fun MetricCol(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        Text(
            text = value,
            style = MonoPriceStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
            color = InkPrimary
        )
    }
}

@Composable
private fun EmptyTradeState(
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit
) {
    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TerminalBorder, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CandlestickChart,
                contentDescription = title,
                tint = DeltaMint,
                modifier = Modifier.size(40.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Button(
                onClick = onCtaClick,
                colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = OnDeltaOrange),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(ctaLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LoadingCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = DeltaMint)
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        color = DeltaCrimsonContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            color = DeltaCrimson,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(14.dp)
        )
    }
}
