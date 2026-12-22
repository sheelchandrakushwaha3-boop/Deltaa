package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Candle
import com.example.data.model.FeedConnectionStatus
import com.example.data.model.LiveMarketTrade
import com.example.data.model.MarketInstrument
import com.example.data.model.OrderBookSnapshot
import com.example.data.model.OrderSide
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.Timeframe
import com.example.data.model.TradeOrder
import com.example.ui.components.AnimatedPriceText
import com.example.ui.components.CandlestickChart
import com.example.ui.components.Formatters
import com.example.ui.components.LiveStatusBadge
import com.example.ui.components.OrderBookPanel
import com.example.ui.components.TickerBadge
import com.example.ui.theme.DeltaAmber
import com.example.ui.theme.DeltaAmberContainer
import com.example.ui.theme.DeltaCrimson
import com.example.ui.theme.DeltaCrimsonContainer
import com.example.ui.theme.DeltaMint
import com.example.ui.theme.DeltaMintContainer
import com.example.ui.theme.DeltaOrange
import com.example.ui.theme.DeltaOrangeContainer
import com.example.ui.theme.IconMuted
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoPriceStyle
import com.example.ui.theme.OnDeltaCrimson
import com.example.ui.theme.OnDeltaMint
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCard
import com.example.ui.theme.TerminalElevated
import com.example.ui.viewmodel.UiState
import java.util.Locale
import kotlin.math.max

private enum class DepthTab(val label: String) {
    MY_TRADES("My Trade History"),
    ORDER_BOOK("Order Book"),
    LIVE_TRADES("Live Trades")
}

