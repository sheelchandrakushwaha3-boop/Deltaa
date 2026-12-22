package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MarketInstrument
import com.example.data.model.OptionPricingEngine
import com.example.data.model.OrderSide
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.Position
import com.example.data.model.PositionSide
import com.example.data.model.PositionStatus
import com.example.data.model.TradeOrder
import com.example.data.model.UserWallet
import com.example.ui.components.Formatters
import com.example.ui.components.buildUpiPaymentUri
import com.example.ui.components.decodeBase64QrBitmap
import com.example.ui.components.encodeBitmapToBase64
import com.example.ui.components.generateUpiQrBitmap
import com.example.ui.theme.DeltaAmber
import com.example.ui.theme.DeltaAmberContainer
import com.example.ui.theme.DeltaCrimson
import com.example.ui.theme.DeltaCrimsonContainer
import com.example.ui.theme.DeltaMint
import com.example.ui.theme.DeltaMintContainer
import com.example.ui.theme.DeltaOrange
import com.example.ui.theme.DeltaOrangeContainer
import com.example.ui.theme.OnDeltaOrange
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
import kotlin.math.abs

private enum class AdminClientTab(val label: String) {
    FUNDS("Funds (+/-)"),
    TRADE("Trade ID"),
    PROFILE("Profile & UPI")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminManageClientSheet(
    client: UserWallet,
    instruments: List<MarketInstrument>,
    clientPositions: List<Position>,
    clientOrders: List<TradeOrder>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onAdjustFunds: (amount: Double, isDebit: Boolean, note: String) -> Unit,
    onPlaceTrade: (
        instrument: MarketInstrument,
        side: OrderSide,
        orderType: OrderType,
        marginUsd: Double,
        leverage: Int,
        limitPrice: Double?
    ) -> Unit,
    onClosePosition: (Position) -> Unit,
    onCancelOrder: (TradeOrder) -> Unit,
    onSaveProfile: (
        displayName: String,
        phone: String?,
        email: String?,
        kycStatus: String,
        accountStatus: String,
        upiId: String?,
        upiPayeeName: String?,
        clearUpi: Boolean,
        qrImageBase64: String?,
        clearQr: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableStateOf(AdminClientTab.FUNDS) }

    val isSuspended = client.accountStatus == "SUSPENDED"
    val openPositions = remember(clientPositions) {
        clientPositions.filter { it.status == PositionStatus.OPEN.name }
    }
    val openOrders = remember(clientOrders) {
        clientOrders.filter { it.status == OrderStatus.OPEN.name }
    }
    val priceMap = remember(instruments) { instruments.associateBy({ it.symbol }, { it.lastPrice }) }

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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Client Summary Header
            Surface(
                color = TerminalCard,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = client.displayName.ifBlank { "Deltaa Client" },
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = listOfNotNull(
                                    client.kycPhone?.takeIf { it.isNotBlank() },
                                    client.kycEmail?.takeIf { it.isNotBlank() }
                                ).joinToString(" • ").ifBlank { client.userId },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Surface(
                            color = if (isSuspended) DeltaCrimsonContainer else DeltaMintContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isSuspended) "SUSPENDED" else "ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSuspended) DeltaCrimson else DeltaMint,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Balance: ${Formatters.formatUsd(client.cashBalance)}",
                            style = MonoPriceStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                            color = DeltaMint
                        )
                        Text(
                            text = "KYC: ${client.kycStatus ?: "PENDING"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (client.kycStatus == "VERIFIED") DeltaMint else DeltaAmber
                        )
                    }
                }
            }

            // Tab Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminClientTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    Surface(
                        color = if (selected) DeltaOrangeContainer else TerminalCard,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) DeltaOrange else TerminalBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTab = tab }
                            .testTag("admin_client_tab_${tab.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) DeltaOrange else InkSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            when (selectedTab) {
                AdminClientTab.FUNDS -> AdminClientFundsTab(
                    client = client,
                    isBusy = isBusy,
                    onAdjustFunds = onAdjustFunds
                )

                AdminClientTab.TRADE -> AdminClientTradeTab(
                    client = client,
                    instruments = instruments,
                    openPositions = openPositions,
                    openOrders = openOrders,
                    priceMap = priceMap,
                    isBusy = isBusy,
                    onPlaceTrade = onPlaceTrade,
                    onClosePosition = onClosePosition,
                    onCancelOrder = onCancelOrder
                )

                AdminClientTab.PROFILE -> AdminClientProfileTab(
                    client = client,
                    isBusy = isBusy,
                    onSaveProfile = onSaveProfile
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun AdminClientFundsTab(
    client: UserWallet,
    isBusy: Boolean,
    onAdjustFunds: (Double, Boolean, String) -> Unit
) {
    var isDebit by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("1000") }
    var noteText by remember(isDebit) {
        mutableStateOf(if (isDebit) "Admin Balance Adjustment" else "Admin Wallet Credit")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = if (!isDebit) DeltaOrangeContainer else TerminalCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (!isDebit) DeltaOrange else TerminalBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { isDebit = false; errorMsg = null }
                    .testTag("admin_funds_mode_add")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "+ Add Funds",
                        color = if (!isDebit) DeltaOrange else InkSecondary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Surface(
                color = if (isDebit) DeltaCrimsonContainer else TerminalCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isDebit) DeltaCrimson else TerminalBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { isDebit = true; errorMsg = null }
                    .testTag("admin_funds_mode_reduce")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "- Reduce Balance",
                        color = if (isDebit) DeltaCrimson else InkSecondary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it; errorMsg = null },
            label = {
                Text(
                    if (isDebit) "Reduce / Debit Amount (USDT)" else "Add / Credit Amount (USDT)",
                    color = InkSecondary
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (isDebit) DeltaCrimson else DeltaMint,
                unfocusedBorderColor = TerminalBorder,
                focusedTextColor = InkPrimary,
                unfocusedTextColor = InkPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_client_amount_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("100", "500", "1000", "5000").forEach { preset ->
                Surface(
                    color = TerminalElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, TerminalBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { amountText = preset; errorMsg = null }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isDebit) "-$$preset" else "+$$preset",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isDebit) DeltaCrimson else DeltaOrange,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text("Note / Reason", color = InkSecondary) },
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
                .testTag("admin_client_note_input")
        )

        if (errorMsg != null) {
            Text(errorMsg.orEmpty(), color = DeltaCrimson, style = MaterialTheme.typography.bodySmall)
        }

        Button(
            onClick = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                if (amt < 1.0) {
                    errorMsg = "Enter a valid amount ($1.00 minimum)"
                } else if (isDebit && amt > client.cashBalance + 1e-6) {
                    errorMsg = "Client balance (${Formatters.formatUsd(client.cashBalance)}) is less than deduction amount"
                } else {
                    onAdjustFunds(
                        amt,
                        isDebit,
                        noteText.trim().ifBlank {
                            if (isDebit) "Admin Balance Reduction" else "Admin Wallet Credit"
                        }
                    )
                }
            },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isDebit) DeltaCrimson else DeltaOrange,
                contentColor = if (isDebit) OnDeltaCrimson else OnDeltaOrange
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("admin_client_adjust_funds_button")
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = if (isDebit) OnDeltaCrimson else OnDeltaOrange,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isDebit) "Reduce Client Balance" else "Add Funds to Client Wallet",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AdminClientTradeTab(
    client: UserWallet,
    instruments: List<MarketInstrument>,
    openPositions: List<Position>,
    openOrders: List<TradeOrder>,
    priceMap: Map<String, Double>,
    isBusy: Boolean,
    onPlaceTrade: (MarketInstrument, OrderSide, OrderType, Double, Int, Double?) -> Unit,
    onClosePosition: (Position) -> Unit,
    onCancelOrder: (TradeOrder) -> Unit
) {
    var selectedSymbol by remember { mutableStateOf(instruments.firstOrNull()?.symbol ?: "BTC/USDT") }
    val activeInstrument = remember(instruments, selectedSymbol) {
        instruments.firstOrNull { it.symbol == selectedSymbol } ?: instruments.firstOrNull()
    }
    var side by remember { mutableStateOf(OrderSide.BUY) }
    var orderType by remember { mutableStateOf(OrderType.MARKET) }
    var leverage by remember { mutableIntStateOf(10) }
    var marginInput by remember { mutableStateOf("50") }
    var limitPriceInput by remember(selectedSymbol) {
        mutableStateOf(
            activeInstrument?.lastPrice?.takeIf { it > 0.0 }
                ?.let { Formatters.formatPrice(it).replace(",", "") } ?: ""
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "SELECT PAIR (CLIENT BAL: ${Formatters.formatUsd(client.cashBalance)})",
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            instruments.forEach { inst ->
                val selected = inst.symbol == activeInstrument?.symbol
                Surface(
                    color = if (selected) DeltaOrangeContainer else TerminalCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selected) DeltaOrange else TerminalBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedSymbol = inst.symbol; errorMsg = null }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = inst.baseAsset,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) DeltaOrange else InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$${Formatters.formatPrice(inst.lastPrice)}",
                            style = MonoPriceStyle.copy(fontSize = 11.sp),
                            color = InkSecondary
                        )
                    }
                }
            }
        }

        // BUY vs SELL
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = if (side == OrderSide.BUY) DeltaMint else TerminalCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (side == OrderSide.BUY) DeltaMint else TerminalBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { side = OrderSide.BUY; errorMsg = null }
                    .testTag("admin_trade_buy_toggle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "BUY / LONG",
                        color = if (side == OrderSide.BUY) OnDeltaMint else InkSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Surface(
                color = if (side == OrderSide.SELL) DeltaCrimson else TerminalCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (side == OrderSide.SELL) DeltaCrimson else TerminalBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { side = OrderSide.SELL; errorMsg = null }
                    .testTag("admin_trade_sell_toggle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "SELL / SHORT",
                        color = if (side == OrderSide.SELL) OnDeltaCrimson else InkSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Order Type + Leverage
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OrderType.entries.forEach { ot ->
                val sel = orderType == ot
                Surface(
                    color = if (sel) DeltaOrangeContainer else TerminalCard,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (sel) DeltaOrange else TerminalBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { orderType = ot; errorMsg = null }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = ot.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) DeltaOrange else InkSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(1, 5, 10, 20, 50).forEach { lev ->
                val sel = leverage == lev
                Surface(
                    color = if (sel) DeltaOrangeContainer else TerminalCard,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (sel) DeltaOrange else TerminalBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { leverage = lev }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${lev}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) DeltaOrange else InkSecondary,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = marginInput,
            onValueChange = { marginInput = it; errorMsg = null },
            label = { Text("Margin Amount (USDT, min $5)", color = InkSecondary) },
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
                .testTag("admin_client_trade_margin_input")
        )

        if (orderType == OrderType.LIMIT) {
            OutlinedTextField(
                value = limitPriceInput,
                onValueChange = { limitPriceInput = it; errorMsg = null },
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
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (errorMsg != null) {
            Text(errorMsg.orEmpty(), color = DeltaCrimson, style = MaterialTheme.typography.bodySmall)
        }

        Button(
            onClick = {
                val inst = activeInstrument
                val margin = marginInput.toDoubleOrNull() ?: 0.0
                val limitP = if (orderType == OrderType.LIMIT) limitPriceInput.toDoubleOrNull() else null
                when {
                    inst == null -> errorMsg = "Market data loading..."
                    margin < 5.0 -> errorMsg = "Minimum margin is $5.00"
                    margin * 1.001 > client.cashBalance -> {
                        errorMsg = "Client balance (${Formatters.formatUsd(client.cashBalance)}) insufficient for $$margin margin"
                    }
                    orderType == OrderType.LIMIT && (limitP == null || limitP <= 0.0) -> {
                        errorMsg = "Enter a valid Limit Price"
                    }
                    else -> {
                        onPlaceTrade(inst, side, orderType, margin, leverage, limitP)
                    }
                }
            },
            enabled = !isBusy && activeInstrument != null,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (side == OrderSide.BUY) DeltaMint else DeltaCrimson,
                contentColor = if (side == OrderSide.BUY) OnDeltaMint else OnDeltaCrimson
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("admin_client_place_trade_button")
        ) {
            Icon(Icons.Default.CandlestickChart, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Place ${side.name} ${activeInstrument?.baseAsset.orEmpty()} on Client ID",
                fontWeight = FontWeight.Bold
            )
        }

        if (openPositions.isNotEmpty()) {
            Text(
                text = "CLIENT OPEN POSITIONS (${openPositions.size})",
                style = MaterialTheme.typography.labelSmall,
                color = DeltaMint
            )
            openPositions.forEach { pos ->
                val mark = priceMap[pos.symbol]?.takeIf { it > 0.0 }
                    ?: OptionPricingEngine.markPriceForSymbol(pos.symbol, instruments)
                    ?: pos.entryPrice
                val pnl = pos.unrealizedPnl(mark)
                val pnlColor = if (pnl >= 0) DeltaMint else DeltaCrimson
                Surface(
                    color = TerminalCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${pos.side} ${pos.symbol} (${pos.leverage}x)",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (pos.side == PositionSide.LONG.name) DeltaMint else DeltaCrimson,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Margin ${Formatters.formatUsd(pos.marginUsed)} • Entry $${Formatters.formatPrice(pos.entryPrice)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                            Text(
                                text = "PnL: ${if (pnl >= 0) "+" else "-"}$${String.format("%.2f", abs(pnl))}",
                                style = MonoPriceStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = pnlColor
                            )
                        }
                        OutlinedButton(
                            onClick = { onClosePosition(pos) },
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, DeltaCrimson.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaCrimson),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("admin_close_client_pos_${pos.id}")
                        ) {
                            Text("Close", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (openOrders.isNotEmpty()) {
            Text(
                text = "CLIENT OPEN LIMIT ORDERS (${openOrders.size})",
                style = MaterialTheme.typography.labelSmall,
                color = DeltaAmber
            )
            openOrders.forEach { ord ->
                Surface(
                    color = TerminalCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${ord.side} ${ord.symbol} @ $${Formatters.formatPrice(ord.price)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary
                            )
                            Text(
                                text = "Qty ${Formatters.formatQty(ord.quantity)} • ${ord.leverage}x",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = { onCancelOrder(ord) },
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, DeltaAmber.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaAmber),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminClientProfileTab(
    client: UserWallet,
    isBusy: Boolean,
    onSaveProfile: (String, String?, String?, String, String, String?, String?, Boolean, String?, Boolean) -> Unit
) {
    val context = LocalContext.current
    var nameInput by remember(client.userId, client.displayName) { mutableStateOf(client.displayName) }
    var phoneInput by remember(client.userId, client.kycPhone) { mutableStateOf(client.kycPhone.orEmpty()) }
    var emailInput by remember(client.userId, client.kycEmail) { mutableStateOf(client.kycEmail.orEmpty()) }
    var kycStatus by remember(client.userId, client.kycStatus) {
        mutableStateOf(client.kycStatus?.takeIf { it in listOf("PENDING", "SUBMITTED", "VERIFIED") } ?: "PENDING")
    }
    var accountStatus by remember(client.userId, client.accountStatus) {
        mutableStateOf(if (client.accountStatus == "SUSPENDED") "SUSPENDED" else "ACTIVE")
    }
    var upiInput by remember(client.userId, client.upiId) { mutableStateOf(client.upiId.orEmpty()) }
    var payeeInput by remember(client.userId, client.upiPayeeName) { mutableStateOf(client.upiPayeeName.orEmpty()) }
    var clearUpi by remember(client.userId, client.upiId) { mutableStateOf(false) }
    var qrBase64State by remember(client.userId, client.qrImageBase64) { mutableStateOf(client.qrImageBase64.orEmpty()) }
    var clearQr by remember(client.userId, client.qrImageBase64) { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val customQrBitmap = remember(qrBase64State, clearQr) {
        if (clearQr) null else decodeBase64QrBitmap(qrBase64State)
    }
    val generatedQrBitmap = remember(upiInput, payeeInput, clearUpi) {
        val clean = upiInput.trim()
        if (!clearUpi && clean.contains("@") && clean.length >= 3) {
            generateUpiQrBitmap(buildUpiPaymentUri(clean, payeeInput.trim().ifBlank { "Deltaa Exchange" }))
        } else null
    }
    val previewBitmap = customQrBitmap ?: generatedQrBitmap

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                val bmp = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                bmp?.let { encodeBitmapToBase64(it) }
            } catch (_: Exception) {
                null
            }
            if (encoded != null && encoded.length >= 20) {
                qrBase64State = encoded
                clearQr = false
                errorMsg = null
            } else {
                errorMsg = "Could not load selected QR image"
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it; errorMsg = null },
            label = { Text("Client Name", color = InkSecondary) },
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
                .testTag("admin_client_name_input")
        )

        OutlinedTextField(
            value = phoneInput,
            onValueChange = { phoneInput = it; errorMsg = null },
            label = { Text("Mobile Number", color = InkSecondary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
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

        OutlinedTextField(
            value = emailInput,
            onValueChange = { emailInput = it; errorMsg = null },
            label = { Text("Mail ID", color = InkSecondary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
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

        Text("ACCOUNT ACCESS STATUS", style = MaterialTheme.typography.labelSmall, color = InkMuted)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = if (accountStatus == "ACTIVE") DeltaOrangeContainer else TerminalCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (accountStatus == "ACTIVE") DeltaOrange else TerminalBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { accountStatus = "ACTIVE" }
                    .testTag("admin_client_status_active")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = DeltaMint, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ACTIVE", color = if (accountStatus == "ACTIVE") DeltaOrange else InkSecondary, fontWeight = FontWeight.Bold)
                }
            }
            Surface(
                color = if (accountStatus == "SUSPENDED") DeltaCrimsonContainer else TerminalCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (accountStatus == "SUSPENDED") DeltaCrimson else TerminalBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { accountStatus = "SUSPENDED" }
                    .testTag("admin_client_status_suspended")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Block, contentDescription = null, tint = DeltaCrimson, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SUSPENDED", color = if (accountStatus == "SUSPENDED") DeltaCrimson else InkSecondary, fontWeight = FontWeight.Bold)
                }
            }
        }

        Text("KYC STATUS", style = MaterialTheme.typography.labelSmall, color = InkMuted)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("PENDING", "SUBMITTED", "VERIFIED").forEach { st ->
                val sel = kycStatus == st
                Surface(
                    color = if (sel) DeltaOrangeContainer else TerminalCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (sel) DeltaOrange else TerminalBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { kycStatus = st }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = st,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sel) DeltaOrange else InkSecondary,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Text("CLIENT UPI ID & QR CONTROLS", style = MaterialTheme.typography.labelSmall, color = InkMuted)

        OutlinedTextField(
            value = upiInput,
            onValueChange = { upiInput = it; clearUpi = false; errorMsg = null },
            label = { Text("Client UPI ID (Optional)", color = InkSecondary) },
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
                .testTag("admin_client_upi_input")
        )

        OutlinedTextField(
            value = payeeInput,
            onValueChange = { payeeInput = it; clearUpi = false; errorMsg = null },
            label = { Text("Client UPI Payee Name (Optional)", color = InkSecondary) },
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

        if (!client.upiId.isNullOrBlank() || upiInput.isNotBlank()) {
            OutlinedButton(
                onClick = {
                    upiInput = ""
                    payeeInput = ""
                    clearUpi = true
                    errorMsg = null
                    val retainedQr = qrBase64State.takeIf { !clearQr && it.length >= 20 }
                    onSaveProfile(
                        nameInput.trim().ifBlank { client.displayName },
                        phoneInput.trim().ifBlank { null },
                        emailInput.trim().ifBlank { null },
                        kycStatus,
                        accountStatus,
                        null,
                        null,
                        true,
                        retainedQr,
                        clearQr
                    )
                },
                enabled = !isBusy,
                border = BorderStroke(1.dp, DeltaCrimson.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaCrimson),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_delete_client_upi_only_button")
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete Client UPI ID Only", fontWeight = FontWeight.SemiBold)
            }
        }

        // Client Custom QR Upload / Change / Delete Card
        Surface(
            color = TerminalCard,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when {
                        customQrBitmap != null -> "Client Custom QR Code"
                        generatedQrBitmap != null -> "Auto-Generated Client UPI QR"
                        else -> "No Client QR Set"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (customQrBitmap != null) DeltaMint else InkSecondary
                )

                if (previewBitmap != null) {
                    Box(
                        modifier = Modifier
                            .size(156.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Client UPI QR Preview",
                            modifier = Modifier.size(140.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = "Client QR Placeholder",
                            tint = IconSecondary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, DeltaOrange.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaOrange),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_upload_client_qr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.UploadFile,
                            contentDescription = "Upload Client QR",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (customQrBitmap != null) "Change QR" else "Upload QR")
                    }

                    if (customQrBitmap != null || !client.qrImageBase64.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                qrBase64State = ""
                                clearQr = true
                                errorMsg = null
                                val cleanUpi = upiInput.trim().ifBlank { null }
                                val shouldClearUpi = clearUpi || (cleanUpi == null && !client.upiId.isNullOrBlank())
                                onSaveProfile(
                                    nameInput.trim().ifBlank { client.displayName },
                                    phoneInput.trim().ifBlank { null },
                                    emailInput.trim().ifBlank { null },
                                    kycStatus,
                                    accountStatus,
                                    if (shouldClearUpi) null else cleanUpi,
                                    if (shouldClearUpi) null else payeeInput.trim().ifBlank { null },
                                    shouldClearUpi,
                                    null,
                                    true
                                )
                            },
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, DeltaCrimson.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaCrimson),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("admin_delete_client_qr_only_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete Client QR Only",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete QR")
                        }
                    }
                }
            }
        }

        val hasAnyUpi = !client.upiId.isNullOrBlank() || upiInput.isNotBlank()
        val hasAnyQr = customQrBitmap != null || !client.qrImageBase64.isNullOrBlank()
        if (hasAnyUpi && hasAnyQr) {
            OutlinedButton(
                onClick = {
                    upiInput = ""
                    payeeInput = ""
                    clearUpi = true
                    qrBase64State = ""
                    clearQr = true
                    errorMsg = null
                    onSaveProfile(
                        nameInput.trim().ifBlank { client.displayName },
                        phoneInput.trim().ifBlank { null },
                        emailInput.trim().ifBlank { null },
                        kycStatus,
                        accountStatus,
                        null,
                        null,
                        true,
                        null,
                        true
                    )
                },
                enabled = !isBusy,
                border = BorderStroke(1.dp, DeltaCrimson.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaCrimson),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_delete_client_upi_qr_both_button")
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete Both UPI & QR", fontWeight = FontWeight.SemiBold)
            }
        }

        if (errorMsg != null) {
            Text(errorMsg.orEmpty(), color = DeltaCrimson, style = MaterialTheme.typography.bodySmall)
        }

        Button(
            onClick = {
                val cleanName = nameInput.trim()
                val cleanPhone = phoneInput.trim().ifBlank { null }
                val cleanEmail = emailInput.trim().ifBlank { null }
                val cleanUpi = upiInput.trim().ifBlank { null }
                val cleanQr = qrBase64State.takeIf { !clearQr && it.length >= 20 }
                val shouldClearUpi = clearUpi || (cleanUpi == null && !client.upiId.isNullOrBlank())
                val shouldClearQr = clearQr || (cleanQr == null && !client.qrImageBase64.isNullOrBlank())
                when {
                    cleanName.isEmpty() -> errorMsg = "Client name cannot be empty"
                    cleanPhone != null && cleanPhone.count { it.isDigit() } < 10 -> {
                        errorMsg = "Enter a valid 10-digit mobile number"
                    }
                    cleanEmail != null && (!cleanEmail.contains("@") || !cleanEmail.contains(".")) -> {
                        errorMsg = "Enter a valid Mail ID"
                    }
                    !shouldClearUpi && cleanUpi != null && (!cleanUpi.contains("@") || cleanUpi.length < 3) -> {
                        errorMsg = "Enter a valid UPI ID (example: name@okaxis)"
                    }
                    else -> {
                        onSaveProfile(
                            cleanName,
                            cleanPhone,
                            cleanEmail,
                            kycStatus,
                            accountStatus,
                            if (shouldClearUpi) null else cleanUpi,
                            if (shouldClearUpi) null else payeeInput.trim().ifBlank { null },
                            shouldClearUpi,
                            cleanQr,
                            shouldClearQr
                        )
                    }
                }
            },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = OnDeltaOrange),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("admin_save_client_profile_button")
        ) {
            Icon(Icons.Default.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save Client Changes", fontWeight = FontWeight.Bold)
        }
    }
}
