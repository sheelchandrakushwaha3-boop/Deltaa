package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FundTransaction
import com.example.ui.components.Formatters
import com.example.ui.components.USDT_TO_INR_RATE
import com.example.ui.components.formatKycRemainingTime
import com.example.ui.theme.DeltaAmber
import com.example.ui.theme.DeltaCrimson
import com.example.ui.theme.DeltaCrimsonContainer
import com.example.ui.theme.DeltaMint
import com.example.ui.theme.DeltaMintContainer
import com.example.ui.theme.DeltaOrange
import com.example.ui.theme.IconMuted
import com.example.ui.theme.IconSecondary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoPriceStyle
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCard
import com.example.ui.theme.TerminalElevated
import com.example.ui.theme.TerminalSurface
import com.example.ui.viewmodel.PortfolioSummary
import com.example.ui.viewmodel.UiState
import java.text.DecimalFormat

private val KycBannerOliveBg = Color(0xFF776418)
private val KycBannerButtonBg = Color(0xFF9F8824)
private val PrimaryYellowBadge = Color(0xFFFACC15)
private val PrimaryYellowBadgeText = Color(0xFF1E1904)
private val IsolatedPillBg = Color(0xFF232933)

enum class PortfolioSubTab(val label: String) {
    BALANCES("Balances"),
    POSITIONS("Positions"),
    ORDERS("Orders"),
    STOP_ORDERS("Stop Orders"),
    AUTOMATIONS("Automations")
}

private val inrNumberFmt = DecimalFormat("#,##0.00")

fun formatInr(usdAmount: Double): String = "₹${inrNumberFmt.format(usdAmount * USDT_TO_INR_RATE)}"

@Composable
fun DashedLabelText(
    text: String,
    color: Color = InkSecondary,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.width(IntrinsicSize.Max),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = text,
            color = color,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
        ) {
            drawLine(
                color = InkMuted.copy(alpha = 0.55f),
                start = Offset(0f, 0f),
                end = Offset(size.width, 0f),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
            )
        }
    }
}

