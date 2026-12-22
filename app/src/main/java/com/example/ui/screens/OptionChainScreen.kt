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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AssetCategory
import com.example.data.model.MarketInstrument
import com.example.data.model.OptionContract
import com.example.data.model.OptionExpiry
import com.example.data.model.OptionExpiryCalendar
import com.example.data.model.OptionPricingEngine
import com.example.data.model.OptionStrikeRow
import com.example.data.model.OptionType
import com.example.data.model.OrderSide
import com.example.ui.components.AnimatedPriceText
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
import com.example.ui.theme.IconMuted
import com.example.ui.theme.IconSecondary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoPriceStyle
import com.example.ui.theme.OnDeltaCrimson
import com.example.ui.theme.OnDeltaMint
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCard
import com.example.ui.theme.TerminalElevated
import com.example.ui.theme.TerminalSurface
import java.util.Locale
import kotlin.math.max

@Composable
fun OptionChainScreen(
    instruments: List<MarketInstrument>,
    activeInstrument: MarketInstrument,
    availableBalance: Double,
    isBusy: Boolean,
    onSelectUnderlying: (String) -> Unit,
    onExecuteOptionOrder: (contract: OptionContract, side: OrderSide, marginUsd: Double, leverage: Int) -> Unit,
    onOpenAddFunds: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AssetCategory?>(null) }
    val presetExpiries = remember { OptionExpiryCalendar.buildPresetExpiries() }
    var customExpiry by remember { mutableStateOf<OptionExpiry?>(null) }
    var selectedExpiry by remember(presetExpiries) { mutableStateOf(presetExpiries.first()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var activeOrderTarget by remember { mutableStateOf<Pair<OptionContract, OrderSide>?>(null) }

    val availableExpiries = remember(presetExpiries, customExpiry) {
        val c = customExpiry
        if (c != null && presetExpiries.none { it.dateCode == c.dateCode }) {
            listOf(c) + presetExpiries
        } else {
            presetExpiries
        }
    }

    val filteredUnderlyings = remember(instruments, searchQuery, selectedCategory) {
        val catFiltered = if (selectedCategory == null) instruments else {
            instruments.filter { it.category == selectedCategory }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty() || q.all { it.isDigit() || it == '.' }) {
            catFiltered
        } else {
            catFiltered.filter {
                it.name.lowercase().contains(q) ||
                    it.symbol.lowercase().contains(q) ||
                    it.baseAsset.lowercase().contains(q) ||
                    it.category.label.lowercase().contains(q)
            }
        }
    }

    val allStrikeRows = remember(activeInstrument.symbol, activeInstrument.lastPrice, selectedExpiry) {
        OptionPricingEngine.generateOptionChain(activeInstrument, selectedExpiry)
    }

    val displayedStrikeRows = remember(allStrikeRows, searchQuery) {
        val q = searchQuery.trim()
        if (q.isNotEmpty() && q.any { it.isDigit() }) {
            allStrikeRows.filter {
                OptionPricingEngine.formatStrike(it.strikePrice).contains(q)
            }.ifEmpty { allStrikeRows }
        } else {
            allStrikeRows
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TableChart,
                        contentDescription = "Option Chain",
                        tint = DeltaMint,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "OPTION CHAIN (CE / PE)",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Buy & Sell Calls / Puts on Crypto, Shares & Gold",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }

                Surface(
                    color = TerminalCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TerminalBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(activeInstrument.baseAsset, style = MaterialTheme.typography.labelSmall, color = DeltaMint)
                        AnimatedPriceText(
                            price = activeInstrument.lastPrice,
                            previousPrice = activeInstrument.previousPrice,
                            fontSizeSp = 13,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Search Option (Search Underlying or Strike)
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search BTC, ETH, Apple, Gold, Silver or Strike...", color = InkMuted) },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "Search Options", tint = IconMuted)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = IconSecondary)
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
                    .testTag("option_chain_search_input")
            )
        }

        // Category Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    val selected = selectedCategory == null
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${instruments.size})") },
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
                items(AssetCategory.entries) { cat ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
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
            }
        }

        // Underlying Asset Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredUnderlyings, key = { "opt_u_${it.symbol}" }) { inst ->
                    val selected = inst.symbol == activeInstrument.symbol
                    Surface(
                        color = if (selected) DeltaOrangeContainer else TerminalCard,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) DeltaOrange else TerminalBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectUnderlying(inst.symbol) }
                            .testTag("opt_underlying_${inst.baseAsset.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TickerBadge(baseAsset = inst.baseAsset, size = 22.dp)
                            Column {
                                Text(
                                    text = "${inst.name} (${inst.baseAsset})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) DeltaOrange else InkPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (inst.lastPrice > 0.0) "$${Formatters.formatPrice(inst.lastPrice)}" else "Live...",
                                    style = MonoPriceStyle.copy(fontSize = 10.sp),
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Expiry Date Header + 5-Day & Weekly/Monthly Date Selector + Change Date Picker
        item {
            Surface(
                color = TerminalCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TerminalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "EXPIRY DATE (5-DAY + WEEKLY / CUSTOM)",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                            Text(
                                text = "${selectedExpiry.fullDate} • ${selectedExpiry.dteLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = DeltaMint,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            color = DeltaOrangeContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, DeltaOrange.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showDatePicker = true }
                                .testTag("change_expiry_date_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Change Expiry Date",
                                    tint = DeltaMint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Change Date",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DeltaOrange,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableExpiries, key = { "exp_${it.dateCode}_${it.isCustom}" }) { expiry ->
                            val selected = selectedExpiry.dateCode == expiry.dateCode
                            Surface(
                                color = if (selected) DeltaOrangeContainer else TerminalElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) DeltaOrange else TerminalBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedExpiry = expiry }
                                    .testTag("expiry_chip_${expiry.dateCode}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = expiry.displayDate,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) DeltaOrange else InkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (expiry.isCustom) "Custom • ${expiry.dteLabel}" else expiry.chipSubtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = if (selected) DeltaOrange.copy(alpha = 0.9f) else InkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Option Chain Column Headers
        item {
            Surface(
                color = TerminalElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CALLS (CE) • BUY / SELL",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeltaMint,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1.35f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "STRIKE",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeltaAmber,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(0.75f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "PUTS (PE) • BUY / SELL",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeltaCrimson,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1.35f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (displayedStrikeRows.isEmpty()) {
            item {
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(color = DeltaMint, modifier = Modifier.size(28.dp))
                        Text(
                            text = "Loading live ${activeInstrument.name} spot price for Option Chain...",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(displayedStrikeRows, key = { "${activeInstrument.symbol}_${selectedExpiry.dateCode}_${it.strikePrice}" }) { row ->
                OptionChainStrikeCard(
                    row = row,
                    onBuyCall = { activeOrderTarget = row.call to OrderSide.BUY },
                    onSellCall = { activeOrderTarget = row.call to OrderSide.SELL },
                    onBuyPut = { activeOrderTarget = row.put to OrderSide.BUY },
                    onSellPut = { activeOrderTarget = row.put to OrderSide.SELL }
                )
            }
        }
    }

    if (showDatePicker) {
        OptionExpiryDatePickerDialog(
            initialSelectedMillis = selectedExpiry.epochDayMillis,
            onDismiss = { showDatePicker = false },
            onConfirmDate = { picked ->
                val matchingPreset = presetExpiries.firstOrNull { it.dateCode == picked.dateCode }
                if (matchingPreset != null) {
                    selectedExpiry = matchingPreset
                } else {
                    customExpiry = picked
                    selectedExpiry = picked
                }
                showDatePicker = false
            }
        )
    }

    val orderPair = activeOrderTarget
    if (orderPair != null) {
        OptionOrderSheet(
            contract = orderPair.first,
            initialSide = orderPair.second,
            availableBalance = availableBalance,
            isBusy = isBusy,
            onDismiss = { activeOrderTarget = null },
            onOpenAddFunds = onOpenAddFunds,
            onConfirmOrder = { contract, side, marginUsd, leverage ->
                onExecuteOptionOrder(contract, side, marginUsd, leverage)
                activeOrderTarget = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptionExpiryDatePickerDialog(
    initialSelectedMillis: Long,
    onDismiss: () -> Unit,
    onConfirmDate: (OptionExpiry) -> Unit
) {
    val todayUtc = remember { OptionExpiryCalendar.todayUtcMidnightMillis() }
    val maxUtc = remember(todayUtc) { todayUtc + 365L * 86_400_000L }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialSelectedMillis.coerceAtLeast(todayUtc),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcTimeMillis in todayUtc..maxUtc
            }
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis ?: todayUtc
                    onConfirmDate(OptionExpiryCalendar.fromUtcPickerMillis(millis))
                },
                modifier = Modifier.testTag("confirm_expiry_date_button")
            ) {
                Text("Select Date", color = DeltaOrange, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkSecondary)
            }
        },
        colors = DatePickerDefaults.colors(containerColor = TerminalSurface)
    ) {
        DatePicker(
            state = datePickerState,
            colors = DatePickerDefaults.colors(
                containerColor = TerminalSurface,
                titleContentColor = InkSecondary,
                headlineContentColor = DeltaOrange,
                weekdayContentColor = InkMuted,
                subheadContentColor = InkSecondary,
                navigationContentColor = InkPrimary,
                yearContentColor = InkPrimary,
                currentYearContentColor = DeltaOrange,
                selectedYearContentColor = OnDeltaOrange,
                selectedYearContainerColor = DeltaOrange,
                dayContentColor = InkPrimary,
                disabledDayContentColor = InkMuted.copy(alpha = 0.35f),
                selectedDayContentColor = OnDeltaOrange,
                selectedDayContainerColor = DeltaOrange,
                todayContentColor = DeltaOrange,
                todayDateBorderColor = DeltaOrange
            )
        )
    }
}

@Composable
private fun OptionChainStrikeCard(
    row: OptionStrikeRow,
    onBuyCall: () -> Unit,
    onSellCall: () -> Unit,
    onBuyPut: () -> Unit,
    onSellPut: () -> Unit
) {
    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (row.isAtm) 1.5.dp else 1.dp,
            color = if (row.isAtm) DeltaAmber.copy(alpha = 0.7f) else TerminalBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // CALL Side
            OptionSideCell(
                contract = row.call,
                isCall = true,
                modifier = Modifier.weight(1.35f),
                onBuyClick = onBuyCall,
                onSellClick = onSellCall
            )

            // Center Strike
            Column(
                modifier = Modifier
                    .weight(0.75f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (row.isAtm) DeltaAmberContainer else TerminalElevated)
                    .padding(vertical = 8.dp, horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (row.isAtm) {
                    Text(
                        text = "ATM",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = DeltaAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "$${OptionPricingEngine.formatStrike(row.strikePrice)}",
                    style = MonoPriceStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = if (row.isAtm) DeltaAmber else InkPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${row.call.expiry.displayDate} • ${row.call.expiry.dteLabel}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )
            }

            // PUT Side
            OptionSideCell(
                contract = row.put,
                isCall = false,
                modifier = Modifier.weight(1.35f),
                onBuyClick = onBuyPut,
                onSellClick = onSellPut
            )
        }
    }
}

@Composable
private fun OptionSideCell(
    contract: OptionContract,
    isCall: Boolean,
    modifier: Modifier = Modifier,
    onBuyClick: () -> Unit,
    onSellClick: () -> Unit
) {
    val bgTint = when {
        contract.isItm && isCall -> DeltaMintContainer.copy(alpha = 0.25f)
        contract.isItm && !isCall -> DeltaCrimsonContainer.copy(alpha = 0.22f)
        else -> TerminalElevated.copy(alpha = 0.45f)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgTint)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$${Formatters.formatPrice(contract.markPrice)}",
                style = MonoPriceStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = InkPrimary
            )
            Text(
                text = "Δ${String.format(Locale.US, "%.2f", contract.delta)}",
                style = MonoPriceStyle.copy(fontSize = 10.sp),
                color = InkMuted
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(DeltaMintContainer)
                    .border(1.dp, DeltaMint.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onBuyClick)
                    .testTag("opt_buy_${contract.contractSymbol}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Buy",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeltaMint,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(DeltaCrimsonContainer)
                    .border(1.dp, DeltaCrimson.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onSellClick)
                    .testTag("opt_sell_${contract.contractSymbol}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Sell",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeltaCrimson,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptionOrderSheet(
    contract: OptionContract,
    initialSide: OrderSide,
    availableBalance: Double,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpenAddFunds: () -> Unit,
    onConfirmOrder: (OptionContract, OrderSide, Double, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var orderSide by remember(contract.contractSymbol, initialSide) { mutableStateOf(initialSide) }
    var marginInput by remember { mutableStateOf("50") }
    var leverage by remember { mutableIntStateOf(5) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val execPrice = if (orderSide == OrderSide.BUY) contract.askPrice else contract.bidPrice
    val margin = marginInput.toDoubleOrNull() ?: 0.0
    val notional = margin * leverage
    val estContracts = if (execPrice > 0.0) notional / execPrice else 0.0
    val estFee = notional * 0.0005

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TerminalSurface,
        contentColor = InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${contract.underlyingName} ${contract.optionType.fullName} Option",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeltaMint
                    )
                    Text(
                        text = contract.contractSymbol,
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = TerminalCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TerminalBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("Mark Premium", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        Text(
                            text = "$${Formatters.formatPrice(contract.markPrice)}",
                            style = MonoPriceStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                            color = DeltaMint
                        )
                    }
                }
            }

            // Contract Greeks & Pricing Summary
            Surface(
                color = TerminalCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TerminalBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Strike", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        Text("$${OptionPricingEngine.formatStrike(contract.strikePrice)}", style = MonoPriceStyle.copy(fontSize = 13.sp), color = InkPrimary)
                    }
                    Column {
                        Text("Expiry", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        Text("${contract.expiry.displayDate} (${contract.expiry.dteLabel})", style = MonoPriceStyle.copy(fontSize = 13.sp), color = DeltaMint)
                    }
                    Column {
                        Text("Delta", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        Text(String.format(Locale.US, "%.2f", contract.delta), style = MonoPriceStyle.copy(fontSize = 13.sp), color = InkPrimary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("IV", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        Text("${String.format(Locale.US, "%.1f", contract.ivPercent)}%", style = MonoPriceStyle.copy(fontSize = 13.sp), color = DeltaAmber)
                    }
                }
            }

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
                        .height(46.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (isBuy) DeltaMint else Color.Transparent)
                        .clickable { orderSide = OrderSide.BUY }
                        .testTag("option_side_buy"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "BUY ${contract.optionType.name}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isBuy) OnDeltaMint else InkSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (!isBuy) DeltaCrimson else Color.Transparent)
                        .clickable { orderSide = OrderSide.SELL }
                        .testTag("option_side_sell"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "SELL ${contract.optionType.name}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (!isBuy) OnDeltaCrimson else InkSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Available: ${Formatters.formatUsd(availableBalance)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                TextButton(onClick = onOpenAddFunds) {
                    Text("+ Add Funds", color = DeltaOrange, fontWeight = FontWeight.SemiBold)
                }
            }

            OutlinedTextField(
                value = marginInput,
                onValueChange = { marginInput = it; errorMsg = null },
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
                    .testTag("option_margin_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1, 2, 5, 10).forEach { lev ->
                    val selected = leverage == lev
                    Surface(
                        color = if (selected) DeltaOrangeContainer else TerminalElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (selected) DeltaOrange else TerminalBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { leverage = lev }
                    ) {
                        Text(
                            text = "${lev}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) DeltaOrange else InkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TerminalElevated.copy(alpha = 0.7f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Exec Premium (${if (orderSide == OrderSide.BUY) "Ask" else "Bid"})", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    Text("$${Formatters.formatPrice(execPrice)}", style = MonoPriceStyle.copy(fontSize = 12.sp), color = InkPrimary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Est. Option Contracts", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    Text(Formatters.formatQty(estContracts), style = MonoPriceStyle.copy(fontSize = 12.sp), color = InkPrimary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Trading Fee (0.05%)", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    Text(Formatters.formatUsd(estFee), style = MonoPriceStyle.copy(fontSize = 12.sp), color = InkPrimary)
                }
            }

            if (errorMsg != null) {
                Text(errorMsg ?: "", color = DeltaCrimson, style = MaterialTheme.typography.bodySmall)
            }

            val btnColor = if (orderSide == OrderSide.BUY) DeltaMint else DeltaCrimson
            val btnTextColor = if (orderSide == OrderSide.BUY) OnDeltaMint else OnDeltaCrimson
            Button(
                onClick = {
                    val m = marginInput.toDoubleOrNull() ?: 0.0
                    when {
                        m < 5.0 -> errorMsg = "Minimum option margin is $5.00"
                        availableBalance < m + (m * leverage * 0.0005) -> errorMsg = "Insufficient available margin. Tap Add Funds."
                        else -> onConfirmOrder(contract, orderSide, m, leverage)
                    }
                },
                enabled = !isBusy && execPrice > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = btnColor, contentColor = btnTextColor),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_option_order_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = btnTextColor, strokeWidth = 2.dp)
                } else {
                    val sideWord = if (orderSide == OrderSide.BUY) "BUY" else "SELL"
                    Text("$sideWord ${contract.contractSymbol}", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
