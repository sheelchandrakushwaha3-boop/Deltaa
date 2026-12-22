package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactSupport
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AssetCategory
import com.example.data.model.FeedConnectionStatus
import com.example.data.model.MarketInstrument
import com.example.ui.components.Formatters
import com.example.ui.components.SparklineChart
import com.example.ui.components.TickerBadge
import com.example.ui.theme.DeltaAmber
import com.example.ui.theme.DeltaCrimson
import com.example.ui.theme.DeltaCrimsonContainer
import com.example.ui.theme.DeltaMint
import com.example.ui.theme.DeltaMintContainer
import com.example.ui.theme.DeltaOrange
import com.example.ui.theme.DeltaOrangeContainer
import com.example.ui.theme.IconMuted
import com.example.ui.theme.IconSecondary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoPriceStyle
import com.example.ui.theme.OnDeltaCrimson
import com.example.ui.theme.OnDeltaMint
import com.example.ui.theme.OnDeltaOrange
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCard
import com.example.ui.theme.TerminalElevated
import com.example.ui.theme.TerminalSurface
import com.example.ui.viewmodel.PortfolioSummary
import java.util.Locale
import kotlin.math.abs

private val PromoCreamBg = Color(0xFFF3EFE6)
private val PromoInkDark = Color(0xFF14191F)
private val PromoAccentGreen = Color(0xFF1B8A5A)
private val PromoHighlightPill = Color(0xFFD68D67)
private val PromoHighlightPillAlt = Color(0xFF2E3A4A)

enum class HomeCategory {
    FUTURES,
    COMMODITIES,
    US_SHARES
}

enum class HomeSortTab(val label: String) {
    NEW("New"),
    TOP_GAINERS("Top Gainers"),
    TOP_VOLUME("Top Volume"),
    TOP_OI("Top OI")
}

@Composable
fun HomeTopBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    moversCount: Int,
    onOpenProfile: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenAlerts: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        IconButton(
            onClick = onOpenProfile,
            modifier = Modifier.testTag("home_profile_button")
        ) {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = "Profile & Account",
                tint = IconSecondary,
                modifier = Modifier.size(28.dp)
            )
        }

        // Pill Search Bar matching reference
        Surface(
            color = TerminalSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, TerminalBorder),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 42.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search contracts",
                    tint = IconMuted,
                    modifier = Modifier.size(18.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "ETHUSD",
                                color = InkMuted,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1
                            )
                            Text(
                                text = "HOT",
                                color = DeltaOrange,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(DeltaOrangeContainer)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = InkPrimary,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(DeltaOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("market_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = IconSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onSearchChange("") }
                    )
                }
            }
        }

        IconButton(
            onClick = onOpenQr,
            modifier = Modifier.testTag("home_qr_button")
        ) {
            Icon(
                imageVector = Icons.Default.QrCodeScanner,
                contentDescription = "UPI QR & Add Funds",
                tint = IconSecondary,
                modifier = Modifier.size(22.dp)
            )
        }

        IconButton(
            onClick = onOpenWallet,
            modifier = Modifier.testTag("home_wallet_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.AccountBalanceWallet,
                contentDescription = "Open Wallet",
                tint = IconSecondary,
                modifier = Modifier.size(22.dp)
            )
        }

        Box {
            IconButton(
                onClick = onOpenAlerts,
                modifier = Modifier.testTag("home_alerts_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Market Alerts & Movers",
                    tint = IconSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (moversCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-10).dp, y = 10.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(DeltaOrange)
                )
            }
        }
    }
}