@Composable
fun TradeScreen(
    instruments: List<MarketInstrument>,
    activeInstrument: MarketInstrument,
    activeTimeframe: Timeframe,
    candles: List<Candle>,
    orderBook: OrderBookSnapshot,
    recentTrades: List<LiveMarketTrade>,
    ordersState: UiState<List<TradeOrder>> = UiState.Success(emptyList()),
    connectionStatus: FeedConnectionStatus,
    availableBalance: Double,
    selectedOrderSide: OrderSide,
    isBusy: Boolean,
    onSelectSymbol: (String) -> Unit,
    onOrderSideChange: (OrderSide) -> Unit,
    onSelectTimeframe: (Timeframe) -> Unit,
    onExecuteTrade: (OrderSide, OrderType, Double, Int, Double?) -> Unit,
    onOpenAddFunds: () -> Unit,
    onViewFullHistory: () -> Unit = {}
) {
    var orderType by remember { mutableStateOf(OrderType.MARKET) }
    var leverage by remember { mutableIntStateOf(10) }
    var marginInput by remember { mutableStateOf("100") }
    var showCoinPicker by remember { mutableStateOf(false) }
    var limitPriceInput by remember(activeInstrument.symbol) {
        mutableStateOf(
            if (activeInstrument.lastPrice > 0.0) Formatters.formatPrice(activeInstrument.lastPrice).replace(",", "")
            else ""
        )
    }
    var activeDepthTab by remember { mutableStateOf(DepthTab.MY_TRADES) }
    val myOrders = (ordersState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(activeInstrument.lastPrice, orderType) {
        if (orderType == OrderType.MARKET && activeInstrument.lastPrice > 0.0 && limitPriceInput.isBlank()) {
            limitPriceInput = String.format(Locale.US, "%.2f", activeInstrument.lastPrice)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // All-Coins Dropdown Trigger + Quick Pair Selector Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = TerminalCard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, DeltaMint.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showCoinPicker = true }
                        .testTag("open_all_coins_picker")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TickerBadge(baseAsset = activeInstrument.baseAsset, size = 28.dp)
                            Column {
                                Text(
                                    text = "${activeInstrument.name} (${activeInstrument.symbol})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap to view all ${instruments.size} coins (BTC, ETH, SOL...)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "All Coins",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeltaOrange,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Select Coin",
                                tint = DeltaMint
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    instruments.forEach { inst ->
                        val selected = inst.symbol == activeInstrument.symbol
                        Surface(
                            color = if (selected) DeltaOrangeContainer else TerminalCard,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) DeltaOrange else TerminalBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectSymbol(inst.symbol) }
                                .testTag("pair_chip_${inst.baseAsset.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${inst.name} (${inst.baseAsset})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) DeltaOrange else InkPrimary
                                )
                                if (inst.lastPrice > 0.0) {
                                    Text(
                                        text = "$${Formatters.formatPrice(inst.lastPrice)}",
                                        style = MonoPriceStyle.copy(fontSize = 11.sp),
                                        color = if (inst.priceChangePct24h >= 0) DeltaMint else DeltaCrimson
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Ticker Summary Header
        item {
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
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TickerBadge(baseAsset = activeInstrument.baseAsset, size = 30.dp)
                            Text(
                                text = activeInstrument.symbol,
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary
                            )
                            LiveStatusBadge(status = connectionStatus)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimatedPriceText(
                                price = activeInstrument.lastPrice,
                                previousPrice = activeInstrument.previousPrice,
                                fontSizeSp = 24,
                                fontWeight = FontWeight.Bold
                            )
                            val pct = activeInstrument.priceChangePct24h
                            Surface(
                                color = if (pct >= 0.0) DeltaMintContainer else DeltaCrimsonContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = Formatters.formatPercent(pct),
                                    style = MonoPriceStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = if (pct >= 0.0) DeltaMint else DeltaCrimson,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("24h High", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        Text(
                            text = Formatters.formatPrice(activeInstrument.high24h),
                            style = MonoPriceStyle.copy(fontSize = 12.sp),
                            color = InkPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("24h Low", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        Text(
                            text = Formatters.formatPrice(activeInstrument.low24h),
                            style = MonoPriceStyle.copy(fontSize = 12.sp),
                            color = InkPrimary
                        )
                    }
                }
            }
        }

        // Timeframe Selector + Live Candlestick Chart
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("LIVE CHART", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Timeframe.entries.forEach { tf ->
                            val selected = tf == activeTimeframe
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) DeltaOrangeContainer else Color.Transparent)
                                    .clickable { onSelectTimeframe(tf) }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = tf.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) DeltaOrange else InkSecondary
                                )
                            }
                        }
                    }
                }

                CandlestickChart(
                    candles = candles,
                    livePrice = activeInstrument.lastPrice
                )
            }
        }

        // Order Execution Card (Buy / Sell)
        item {
            OrderTicketCard(
                activeInstrument = activeInstrument,
                orderSide = selectedOrderSide,
                onOrderSideChange = onOrderSideChange,
                orderType = orderType,
                onOrderTypeChange = {
                    orderType = it
                    if (it == OrderType.LIMIT && activeInstrument.lastPrice > 0.0) {
                        limitPriceInput = String.format(Locale.US, "%.2f", activeInstrument.lastPrice)
                    }
                },
                leverage = leverage,
                onLeverageChange = { leverage = it },
                marginInput = marginInput,
                onMarginInputChange = { marginInput = it },
                limitPriceInput = limitPriceInput,
                onLimitPriceChange = { limitPriceInput = it },
                availableBalance = availableBalance,
                isBusy = isBusy,
                onExecute = {
                    val margin = marginInput.toDoubleOrNull() ?: 0.0
                    val limitPrice = limitPriceInput.replace(",", "").toDoubleOrNull()
                    onExecuteTrade(selectedOrderSide, orderType, margin, leverage, limitPrice)
                },
                onOpenAddFunds = onOpenAddFunds
            )
        }

        // My Trade History / Live Order Book / Live Trades Tape
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DepthTab.entries.forEach { tab ->
                        val selected = activeDepthTab == tab
                        val label = if (tab == DepthTab.MY_TRADES) {
                            "${tab.label} (${myOrders.size})"
                        } else {
                            tab.label
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { activeDepthTab = tab },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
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
                            ),
                            modifier = Modifier.testTag("depth_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                when (activeDepthTab) {
                    DepthTab.MY_TRADES -> {
                        MyTradeHistoryPanel(
                            orders = myOrders,
                            isLoading = ordersState is UiState.Loading,
                            onViewFullHistory = onViewFullHistory
                        )
                    }
                    DepthTab.ORDER_BOOK -> {
                        OrderBookPanel(
                            orderBook = orderBook,
                            onPriceClick = { clickedPrice ->
                                orderType = OrderType.LIMIT
                                limitPriceInput = String.format(Locale.US, "%.2f", clickedPrice)
                            }
                        )
                    }
                    DepthTab.LIVE_TRADES -> {
                        LiveTradesTape(trades = recentTrades)
                    }
                }
            }
        }
    }

    if (showCoinPicker) {
        AllCoinsPickerSheet(
            instruments = instruments,
            activeSymbol = activeInstrument.symbol,
            onDismiss = { showCoinPicker = false },
            onSelectBuy = { symbol ->
                onSelectSymbol(symbol)
                onOrderSideChange(OrderSide.BUY)
                showCoinPicker = false
            },
            onSelectSell = { symbol ->
                onSelectSymbol(symbol)
                onOrderSideChange(OrderSide.SELL)
                showCoinPicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AllCoinsPickerSheet(
    instruments: List<MarketInstrument>,
    activeSymbol: String,
    onDismiss: () -> Unit,
    onSelectBuy: (String) -> Unit,
    onSelectSell: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    val filtered = remember(instruments, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) instruments
        else instruments.filter {
            it.name.lowercase().contains(q) ||
                it.symbol.lowercase().contains(q) ||
                it.baseAsset.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = com.example.ui.theme.TerminalSurface,
        contentColor = InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "All Coins • Select to Buy or Sell",
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search Bitcoin, Ethereum, Solana...", color = InkMuted) },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "Search Coins", tint = IconMuted)
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeltaMint,
                    unfocusedBorderColor = TerminalBorder,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { "picker_${it.symbol}" }) { inst ->
                    val isSelected = inst.symbol == activeSymbol
                    val isPos = inst.priceChangePct24h >= 0.0
                    Surface(
                        color = if (isSelected) DeltaMintContainer.copy(alpha = 0.35f) else TerminalCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isSelected) DeltaMint else TerminalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TickerBadge(baseAsset = inst.baseAsset, size = 32.dp)
                                    Column {
                                        Text(
                                            text = inst.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = InkPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = inst.symbol,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (inst.lastPrice > 0.0) "$${Formatters.formatPrice(inst.lastPrice)}" else "Connecting...",
                                        style = MonoPriceStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = Formatters.formatPercent(inst.priceChangePct24h),
                                        style = MonoPriceStyle.copy(fontSize = 11.sp),
                                        color = if (isPos) DeltaMint else DeltaCrimson
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onSelectBuy(inst.symbol) },
                                    border = BorderStroke(1.dp, DeltaMint.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = DeltaMintContainer.copy(alpha = 0.4f),
                                        contentColor = DeltaMint
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Buy ${inst.baseAsset}", fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = { onSelectSell(inst.symbol) },
                                    border = BorderStroke(1.dp, DeltaCrimson.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = DeltaCrimsonContainer.copy(alpha = 0.4f),
                                        contentColor = DeltaCrimson
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Sell ${inst.baseAsset}", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun OrderTicketCard(
    activeInstrument: MarketInstrument,
    orderSide: OrderSide,
    onOrderSideChange: (OrderSide) -> Unit,
    orderType: OrderType,
    onOrderTypeChange: (OrderType) -> Unit,
    leverage: Int,
    onLeverageChange: (Int) -> Unit,
    marginInput: String,
    onMarginInputChange: (String) -> Unit,
    limitPriceInput: String,
    onLimitPriceChange: (String) -> Unit,
    availableBalance: Double,
    isBusy: Boolean,
    onExecute: () -> Unit,
    onOpenAddFunds: () -> Unit
) {
    val marginAmount = marginInput.toDoubleOrNull() ?: 0.0
    val refPrice = if (orderType == OrderType.LIMIT) {
        limitPriceInput.replace(",", "").toDoubleOrNull() ?: activeInstrument.lastPrice
    } else {
        activeInstrument.lastPrice
    }
    val notional = marginAmount * leverage
    val estQty = if (refPrice > 0.0) notional / refPrice else 0.0
    val estFee = notional * 0.0005
    val estLiq = if (refPrice > 0.0 && leverage > 1) {
        if (orderSide == OrderSide.BUY) {
            refPrice * (1.0 - (0.90 / leverage))
        } else {
            refPrice * (1.0 + (0.90 / leverage))
        }
    } else 0.0

    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TerminalBorder, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Buy / Sell Segmented Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TerminalElevated)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val isBuy = orderSide == OrderSide.BUY
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (isBuy) DeltaMint else Color.Transparent)
                        .clickable { onOrderSideChange(OrderSide.BUY) }
                        .testTag("order_side_buy"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "BUY / LONG",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isBuy) OnDeltaMint else InkSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (!isBuy) DeltaCrimson else Color.Transparent)
                        .clickable { onOrderSideChange(OrderSide.SELL) }
                        .testTag("order_side_sell"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "SELL / SHORT",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (!isBuy) OnDeltaCrimson else InkSecondary
                    )
                }
            }

            // Order Type + Leverage Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OrderType.entries.forEach { type ->
                        val selected = orderType == type
                        Surface(
                            color = if (selected) DeltaOrangeContainer else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) DeltaOrange else TerminalBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOrderTypeChange(type) }
                        ) {
                            Text(
                                text = type.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) DeltaOrange else InkSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(1, 5, 10, 20).forEach { lev ->
                        val selected = leverage == lev
                        Surface(
                            color = if (selected) DeltaOrangeContainer else TerminalElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) DeltaOrange else TerminalBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onLeverageChange(lev) }
                        ) {
                            Text(
                                text = "${lev}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) DeltaOrange else InkSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Limit Price Field (only when LIMIT selected)
            if (orderType == OrderType.LIMIT) {
                OutlinedTextField(
                    value = limitPriceInput,
                    onValueChange = onLimitPriceChange,
                    label = { Text("Limit Price (USDT)", color = InkSecondary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DeltaMint,
                        unfocusedBorderColor = TerminalBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("limit_price_input")
                )
            }

            // Margin Input + Available Balance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Margin: Avail ${Formatters.formatUsd(availableBalance)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                TextButton(
                    onClick = onOpenAddFunds,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("+ Add Funds", color = DeltaOrange, style = MaterialTheme.typography.labelMedium)
                }
            }

            OutlinedTextField(
                value = marginInput,
                onValueChange = onMarginInputChange,
                label = { Text("Margin Amount (USDT)", color = InkSecondary) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeltaMint,
                    unfocusedBorderColor = TerminalBorder,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("margin_amount_input")
            )

            // Quick Allocation % Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(25, 50, 75, 100).forEach { pct ->
                    Surface(
                        color = TerminalElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, TerminalBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val alloc = max(0.0, availableBalance * (pct / 100.0) * 0.995)
                                onMarginInputChange(String.format(Locale.US, "%.2f", alloc))
                            }
                    ) {
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkPrimary,
                            modifier = Modifier.padding(vertical = 7.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            // Summary Estimates
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TerminalElevated.copy(alpha = 0.7f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SummaryRow("Position Size", Formatters.formatUsd(notional))
                SummaryRow("Est. Qty (${activeInstrument.baseAsset})", Formatters.formatQty(estQty))
                SummaryRow("Fee (0.05%)", Formatters.formatUsd(estFee))
                if (estLiq > 0.0) {
                    SummaryRow("Est. Liq Price", "$${Formatters.formatPrice(estLiq)}")
                }
            }

            val btnBg = if (orderSide == OrderSide.BUY) DeltaMint else DeltaCrimson
            val btnFg = if (orderSide == OrderSide.BUY) OnDeltaMint else OnDeltaCrimson
            val btnLabel = if (orderSide == OrderSide.BUY) {
                "BUY / LONG ${activeInstrument.baseAsset}"
            } else {
                "SELL / SHORT ${activeInstrument.baseAsset}"
            }

            Button(
                onClick = onExecute,
                enabled = !isBusy && activeInstrument.lastPrice > 0.0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = btnBg,
                    contentColor = btnFg
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("execute_trade_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = btnFg,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = btnLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        Text(
            text = value,
            style = MonoPriceStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
            color = InkPrimary
        )
    }
}

@Composable
private fun LiveTradesTape(trades: List<LiveMarketTrade>) {
    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Price", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                Text("Size", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                Text("Time", style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
            Spacer(modifier = Modifier.height(6.dp))
            if (trades.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Waiting for live trades...", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
            } else {
                trades.take(12).forEach { t ->
                    val isSell = t.isBuyerMaker
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = Formatters.formatPrice(t.price),
                            style = MonoPriceStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                            color = if (isSell) DeltaCrimson else DeltaMint
                        )
                        Text(
                            text = Formatters.formatQty(t.quantity),
                            style = MonoPriceStyle.copy(fontSize = 12.sp),
                            color = InkPrimary
                        )
                        Text(
                            text = Formatters.formatTimeMs(t.timestampMs),
                            style = MonoPriceStyle.copy(fontSize = 11.sp),
                            color = InkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyTradeHistoryPanel(
    orders: List<TradeOrder>,
    isLoading: Boolean,
    onViewFullHistory: () -> Unit
) {
    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
            .testTag("trade_screen_my_history_panel")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MY RECENT TRADES (${orders.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeltaMint
                )
                if (orders.isNotEmpty()) {
                    TextButton(
                        onClick = onViewFullHistory,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text("Full History", color = DeltaOrange, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = DeltaMint, modifier = Modifier.size(24.dp))
                }
            } else if (orders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Abhi tak koi Buy/Sell trade nahi hai. Upar Buy ya Sell karein — aapki trade history yahan dikhegi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            } else {
                orders.take(15).forEach { order ->
                    val isBuy = OrderSide.safeValueOf(order.side) == OrderSide.BUY
                    val status = OrderStatus.safeValueOf(order.status)
                    val (statusBg, statusFg) = when (status) {
                        OrderStatus.FILLED -> DeltaMintContainer to DeltaMint
                        OrderStatus.OPEN -> DeltaAmberContainer to DeltaAmber
                        OrderStatus.CANCELLED -> DeltaCrimsonContainer to DeltaCrimson
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(TerminalElevated.copy(alpha = 0.65f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (isBuy) DeltaMintContainer else DeltaCrimsonContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "${order.side} ${order.orderType}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isBuy) DeltaMint else DeltaCrimson,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = order.symbol,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "${order.leverage}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                            Surface(color = statusBg, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = order.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusFg,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Price $${Formatters.formatPrice(order.price)} • Qty ${Formatters.formatQty(order.quantity)}",
                                style = MonoPriceStyle.copy(fontSize = 11.sp),
                                color = InkSecondary
                            )
                            Text(
                                text = Formatters.formatUsd(order.totalValue),
                                style = MonoPriceStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                color = InkPrimary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = Formatters.formatTimestamp(order.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                            if (order.realizedPnl != 0.0) {
                                Text(
                                    text = "PnL: ${Formatters.formatSignedUsd(order.realizedPnl)}",
                                    style = MonoPriceStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = if (order.realizedPnl >= 0.0) DeltaMint else DeltaCrimson
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