@Composable
fun PortfolioTopBar(
    onOpenAccountMenu: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenAccountMenu)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("portfolio_account_header"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Main",
                color = InkPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Surface(
                color = IsolatedPillBg,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "Isolated",
                    color = DeltaOrange,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = "Account & Admin Menu",
            tint = IconSecondary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun PortfolioKycBanner(
    isPending: Boolean,
    remainingMillis: Long,
    onCompleteKyc: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(KycBannerOliveBg)
            .clickable(onClick = onCompleteKyc)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("portfolio_kyc_banner"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "KYC Notice",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (isPending) {
                    "KYC pending (${formatKycRemainingTime(remainingMillis)})"
                } else {
                    "Please verify your KYC to Trade."
                },
                color = Color.White,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            color = KycBannerButtonBg,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onCompleteKyc)
                .testTag("wallet_kyc_button")
        ) {
            Text(
                text = if (isPending) "View KYC" else "Complete KYC",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
fun PortfolioSubTabBar(
    selectedTab: PortfolioSubTab,
    onSelectTab: (PortfolioSubTab) -> Unit,
    onOpenHistory: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PortfolioSubTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    Column(
                        modifier = Modifier
                            .width(IntrinsicSize.Max)
                            .clickable { onSelectTab(tab) }
                            .padding(top = 12.dp)
                            .testTag("portfolio_tab_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tab.label,
                            color = if (selected) InkPrimary else InkMuted,
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(if (selected) DeltaOrange else Color.Transparent)
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenHistory,
                modifier = Modifier.testTag("portfolio_history_button")
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = "Transaction History",
                    tint = IconSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        HorizontalDivider(color = TerminalBorder.copy(alpha = 0.7f), thickness = 0.8.dp)
    }
}

@Composable
fun AccountValueCard(
    portfolio: PortfolioSummary,
    balancesVisible: Boolean,
    onToggleVisibility: () -> Unit,
    onOpenPnlAnalytics: () -> Unit,
    onWithdraw: () -> Unit,
    onAddFunds: () -> Unit
) {
    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TerminalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DashedLabelText(
                    text = "Account Value",
                    color = InkSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "PNL Analytics",
                    color = DeltaOrange,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenPnlAnalytics)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("portfolio_pnl_analytics")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (balancesVisible) formatInr(portfolio.totalEquity) else "₹••••••",
                    style = MonoPriceStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
                Text(
                    text = if (balancesVisible) Formatters.formatUsd(portfolio.totalEquity) else "$••••",
                    style = MonoPriceStyle.copy(fontSize = 14.sp),
                    color = InkSecondary
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleVisibility)
                        .testTag("portfolio_toggle_visibility"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (balancesVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        contentDescription = if (balancesVisible) "Hide balances" else "Show balances",
                        tint = IconSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onWithdraw,
                    border = BorderStroke(1.2.dp, DeltaOrange),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaOrange),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("wallet_payout_button")
                ) {
                    Text(
                        text = "Withdraw",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = onAddFunds,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeltaOrange,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("wallet_add_funds_button")
                ) {
                    Text(
                        text = "+ Add Funds",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun FnoWalletCard(
    portfolio: PortfolioSummary,
    balancesVisible: Boolean
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TerminalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // FNO Wallet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("portfolio_fno_wallet_row"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DashedLabelText(
                        text = "FNO Wallet",
                        color = InkPrimary,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                    )
                    Surface(
                        color = PrimaryYellowBadge,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "Primary",
                            color = PrimaryYellowBadgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse FNO details" else "Expand FNO details",
                        tint = DeltaOrange,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (balancesVisible) formatInr(portfolio.totalEquity) else "₹••••",
                        style = MonoPriceStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                    Text(
                        text = if (balancesVisible) Formatters.formatUsd(portfolio.totalEquity) else "$••••",
                        style = MonoPriceStyle.copy(fontSize = 12.sp),
                        color = InkSecondary
                    )
                }
            }

            HorizontalDivider(color = TerminalBorder.copy(alpha = 0.6f), thickness = 0.7.dp)

            // Available for Trading Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Available for Trading",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkSecondary
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (balancesVisible) formatInr(portfolio.availableBalance) else "₹••••",
                        style = MonoPriceStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                    Text(
                        text = if (balancesVisible) Formatters.formatUsd(portfolio.availableBalance) else "$••••",
                        style = MonoPriceStyle.copy(fontSize = 12.sp),
                        color = InkSecondary
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TerminalSurface.copy(alpha = 0.6f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WalletBreakdownLine("Used Margin", portfolio.usedMargin, balancesVisible)
                    WalletBreakdownLine("Unrealized P&L", portfolio.unrealizedPnl, balancesVisible, isSigned = true)
                    WalletBreakdownLine("Total Deposited", portfolio.totalDeposited, balancesVisible)
                    WalletBreakdownLine("Total Payout", portfolio.totalPayout, balancesVisible)
                }
            }
        }
    }
}

@Composable
private fun WalletBreakdownLine(
    label: String,
    usdAmount: Double,
    visible: Boolean,
    isSigned: Boolean = false
) {
    val valColor = if (isSigned) {
        if (usdAmount >= 0.0) DeltaMint else DeltaCrimson
    } else {
        InkPrimary
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        Text(
            text = if (!visible) "••••" else if (isSigned) {
                Formatters.formatSignedUsd(usdAmount)
            } else {
                "${formatInr(usdAmount)}  (${Formatters.formatUsd(usdAmount)})"
            },
            style = MonoPriceStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            color = valColor
        )
    }
}

@Composable
fun SimpleWalletRowCard(
    title: String,
    usdAmount: Double,
    balancesVisible: Boolean,
    showArrow: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TerminalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DashedLabelText(
                    text = title,
                    color = InkPrimary,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                )
                if (showArrow) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = title,
                        tint = DeltaOrange,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (balancesVisible) formatInr(usdAmount) else "₹••••",
                    style = MonoPriceStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
                Text(
                    text = if (balancesVisible) Formatters.formatUsd(usdAmount) else "$••••",
                    style = MonoPriceStyle.copy(fontSize = 12.sp),
                    color = InkSecondary
                )
            }
        }
    }
}

@Composable
fun ConversionRateFooter() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        DashedLabelText(
            text = "Conversion Rate: 1 USD = ₹${USDT_TO_INR_RATE.toInt()}",
            color = InkSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PnlAnalyticsSheet(
    portfolio: PortfolioSummary,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val pnlColor = if (portfolio.unrealizedPnl >= 0.0) DeltaMint else DeltaCrimson
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TerminalSurface,
        contentColor = InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("PNL Analytics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkPrimary)
            Surface(
                color = TerminalCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TerminalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Unrealized P&L", color = InkSecondary)
                        Text(
                            text = Formatters.formatSignedUsd(portfolio.unrealizedPnl),
                            style = MonoPriceStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                            color = pnlColor
                        )
                    }
                    HorizontalDivider(color = TerminalBorder.copy(alpha = 0.5f))
                    WalletBreakdownLine("Total Equity", portfolio.totalEquity, visible = true)
                    WalletBreakdownLine("Available Balance", portfolio.availableBalance, visible = true)
                    WalletBreakdownLine("Used Margin", portfolio.usedMargin, visible = true)
                    WalletBreakdownLine("Total Deposited", portfolio.totalDeposited, visible = true)
                    WalletBreakdownLine("Total Payout", portfolio.totalPayout, visible = true)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioAccountMenuSheet(
    userName: String,
    userEmail: String,
    phoneNumber: String?,
    isAdmin: Boolean,
    isKycVerified: Boolean,
    onEditMobileNumber: () -> Unit,
    onOpenKyc: () -> Unit,
    onManageUpiQr: () -> Unit,
    onOpenShareApp: () -> Unit,
    onShareApkDirect: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TerminalSurface,
        contentColor = InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(DeltaMintContainer)
                        .border(1.dp, DeltaMint, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = userName.take(1).uppercase().ifBlank { "D" },
                        color = DeltaMint,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
                Column {
                    Text(userName, color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(userEmail, color = InkSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }

            PortfolioMenuRow(
                icon = Icons.Default.PhoneAndroid,
                title = if (!phoneNumber.isNullOrBlank()) "Mobile: $phoneNumber" else "Add Mobile & Mail ID",
                subtitle = "Update contact details for client wallet",
                onClick = { onDismiss(); onEditMobileNumber() }
            )
            PortfolioMenuRow(
                icon = Icons.Default.VerifiedUser,
                title = if (isKycVerified) "KYC Verified" else "Complete KYC",
                subtitle = "Manage identity verification documents",
                onClick = { onDismiss(); onOpenKyc() }
            )
            if (isAdmin) {
                PortfolioMenuRow(
                    icon = Icons.Default.QrCode2,
                    title = "Admin UPI ID & QR Payment",
                    subtitle = "Add, edit or delete deposit QR & UPI",
                    onClick = { onDismiss(); onManageUpiQr() }
                )
                PortfolioMenuRow(
                    icon = Icons.Default.Android,
                    title = "Share APK on WhatsApp",
                    subtitle = "Send app installer directly to clients",
                    onClick = { onDismiss(); onShareApkDirect() }
                )
                PortfolioMenuRow(
                    icon = Icons.Default.Share,
                    title = "Share Download Link / QR",
                    subtitle = "Manage client app sharing options",
                    onClick = { onDismiss(); onOpenShareApp() }
                )
            }
            PortfolioMenuRow(
                icon = Icons.AutoMirrored.Filled.Logout,
                title = "Sign Out",
                subtitle = "Log out of this trading account",
                isDestructive = true,
                onClick = { onDismiss(); onSignOut() }
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun PortfolioMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TerminalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isDestructive) DeltaCrimsonContainer else TerminalElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isDestructive) DeltaCrimson else DeltaMint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = if (isDestructive) DeltaCrimson else InkPrimary, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = InkSecondary, style = MaterialTheme.typography.bodySmall)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = IconMuted
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioHistorySheet(
    transactionsState: UiState<List<FundTransaction>>,
    onRenderRow: @Composable (FundTransaction) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TerminalSurface,
        contentColor = InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Deposit & Payout History",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
            when (transactionsState) {
                is UiState.Loading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = DeltaMint)
                }
                is UiState.Error -> Text(transactionsState.message, color = DeltaCrimson)
                is UiState.Success -> {
                    if (transactionsState.data.isEmpty()) {
                        Text(
                            text = "No deposits or payouts recorded yet.",
                            color = InkSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 18.dp),
                            modifier = Modifier.heightIn(max = 380.dp)
                        ) {
                            items(transactionsState.data, key = { it.id }) { tx ->
                                onRenderRow(tx)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