@Composable
fun OnboardingProgressCard(
    portfolio: PortfolioSummary,
    isKycVerified: Boolean,
    kycRemainingMillis: Long,
    onCompleteKyc: () -> Unit,
    onAddBankUpi: () -> Unit,
    onDepositFunds: () -> Unit,
    onStartTrading: () -> Unit
) {
    val hasBankOrUpi = !portfolio.upiId.isNullOrBlank() || !portfolio.kycPhone.isNullOrBlank()
    val hasFunds = portfolio.totalDeposited > 0.0 || portfolio.availableBalance > 0.0
    val kycPending = !isKycVerified && portfolio.kycStatus == "SUBMITTED" && kycRemainingMillis > 0L

    val activeStep = when {
        !isKycVerified -> 1
        !hasBankOrUpi -> 2
        !hasFunds -> 3
        else -> 4
    }

    val (ctaLabel, ctaSubtitle, ctaAction) = when (activeStep) {
        1 -> Triple(
            if (kycPending) "Check KYC Status" else "Complete KYC",
            if (kycPending) {
                val mins = (kycRemainingMillis / 60_000L).coerceAtLeast(0L)
                val secs = ((kycRemainingMillis % 60_000L) / 1000L).coerceAtLeast(0L)
                "Verification in progress • ${String.format(Locale.US, "%02d:%02d", mins, secs)} left"
            } else {
                "Takes less than 3 minutes"
            },
            onCompleteKyc
        )
        2 -> Triple("Add Bank / UPI", "Link mobile or UPI for fast payouts", onAddBankUpi)
        3 -> Triple("Deposit Funds", "Add funds via UPI / QR to start trading", onDepositFunds)
        else -> Triple(
            "Start Trading",
            "Available Margin: ${Formatters.formatUsd(portfolio.availableBalance)}",
            onStartTrading
        )
    }

    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TerminalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 3-step horizontal indicator track
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                OnboardingStepNode(
                    stepNumber = 1,
                    label = "Complete KYC",
                    isCompleted = isKycVerified,
                    isActive = activeStep == 1,
                    modifier = Modifier.weight(1f),
                    onClick = onCompleteKyc
                )
                StepConnector(
                    filled = isKycVerified,
                    modifier = Modifier
                        .width(34.dp)
                        .padding(top = 14.dp)
                )
                OnboardingStepNode(
                    stepNumber = 2,
                    label = "Add Bank",
                    isCompleted = hasBankOrUpi,
                    isActive = activeStep == 2,
                    modifier = Modifier.weight(1f),
                    onClick = onAddBankUpi
                )
                StepConnector(
                    filled = hasBankOrUpi && isKycVerified,
                    modifier = Modifier
                        .width(34.dp)
                        .padding(top = 14.dp)
                )
                OnboardingStepNode(
                    stepNumber = 3,
                    label = "Deposit Funds",
                    isCompleted = hasFunds,
                    isActive = activeStep == 3,
                    modifier = Modifier.weight(1f),
                    onClick = onDepositFunds
                )
            }

            // Orange pill primary CTA button
            Button(
                onClick = ctaAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeltaOrange,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(26.dp),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("home_onboarding_cta")
            ) {
                Text(
                    text = ctaLabel,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = ctaLabel,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = ctaSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }
    }
}

@Composable
private fun OnboardingStepNode(
    stepNumber: Int,
    label: String,
    isCompleted: Boolean,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val borderColor = when {
            isCompleted -> DeltaMint
            isActive -> DeltaMint
            else -> TerminalBorder
        }
        val bgColor = when {
            isCompleted -> DeltaMintContainer
            else -> TerminalSurface
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(bgColor)
                .border(1.5.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "$label done",
                    tint = DeltaMint,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Text(
                    text = stepNumber.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActive) InkPrimary else InkSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (isActive || isCompleted) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (isActive || isCompleted) InkPrimary else InkSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StepConnector(filled: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(2.dp)
            .background(if (filled) DeltaMint else TerminalBorder)
    )
}

@Composable
fun HomeQuickActionsRow(
    newsBadgeCount: Int,
    onNewsClick: () -> Unit,
    onUsStocksClick: () -> Unit,
    onAlgoHubClick: () -> Unit,
    onLiveChatClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        QuickActionTile(
            label = "News",
            icon = Icons.Default.Newspaper,
            badgeCount = newsBadgeCount,
            highlightRing = true,
            testTag = "home_action_news",
            onClick = onNewsClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            label = "US Stocks",
            subLabel = "Token Perps",
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            testTag = "home_action_us_stocks",
            onClick = onUsStocksClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            label = "Algo Hub",
            icon = Icons.Default.ShowChart,
            testTag = "home_action_algo_hub",
            onClick = onAlgoHubClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            label = "Live Chat",
            icon = Icons.Default.SupportAgent,
            testTag = "home_action_live_chat",
            onClick = onLiveChatClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            label = "More",
            icon = Icons.Default.MoreVert,
            testTag = "home_action_more",
            onClick = onMoreClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subLabel: String? = null,
    badgeCount: Int = 0,
    highlightRing: Boolean = false
) {
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(if (highlightRing) CircleShape else RoundedCornerShape(12.dp))
                    .background(TerminalCard)
                    .border(
                        width = if (highlightRing) 1.5.dp else 1.dp,
                        color = if (highlightRing) DeltaOrange else TerminalBorder,
                        shape = if (highlightRing) CircleShape else RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (highlightRing) DeltaAmber else DeltaMint,
                    modifier = Modifier.size(21.dp)
                )
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-3).dp)
                        .clip(CircleShape)
                        .background(DeltaOrange)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.coerceAtMost(9).toString(),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            color = InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subLabel != null) {
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PromoBannerCarousel(
    onOpenFutures: () -> Unit,
    onOpenPayout: () -> Unit,
    onOpenOptions: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 3 })

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> PromoBannerCard(
                    title = "Zero Closing Fees",
                    chip1 = "BTC, ETH",
                    chip1Sub = "30m",
                    chip2 = "Futures",
                    chip2Sub = "15m",
                    badgeTop = "0 FEE",
                    badgeColor = PromoAccentGreen,
                    onClick = onOpenFutures
                )
                1 -> PromoBannerCard(
                    title = "24h Instant Payouts",
                    chip1 = "UPI & Bank",
                    chip1Sub = "Fast",
                    chip2 = "Support",
                    chip2Sub = "24x7",
                    badgeTop = "FAST",
                    badgeColor = DeltaOrange,
                    onClick = onOpenPayout
                )
                else -> PromoBannerCard(
                    title = "Trade Live Options",
                    chip1 = "BTC & ETH",
                    chip1Sub = "CE/PE",
                    chip2 = "Gold",
                    chip2Sub = "Live",
                    badgeTop = "PRO",
                    badgeColor = PromoHighlightPillAlt,
                    onClick = onOpenOptions
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { idx ->
                val isSelected = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 7.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) DeltaMint else InkMuted.copy(alpha = 0.55f))
                )
            }
        }
    }
}

