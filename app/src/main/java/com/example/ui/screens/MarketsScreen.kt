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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AssetCategory
import com.example.data.model.FeedConnectionStatus
import com.example.data.model.MarketInstrument
import com.example.data.model.OrderSide
import com.example.ui.components.AnimatedPriceText
import com.example.ui.components.DeltaaHeaderBrand
import com.example.ui.components.Formatters
import com.example.ui.components.SparklineChart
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

private enum class MarketFilter(val label: String) {
    ALL("All Markets"),
    CRYPTO("Crypto"),
    US_SHARES("US Shares"),
    INTL_SHARES("Intl Shares"),
    COMMODITIES("Gold & Silver"),
    GAINERS("Gainers"),
    LOSERS("Losers")
}

@Composable
fun MarketsScreen(
    instruments: List<MarketInstrument>,
    portfolio: PortfolioSummary,
    connectionStatus: FeedConnectionStatus,
    isAdmin: Boolean = false,
    onSelectMarket: (String) -> Unit,
    onTradeCoin: (symbol: String, side: OrderSide) -> Unit,
    onOpenOptions: (symbol: String) -> Unit,
    onRefresh: () -> Unit,
    onOpenAddFunds: () -> Unit,
    onOpenPayout: () -> Unit,
    onOpenShareApp: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(MarketFilter.ALL) }

    val filteredInstruments = remember(instruments, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        val byCategory = when (selectedFilter) {
            MarketFilter.ALL -> instruments
            MarketFilter.CRYPTO -> instruments.filter { it.category == AssetCategory.CRYPTO }
            MarketFilter.US_SHARES -> instruments.filter { it.category == AssetCategory.US_SHARES }
            MarketFilter.INTL_SHARES -> instruments.filter { it.category == AssetCategory.INTL_SHARES }
            MarketFilter.COMMODITIES -> instruments.filter { it.category == AssetCategory.COMMODITIES }
            MarketFilter.GAINERS -> instruments.sortedByDescending { it.priceChangePct24h }
            MarketFilter.LOSERS -> instruments.sortedBy { it.priceChangePct24h }
        }
        if (q.isEmpty()) byCategory else {
            byCategory.filter {
                it.symbol.lowercase().contains(q) ||
                    it.name.lowercase().contains(q) ||
                    it.baseAsset.lowercase().contains(q) ||
                    it.category.label.lowercase().contains(q)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DeltaaHeaderBrand(connectionStatus = connectionStatus)
                Row {
                    if (isAdmin) {
                        IconButton(
                            onClick = onOpenShareApp,
                            modifier = Modifier.testTag("markets_share_app_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share App & Download Link",
                                tint = DeltaMint
                            )
                        }
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_markets_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh live prices",
                            tint = InkSecondary
                        )
                    }
                }
            }
        }

        item {
            PortfolioHeroCard(
                portfolio = portfolio,
                onOpenAddFunds = onOpenAddFunds,
                onOpenPayout = onOpenPayout
            )
        }

        // Quick All-Markets Strip (Crypto, Gold, Silver, US & Intl Shares)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "GLOBAL MARKETS (${instruments.size}) • CRYPTO, SHARES, GOLD & SILVER",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(instruments, key = { "strip_${it.symbol}" }) { inst ->
                        val isPositive = inst.priceChangePct24h >= 0.0
                        Surface(
                            color = TerminalCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TerminalBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectMarket(inst.symbol) }
                                .testTag("quick_coin_${inst.baseAsset.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TickerBadge(baseAsset = inst.baseAsset, size = 26.dp)
                                Column {
                                    Text(
                                        text = "${inst.name} (${inst.baseAsset})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (inst.lastPrice > 0.0) "$${Formatters.formatPrice(inst.lastPrice)}" else "Live...",
                                            style = MonoPriceStyle.copy(fontSize = 11.sp),
                                            color = InkSecondary
                                        )
                                        Text(
                                            text = Formatters.formatPercent(inst.priceChangePct24h),
                                            style = MonoPriceStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                            color = if (isPositive) DeltaMint else DeltaCrimson
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search Bitcoin, Apple, NVDA, Gold, Silver, TSMC...", color = InkMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search markets",
                        tint = InkMuted
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = InkSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeltaMint,
                    unfocusedBorderColor = TerminalBorder,
                    focusedContainerColor = TerminalCard,
                    unfocusedContainerColor = TerminalCard,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("market_search_input")
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(MarketFilter.entries) { filter ->
                    val selected = selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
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
                        modifier = Modifier.testTag("market_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("INSTRUMENT (${filteredInstruments.size})", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                Text("BUY / SELL / OPTIONS", style = MaterialTheme.typography.labelSmall, color = InkMuted)
            }
        }

        if (filteredInstruments.isEmpty()) {
            item {
                Surface(
                    color = TerminalCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = "No matching coins, shares, or commodities found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(filteredInstruments, key = { it.symbol }) { instrument ->
                MarketInstrumentRow(
                    instrument = instrument,
                    onClick = { onSelectMarket(instrument.symbol) },
                    onBuyClick = { onTradeCoin(instrument.symbol, OrderSide.BUY) },
                    onSellClick = { onTradeCoin(instrument.symbol, OrderSide.SELL) },
                    onOptionsClick = { onOpenOptions(instrument.symbol) }
                )
            }
        }
    }
}

@Composable
private fun PortfolioHeroCard(
    portfolio: PortfolioSummary,
    onOpenAddFunds: () -> Unit,
    onOpenPayout: () -> Unit
) {
    val pnlColor = if (portfolio.unrealizedPnl >= 0.0) DeltaMint else DeltaCrimson
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TerminalCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TerminalBorder, RoundedCornerShape(16.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            DeltaMintContainer.copy(alpha = 0.35f),
                            TerminalCard,
                            TerminalElevated.copy(alpha = 0.7f)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = "TOTAL TRADING EQUITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = Formatters.formatUsd(portfolio.totalEquity),
                            style = MonoPriceStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                    }

                    Surface(
                        color = if (portfolio.unrealizedPnl >= 0.0) DeltaMintContainer else DeltaCrimsonContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text("LIVE PNL", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                            Text(
                                text = Formatters.formatSignedUsd(portfolio.unrealizedPnl),
                                style = MonoPriceStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                color = pnlColor
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column {
                        Text("Available Margin", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        Text(
                            text = Formatters.formatUsd(portfolio.availableBalance),
                            style = MonoPriceStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            color = InkPrimary
                        )
                    }
                    Column {
                        Text("Used Margin", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        Text(
                            text = Formatters.formatUsd(portfolio.usedMargin),
                            style = MonoPriceStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            color = InkPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenAddFunds,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeltaOrange,
                            contentColor = OnDeltaOrange
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("markets_add_funds_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircleOutline,
                            contentDescription = "Add Funds",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Funds", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onOpenPayout,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                        border = BorderStroke(1.dp, TerminalBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("markets_payout_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "Payout Funds",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Payout", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketInstrumentRow(
    instrument: MarketInstrument,
    onClick: () -> Unit,
    onBuyClick: () -> Unit,
    onSellClick: () -> Unit,
    onOptionsClick: () -> Unit
) {
    val isPositive = instrument.priceChangePct24h >= 0.0
    val badgeBg = if (isPositive) DeltaMintContainer else DeltaCrimsonContainer
    val badgeFg = if (isPositive) DeltaMint else DeltaCrimson

    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("market_row_${instrument.baseAsset.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    TickerBadge(baseAsset = instrument.baseAsset)
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = instrument.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = instrument.symbol,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                            Surface(
                                color = if (instrument.category == AssetCategory.COMMODITIES) DeltaAmberContainer else TerminalElevated,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = instrument.category.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = if (instrument.category == AssetCategory.COMMODITIES) DeltaAmber else InkSecondary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                SparklineChart(
                    points = instrument.sparkline,
                    isPositive = isPositive,
                    modifier = Modifier
                        .width(50.dp)
                        .height(24.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.weight(0.95f)
                ) {
                    AnimatedPriceText(
                        price = instrument.lastPrice,
                        previousPrice = instrument.previousPrice,
                        fontSizeSp = 15,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeBg)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = Formatters.formatPercent(instrument.priceChangePct24h),
                            style = MonoPriceStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                            color = badgeFg
                        )
                    }
                }
            }

            // Direct Buy, Sell & Option Chain Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onBuyClick,
                    border = BorderStroke(1.dp, DeltaMint.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = DeltaMintContainer.copy(alpha = 0.45f),
                        contentColor = DeltaMint
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("market_buy_${instrument.baseAsset.lowercase()}")
                ) {
                    Text(
                        text = "Buy ${instrument.baseAsset}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onSellClick,
                    border = BorderStroke(1.dp, DeltaCrimson.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = DeltaCrimsonContainer.copy(alpha = 0.45f),
                        contentColor = DeltaCrimson
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("market_sell_${instrument.baseAsset.lowercase()}")
                ) {
                    Text(
                        text = "Sell ${instrument.baseAsset}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onOptionsClick,
                    border = BorderStroke(1.dp, DeltaAmber.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = DeltaAmberContainer.copy(alpha = 0.35f),
                        contentColor = DeltaAmber
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("market_options_${instrument.baseAsset.lowercase()}")
                ) {
                    Text(
                        text = "Options",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
