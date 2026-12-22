package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.AssetCategory
import com.example.data.model.FeedConnectionStatus
import com.example.data.model.MarketInstrument
import com.example.data.model.OrderSide
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCard
import com.example.ui.viewmodel.PortfolioSummary
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class TableSortColumn {
    DEFAULT,
    PRICE,
    VOLUME,
    CHANGE
}

@Composable
fun MarketsScreen(
    instruments: List<MarketInstrument>,
    portfolio: PortfolioSummary,
    connectionStatus: FeedConnectionStatus,
    isAdmin: Boolean = false,
    isKycVerified: Boolean = false,
    kycRemainingMillis: Long = 0L,
    onSelectMarket: (String) -> Unit,
    onTradeCoin: (symbol: String, side: OrderSide) -> Unit,
    onOpenOptions: (symbol: String) -> Unit,
    onRefresh: () -> Unit,
    onOpenAddFunds: () -> Unit,
    onOpenPayout: () -> Unit,
    onOpenShareApp: () -> Unit,
    onOpenKyc: () -> Unit = {},
    onOpenWallet: () -> Unit = {},
    onOpenManageUpiQr: () -> Unit = {},
    onEditMobileNumber: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(HomeCategory.FUTURES) }
    var selectedSort by remember { mutableStateOf(HomeSortTab.TOP_GAINERS) }
    var sortColumn by remember { mutableStateOf(TableSortColumn.DEFAULT) }
    var sortDescending by remember { mutableStateOf(true) }
    var showMoversSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val featuredTickers = remember(instruments) {
        val preferred = listOf("BTC/USDT", "ETH/USDT", "XAU/USD", "SOL/USDT", "AAPL/USD", "NVDA/USD")
        val picked = preferred.mapNotNull { sym -> instruments.firstOrNull { it.symbol == sym } }
        if (picked.isNotEmpty()) picked else instruments.take(5)
    }

    val declinersCount = remember(instruments) {
        instruments.count { it.priceChangePct24h < 0.0 }
    }
    val advancersCount = remember(instruments) {
        instruments.count { it.priceChangePct24h >= 0.0 }
    }
    val activeMoversCount = remember(instruments) {
        instruments.count { abs(it.priceChangePct24h) >= 2.0 }.coerceAtLeast(if (instruments.isNotEmpty()) 2 else 0)
    }

    val filteredInstruments = remember(
        instruments,
        searchQuery,
        selectedCategory,
        selectedSort,
        sortColumn,
        sortDescending
    ) {
        val q = searchQuery.trim().lowercase()
        val byCategory = when {
            q.isNotEmpty() -> instruments
            selectedCategory == HomeCategory.FUTURES -> instruments.filter { it.category == AssetCategory.CRYPTO }
            selectedCategory == HomeCategory.COMMODITIES -> instruments.filter { it.category == AssetCategory.COMMODITIES }
            selectedCategory == HomeCategory.US_SHARES -> instruments.filter {
                it.category == AssetCategory.US_SHARES || it.category == AssetCategory.INTL_SHARES
            }
            else -> instruments
        }

        val searched = if (q.isEmpty()) byCategory else {
            byCategory.filter {
                it.symbol.lowercase().contains(q) ||
                    it.name.lowercase().contains(q) ||
                    it.baseAsset.lowercase().contains(q) ||
                    it.category.label.lowercase().contains(q)
            }
        }

        when (sortColumn) {
            TableSortColumn.PRICE -> if (sortDescending) {
                searched.sortedByDescending { it.lastPrice }
            } else {
                searched.sortedBy { it.lastPrice }
            }
            TableSortColumn.VOLUME -> if (sortDescending) {
                searched.sortedByDescending { it.volume24h }
            } else {
                searched.sortedBy { it.volume24h }
            }
            TableSortColumn.CHANGE -> if (sortDescending) {
                searched.sortedByDescending { it.priceChangePct24h }
            } else {
                searched.sortedBy { it.priceChangePct24h }
            }
            TableSortColumn.DEFAULT -> when (selectedSort) {
                HomeSortTab.NEW -> searched
                HomeSortTab.TOP_GAINERS -> searched.sortedByDescending { it.priceChangePct24h }
                HomeSortTab.TOP_VOLUME -> searched.sortedByDescending { it.volume24h }
                HomeSortTab.TOP_OI -> searched.sortedByDescending { it.volume24h * it.lastPrice }
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HomeTopBar(
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                moversCount = activeMoversCount,
                onOpenProfile = onOpenWallet,
                onOpenQr = { if (isAdmin) onOpenManageUpiQr() else onOpenAddFunds() },
                onOpenWallet = onOpenWallet,
                onOpenAlerts = { showMoversSheet = true }
            )
        }

        item {
            OnboardingProgressCard(
                portfolio = portfolio,
                isKycVerified = isKycVerified,
                kycRemainingMillis = kycRemainingMillis,
                onCompleteKyc = onOpenKyc,
                onAddBankUpi = { if (isAdmin) onOpenManageUpiQr() else onEditMobileNumber() },
                onDepositFunds = onOpenAddFunds,
                onStartTrading = {
                    val primarySymbol = instruments.firstOrNull()?.symbol ?: "BTC/USDT"
                    onTradeCoin(primarySymbol, OrderSide.BUY)
                }
            )
        }

        item {
            HomeQuickActionsRow(
                newsBadgeCount = activeMoversCount,
                onNewsClick = { showMoversSheet = true },
                onUsStocksClick = {
                    selectedCategory = HomeCategory.US_SHARES
                    sortColumn = TableSortColumn.DEFAULT
                    coroutineScope.launch { listState.animateScrollToItem(5) }
                },
                onAlgoHubClick = {
                    val defaultSymbol = instruments.firstOrNull { it.category == AssetCategory.CRYPTO }?.symbol ?: "BTC/USDT"
                    onOpenOptions(defaultSymbol)
                },
                onLiveChatClick = { showMoreSheet = true },
                onMoreClick = { showMoreSheet = true }
            )
        }

        item {
            PromoBannerCarousel(
                onOpenFutures = {
                    selectedCategory = HomeCategory.FUTURES
                    coroutineScope.launch { listState.animateScrollToItem(5) }
                },
                onOpenPayout = onOpenPayout,
                onOpenOptions = {
                    val defaultSymbol = instruments.firstOrNull()?.symbol ?: "BTC/USDT"
                    onOpenOptions(defaultSymbol)
                }
            )
        }

        if (featuredTickers.isNotEmpty()) {
            item {
                MiniSparklineTickerRow(
                    instruments = featuredTickers,
                    onSelectMarket = onSelectMarket
                )
            }
        }

        item {
            PriceChangeDistributionBar(
                declinersCount = declinersCount,
                advancersCount = advancersCount
            )
        }

        item {
            CategorySelectorStrip(
                selectedCategory = selectedCategory,
                onSelectCategory = { cat ->
                    selectedCategory = cat
                    sortColumn = TableSortColumn.DEFAULT
                },
                onOpenOptionSymbol = { symbol ->
                    val resolved = instruments.firstOrNull { it.symbol == symbol }?.symbol
                        ?: instruments.firstOrNull()?.symbol
                        ?: symbol
                    onOpenOptions(resolved)
                }
            )
        }

        item {
            HomeSortChipsRow(
                selectedSort = selectedSort,
                onSelectSort = { tab ->
                    selectedSort = tab
                    sortColumn = TableSortColumn.DEFAULT
                }
            )
        }

        item {
            ContractTableHeader(
                onSortByPrice = {
                    sortDescending = if (sortColumn == TableSortColumn.PRICE) !sortDescending else true
                    sortColumn = TableSortColumn.PRICE
                },
                onSortByVolume = {
                    sortDescending = if (sortColumn == TableSortColumn.VOLUME) !sortDescending else true
                    sortColumn = TableSortColumn.VOLUME
                },
                onSortByChange = {
                    sortDescending = if (sortColumn == TableSortColumn.CHANGE) !sortDescending else true
                    sortColumn = TableSortColumn.CHANGE
                }
            )
        }

        if (filteredInstruments.isEmpty()) {
            item {
                Surface(
                    color = TerminalCard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TerminalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No matching contracts found. Try another search or switch category.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(filteredInstruments, key = { it.symbol }) { instrument ->
                ContractTableRow(
                    instrument = instrument,
                    onClick = { onSelectMarket(instrument.symbol) }
                )
            }
        }
    }

    if (showMoversSheet) {
        MarketMoversSheet(
            instruments = instruments,
            connectionStatus = connectionStatus,
            onSelectMarket = onSelectMarket,
            onDismiss = { showMoversSheet = false }
        )
    }

    if (showMoreSheet) {
        HomeMoreSheet(
            isAdmin = isAdmin,
            isKycVerified = isKycVerified,
            supportContact = portfolio.kycPhone?.takeIf { it.isNotBlank() } ?: portfolio.kycEmail,
            onOpenAddFunds = onOpenAddFunds,
            onOpenPayout = onOpenPayout,
            onOpenKyc = onOpenKyc,
            onEditContact = onEditMobileNumber,
            onRefresh = onRefresh,
            onOpenShareApp = onOpenShareApp,
            onDismiss = { showMoreSheet = false }
        )
    }
}