@Composable
private fun PromoBannerCard(
    title: String,
    chip1: String,
    chip1Sub: String,
    chip2: String,
    chip2Sub: String,
    badgeTop: String,
    badgeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        color = PromoCreamBg,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    color = PromoAccentGreen,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = chip1,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(PromoHighlightPill)
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                    Text(
                        text = chip1Sub,
                        color = PromoInkDark,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(text = "|", color = PromoInkDark.copy(alpha = 0.35f), fontSize = 10.sp)
                    Text(
                        text = chip2,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(PromoHighlightPill)
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                    Text(
                        text = chip2Sub,
                        color = PromoInkDark,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Native crisp promo emblem (no generated image required)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .border(1.dp, PromoInkDark.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Box(Modifier.width(4.dp).height(10.dp).background(DeltaCrimson, RoundedCornerShape(1.dp)))
                        Box(Modifier.width(4.dp).height(15.dp).background(PromoAccentGreen, RoundedCornerShape(1.dp)))
                        Box(Modifier.width(4.dp).height(12.dp).background(DeltaOrange, RoundedCornerShape(1.dp)))
                    }
                    Text(
                        text = badgeTop,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(badgeColor)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MiniSparklineTickerRow(
    instruments: List<MarketInstrument>,
    onSelectMarket: (String) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(instruments, key = { "mini_ticker_${it.symbol}" }) { inst ->
            val isPositive = inst.priceChangePct24h >= 0.0
            val trendColor = if (isPositive) DeltaMint else DeltaCrimson
            val arrow = if (isPositive) "▲" else "▼"
            val pairLabel = inst.symbol.replace("/", "")

            Surface(
                color = TerminalCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TerminalBorder),
                modifier = Modifier
                    .width(154.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectMarket(inst.symbol) }
                    .testTag("home_ticker_${inst.baseAsset.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(top = 10.dp, start = 10.dp, end = 10.dp, bottom = 0.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = pairLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "$arrow ${String.format(Locale.US, "%.2f", abs(inst.priceChangePct24h))}%",
                            style = MonoPriceStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                            color = trendColor,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = if (inst.lastPrice > 0.0) "$${Formatters.formatPrice(inst.lastPrice)}" else "--",
                        style = MonoPriceStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                        color = InkPrimary,
                        maxLines = 1
                    )
                    SparklineChart(
                        points = inst.sparkline,
                        isPositive = isPositive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PriceChangeDistributionBar(
    declinersCount: Int,
    advancersCount: Int
) {
    val total = (declinersCount + advancersCount).coerceAtLeast(1)
    val decWeight = (declinersCount.toFloat() / total.toFloat()).coerceIn(0.05f, 0.95f)
    val advWeight = (1f - decWeight).coerceAtLeast(0.05f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "Price Change Distribution",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = InkSecondary
            )
            Canvas(
                modifier = Modifier
                    .width(150.dp)
                    .height(1.dp)
            ) {
                drawLine(
                    color = InkMuted.copy(alpha = 0.6f),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(if (declinersCount == 0 && advancersCount == 0) 1f else decWeight)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(DeltaCrimson)
            )
            Box(
                modifier = Modifier
                    .weight(if (declinersCount == 0 && advancersCount == 0) 1f else advWeight)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(DeltaMint)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Decliners: $declinersCount",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
            Text(
                text = "Advancers: $advancersCount",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }
    }
}

@Composable
fun CategorySelectorStrip(
    selectedCategory: HomeCategory,
    onSelectCategory: (HomeCategory) -> Unit,
    onOpenOptionSymbol: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // Futures standalone pill
        val futuresSelected = selectedCategory == HomeCategory.FUTURES
        Surface(
            color = if (futuresSelected) DeltaOrangeContainer else TerminalSurface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (futuresSelected) DeltaOrange else TerminalBorder),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onSelectCategory(HomeCategory.FUTURES) }
                .testTag("home_cat_futures")
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Futures",
                    color = if (futuresSelected) DeltaOrange else InkPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        // OPTIONS grouped box
        Box(modifier = Modifier.weight(1f)) {
            Surface(
                color = TerminalSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TerminalBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp)
                    .heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("BTC" to "BTC/USDT", "ETH" to "ETH/USDT", "XAU" to "XAU/USD").forEach { (label, sym) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenOptionSymbol(sym) }
                                .testTag("home_opt_${label.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = InkPrimary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Text(
                text = " OPTIONS ",
                color = InkSecondary,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.6.sp),
                modifier = Modifier
                    .padding(start = 10.dp)
                    .background(MaterialTheme.colorScheme.background)
            )
        }

        // RWA TOKENS grouped box
        Box(modifier = Modifier.weight(1.05f)) {
            Surface(
                color = TerminalSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TerminalBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp)
                    .heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val comSelected = selectedCategory == HomeCategory.COMMODITIES
                    val usSelected = selectedCategory == HomeCategory.US_SHARES
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (comSelected) DeltaOrangeContainer else Color.Transparent)
                            .clickable { onSelectCategory(HomeCategory.COMMODITIES) }
                            .testTag("home_cat_commodities"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Comdty",
                            color = if (comSelected) DeltaOrange else InkPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (comSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (usSelected) DeltaOrangeContainer else Color.Transparent)
                            .clickable { onSelectCategory(HomeCategory.US_SHARES) }
                            .testTag("home_cat_us_shares"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "US Stocks",
                            color = if (usSelected) DeltaOrange else InkPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (usSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = " RWA TOKENS ",
                color = InkSecondary,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.6.sp),
                modifier = Modifier
                    .padding(start = 10.dp)
                    .background(MaterialTheme.colorScheme.background)
            )
        }
    }
}

@Composable
fun HomeSortChipsRow(
    selectedSort: HomeSortTab,
    onSelectSort: (HomeSortTab) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(HomeSortTab.entries) { tab ->
            val selected = tab == selectedSort
            Surface(
                color = if (selected) DeltaOrangeContainer else TerminalSurface,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (selected) DeltaOrange else TerminalBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelectSort(tab) }
                    .testTag("market_sort_${tab.name.lowercase()}")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (selected) DeltaOrange else InkSecondary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ContractTableHeader(
    onSortByPrice: () -> Unit,
    onSortByVolume: () -> Unit,
    onSortByChange: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Contract",
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
            modifier = Modifier.weight(1.35f)
        )
        Row(
            modifier = Modifier.weight(1.0f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onSortByPrice)
                    .padding(horizontal = 2.dp, vertical = 4.dp)
            ) {
                Text("Price", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                Icon(
                    imageVector = Icons.Default.UnfoldMore,
                    contentDescription = "Sort by price",
                    tint = IconMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(" | ", style = MaterialTheme.typography.bodySmall, color = InkMuted)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onSortByVolume)
                    .padding(horizontal = 2.dp, vertical = 4.dp)
            ) {
                Text("Vol", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                Icon(
                    imageVector = Icons.Default.UnfoldMore,
                    contentDescription = "Sort by volume",
                    tint = IconMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Row(
            modifier = Modifier
                .width(92.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onSortByChange)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("24h Chg.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            Icon(
                imageVector = Icons.Default.UnfoldMore,
                contentDescription = "Sort by 24h change",
                tint = IconMuted,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun ContractTableRow(
    instrument: MarketInstrument,
    onClick: () -> Unit
) {
    val isPositive = instrument.priceChangePct24h >= 0.0
    val pillBg = if (isPositive) DeltaMint else DeltaCrimson
    val pillFg = if (isPositive) OnDeltaMint else OnDeltaCrimson
    val pairLabel = instrument.symbol.replace("/", "")
    val subtitle = when (instrument.category) {
        AssetCategory.CRYPTO -> "${instrument.name} Perpetual"
        AssetCategory.US_SHARES -> "${instrument.name} Token"
        AssetCategory.INTL_SHARES -> "${instrument.name} Share"
        AssetCategory.COMMODITIES -> "${instrument.name} Spot"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("market_row_${instrument.baseAsset.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1.35f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = pairLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                modifier = Modifier.weight(1.0f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (instrument.lastPrice > 0.0) "$${Formatters.formatPrice(instrument.lastPrice)}" else "--",
                    style = MonoPriceStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                    maxLines = 1
                )
                Text(
                    text = if (instrument.volume24h > 0.0) Formatters.formatCompactVol(instrument.volume24h) else "--",
                    style = MonoPriceStyle.copy(fontSize = 12.sp),
                    color = InkSecondary,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .width(80.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(pillBg)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${String.format(Locale.US, "%.2f", instrument.priceChangePct24h)}%",
                    style = MonoPriceStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = pillFg,
                    maxLines = 1
                )
            }
        }
        HorizontalDivider(color = TerminalBorder.copy(alpha = 0.55f), thickness = 0.6.dp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketMoversSheet(
    instruments: List<MarketInstrument>,
    connectionStatus: FeedConnectionStatus,
    onSelectMarket: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val topMovers = instruments
        .sortedByDescending { abs(it.priceChangePct24h) }
        .take(8)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TerminalSurface,
        contentColor = InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Live Market Movers & Alerts",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Feed: ${connectionStatus.name.replace('_', ' ')}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeltaMint
                    )
                }
            }

            topMovers.forEach { inst ->
                val isPositive = inst.priceChangePct24h >= 0.0
                Surface(
                    color = TerminalCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TerminalBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onSelectMarket(inst.symbol)
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TickerBadge(baseAsset = inst.baseAsset, size = 34.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(inst.name, color = InkPrimary, fontWeight = FontWeight.SemiBold)
                            Text(inst.symbol, color = InkSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$${Formatters.formatPrice(inst.lastPrice)}",
                                style = MonoPriceStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                            Text(
                                text = Formatters.formatPercent(inst.priceChangePct24h),
                                style = MonoPriceStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = if (isPositive) DeltaMint else DeltaCrimson
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeMoreSheet(
    isAdmin: Boolean,
    isKycVerified: Boolean,
    supportContact: String?,
    onOpenAddFunds: () -> Unit,
    onOpenPayout: () -> Unit,
    onOpenKyc: () -> Unit,
    onEditContact: () -> Unit,
    onRefresh: () -> Unit,
    onOpenShareApp: () -> Unit,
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
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Quick Actions & Support",
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary,
                fontWeight = FontWeight.Bold
            )
            if (!supportContact.isNullOrBlank()) {
                Text(
                    text = "Registered Contact: $supportContact",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }

            MoreActionRow(
                icon = Icons.Default.AddCircleOutline,
                title = "Add Funds (UPI / QR)",
                subtitle = "Deposit funds securely into your wallet",
                onClick = { onDismiss(); onOpenAddFunds() }
            )
            MoreActionRow(
                icon = Icons.Default.ArrowUpward,
                title = "Withdraw / Payout",
                subtitle = "24-hour payout processing to UPI or Bank",
                onClick = { onDismiss(); onOpenPayout() }
            )
            MoreActionRow(
                icon = Icons.Default.VerifiedUser,
                title = if (isKycVerified) "KYC Verified" else "Complete KYC",
                subtitle = "Manage identity verification documents",
                onClick = { onDismiss(); onOpenKyc() }
            )
            MoreActionRow(
                icon = Icons.Default.ContactSupport,
                title = "Update Mobile & Mail ID",
                subtitle = "Keep contact info synced for client support",
                onClick = { onDismiss(); onEditContact() }
            )
            MoreActionRow(
                icon = Icons.Default.Refresh,
                title = "Refresh Live Market Feed",
                subtitle = "Sync latest Crypto, Shares, Gold & Silver prices",
                onClick = { onDismiss(); onRefresh() }
            )
            if (isAdmin) {
                MoreActionRow(
                    icon = Icons.Default.Share,
                    title = "Share App / Download Link",
                    subtitle = "Send APK link & QR code to clients (Admin)",
                    onClick = { onDismiss(); onOpenShareApp() }
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun MoreActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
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
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TerminalElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = DeltaMint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = InkPrimary, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = InkSecondary, style = MaterialTheme.typography.bodySmall)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = IconMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
