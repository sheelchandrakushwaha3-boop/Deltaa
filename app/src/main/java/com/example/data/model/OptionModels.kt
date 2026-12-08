package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class OptionType(val fullName: String) {
    CE("Call"),
    PE("Put")
}

data class OptionExpiry(
    val dateCode: String,        // e.g. "06DEC", "08DEC"
    val compactDateCode: String, // e.g. "0612"
    val displayDate: String,     // e.g. "06 Dec"
    val fullDate: String,        // e.g. "Sun, 06 Dec 2026"
    val dteLabel: String,        // e.g. "0DTE", "1D", "2D", "3D", "4D", "7D", "30D"
    val chipSubtitle: String,    // e.g. "Today • 0DTE", "Tue • 2D"
    val daysToExpiry: Int,
    val epochDayMillis: Long,
    val isCustom: Boolean = false
) {
    val label: String get() = "$displayDate ($dteLabel)"
    val shortLabel: String get() = displayDate
}

object OptionExpiryCalendar {

    private const val ONE_DAY_MS = 86_400_000L

    fun todayLocalCalendar(): Calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    fun todayUtcMidnightMillis(): Long {
        val local = todayLocalCalendar()
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun buildPresetExpiries(): List<OptionExpiry> {
        // 5 consecutive trading days (Day 0..4) + Weekly (7D) + Monthly (30D)
        val dayOffsets = listOf(0, 1, 2, 3, 4, 7, 30)
        return dayOffsets.map { offset ->
            fromDaysOffset(daysOffset = offset, isCustom = false)
        }
    }

    fun fromDaysOffset(daysOffset: Int, isCustom: Boolean = false): OptionExpiry {
        val safeDays = daysOffset.coerceAtLeast(0)
        val cal = todayLocalCalendar().apply {
            add(Calendar.DAY_OF_YEAR, safeDays)
        }
        return buildFromLocalCalendar(cal, safeDays, isCustom)
    }

    fun fromUtcPickerMillis(utcMillis: Long): OptionExpiry {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val targetLocal = todayLocalCalendar().apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        }
        val todayLocal = todayLocalCalendar()
        val diffDays = round((targetLocal.timeInMillis - todayLocal.timeInMillis).toDouble() / ONE_DAY_MS)
            .toInt()
            .coerceAtLeast(0)
        return buildFromLocalCalendar(targetLocal, diffDays, isCustom = true)
    }

    private fun buildFromLocalCalendar(
        cal: Calendar,
        daysToExpiry: Int,
        isCustom: Boolean
    ): OptionExpiry {
        val date = cal.time
        val dateCode = SimpleDateFormat("ddMMM", Locale.US).format(date).uppercase(Locale.US)
        val compactDateCode = SimpleDateFormat("ddMM", Locale.US).format(date)
        val displayDate = SimpleDateFormat("dd MMM", Locale.US).format(date)
        val fullDate = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(date)
        val dayShort = SimpleDateFormat("EEE", Locale.US).format(date)

        val dteLabel = when (daysToExpiry) {
            0 -> "0DTE"
            else -> "${daysToExpiry}D"
        }
        val chipSubtitle = when (daysToExpiry) {
            0 -> "Today • 0DTE"
            7 -> if (isCustom) "$dayShort • 7D" else "Weekly • 7D"
            30 -> if (isCustom) "$dayShort • 30D" else "Monthly • 30D"
            else -> "$dayShort • ${daysToExpiry}D"
        }

        return OptionExpiry(
            dateCode = dateCode,
            compactDateCode = compactDateCode,
            displayDate = displayDate,
            fullDate = fullDate,
            dteLabel = dteLabel,
            chipSubtitle = chipSubtitle,
            daysToExpiry = daysToExpiry,
            epochDayMillis = cal.timeInMillis,
            isCustom = isCustom
        )
    }
}

data class OptionContract(
    val contractSymbol: String,   // e.g. "BTC-08DEC-96000-CE" (always <= 20 chars)
    val underlyingSymbol: String, // e.g. "BTC/USDT"
    val baseAsset: String,        // e.g. "BTC"
    val underlyingName: String,   // e.g. "Bitcoin"
    val strikePrice: Double,
    val optionType: OptionType,
    val expiry: OptionExpiry,
    val markPrice: Double,
    val bidPrice: Double,
    val askPrice: Double,
    val delta: Double,
    val ivPercent: Double,
    val openInterestUsd: Double,
    val isItm: Boolean
)

data class OptionStrikeRow(
    val strikePrice: Double,
    val isAtm: Boolean,
    val call: OptionContract,
    val put: OptionContract
)

object OptionPricingEngine {

    fun generateOptionChain(
        instrument: MarketInstrument,
        expiry: OptionExpiry
    ): List<OptionStrikeRow> {
        val spot = instrument.lastPrice
        if (spot <= 0.0) return emptyList()

        val step = strikeStepForPrice(spot)
        val atmStrike = round(spot / step) * step
        val baseVol = baseVolatilityForCategory(instrument.category)
        val effectiveDays = if (expiry.daysToExpiry <= 0) 0.35 else expiry.daysToExpiry.toDouble()
        val timeYears = effectiveDays / 365.0

        return (-5..5).map { offset ->
            val strike = max(step * 0.5, atmStrike + offset * step)
            val moneyness = abs(ln(spot / strike))
            val smileVol = (baseVol + moneyness * 0.45).coerceIn(0.12, 1.35)

            val callPrice = blackScholesPrice(
                spot = spot,
                strike = strike,
                timeYears = timeYears,
                sigma = smileVol,
                isCall = true
            )
            val putPrice = blackScholesPrice(
                spot = spot,
                strike = strike,
                timeYears = timeYears,
                sigma = smileVol,
                isCall = false
            )
            val callDelta = blackScholesDelta(spot, strike, timeYears, smileVol, isCall = true)
            val putDelta = callDelta - 1.0

            val callSpread = max(callPrice * 0.012, minTickForPrice(callPrice))
            val putSpread = max(putPrice * 0.012, minTickForPrice(putPrice))

            val oiBase = max(instrument.volume24h * 0.02, 250_000.0) / (1.0 + abs(offset) * 0.45)

            val callContract = OptionContract(
                contractSymbol = formatContractSymbol(instrument.baseAsset, expiry, strike, OptionType.CE),
                underlyingSymbol = instrument.symbol,
                baseAsset = instrument.baseAsset,
                underlyingName = instrument.name,
                strikePrice = strike,
                optionType = OptionType.CE,
                expiry = expiry,
                markPrice = callPrice,
                bidPrice = max(0.01, callPrice - callSpread),
                askPrice = callPrice + callSpread,
                delta = callDelta,
                ivPercent = smileVol * 100.0,
                openInterestUsd = oiBase,
                isItm = spot > strike
            )

            val putContract = OptionContract(
                contractSymbol = formatContractSymbol(instrument.baseAsset, expiry, strike, OptionType.PE),
                underlyingSymbol = instrument.symbol,
                baseAsset = instrument.baseAsset,
                underlyingName = instrument.name,
                strikePrice = strike,
                optionType = OptionType.PE,
                expiry = expiry,
                markPrice = putPrice,
                bidPrice = max(0.01, putPrice - putSpread),
                askPrice = putPrice + putSpread,
                delta = putDelta,
                ivPercent = smileVol * 100.0,
                openInterestUsd = oiBase * 0.92,
                isItm = spot < strike
            )

            OptionStrikeRow(
                strikePrice = strike,
                isAtm = offset == 0,
                call = callContract,
                put = putContract
            )
        }
    }

    fun isOptionContractSymbol(symbol: String): Boolean {
        val parts = symbol.split("-")
        return (parts.size == 3 || parts.size == 4) && (parts.last() == "CE" || parts.last() == "PE")
    }

    fun parseExpiryDisplay(symbol: String): String? {
        val parts = symbol.split("-")
        if (parts.size != 4) return null
        val rawCode = parts[1]
        val parsed = parseDateCodeCalendar(rawCode) ?: return rawCode
        return SimpleDateFormat("dd MMM", Locale.US).format(parsed.time)
    }

    fun markPriceForSymbol(
        symbol: String,
        instruments: List<MarketInstrument>
    ): Double? {
        val parts = symbol.split("-")
        val base: String
        val strike: Double
        val typeStr: String
        val daysToExpiry: Double

        when (parts.size) {
            3 -> {
                base = parts[0]
                strike = parts[1].toDoubleOrNull() ?: return null
                typeStr = parts[2]
                daysToExpiry = 7.0
            }
            4 -> {
                base = parts[0]
                val rawDateCode = parts[1]
                strike = parts[2].toDoubleOrNull() ?: return null
                typeStr = parts[3]
                daysToExpiry = remainingDaysFromCode(rawDateCode)
            }
            else -> return null
        }

        val type = when (typeStr) {
            "CE" -> OptionType.CE
            "PE" -> OptionType.PE
            else -> return null
        }
        val inst = instruments.firstOrNull {
            (it.baseAsset == base || it.baseAsset.startsWith(base)) && it.lastPrice > 0.0
        } ?: return null

        val sigma = baseVolatilityForCategory(inst.category)
        val t = max(daysToExpiry, 0.35) / 365.0
        return blackScholesPrice(
            spot = inst.lastPrice,
            strike = strike,
            timeYears = t,
            sigma = sigma,
            isCall = (type == OptionType.CE)
        )
    }

    private fun parseDateCodeCalendar(rawCode: String): Calendar? {
        val today = OptionExpiryCalendar.todayLocalCalendar()
        val currentYear = today.get(Calendar.YEAR)

        val fmt = when {
            rawCode.length == 5 && rawCode.take(2).all { it.isDigit() } ->
                SimpleDateFormat("ddMMM yyyy", Locale.US)
            rawCode.length == 4 && rawCode.all { it.isDigit() } ->
                SimpleDateFormat("ddMM yyyy", Locale.US)
            else -> return null
        }
        fmt.isLenient = false

        val candidates = listOf(currentYear, currentYear + 1).mapNotNull { yr ->
            try {
                val parsedDate = fmt.parse("$rawCode $yr") ?: return@mapNotNull null
                OptionExpiryCalendar.todayLocalCalendar().apply {
                    time = parsedDate
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
            } catch (_: Exception) {
                null
            }
        }
        if (candidates.isEmpty()) return null
        return candidates.firstOrNull {
            val diffDays = ((it.timeInMillis - today.timeInMillis) / 86_400_000L).toInt()
            diffDays >= -15
        } ?: candidates.first()
    }

    private fun remainingDaysFromCode(rawCode: String): Double {
        val cal = parseDateCodeCalendar(rawCode) ?: return 7.0
        val today = OptionExpiryCalendar.todayLocalCalendar()
        val diff = ((cal.timeInMillis - today.timeInMillis).toDouble() / 86_400_000.0).roundToInt()
        return if (diff <= 0) 0.35 else diff.toDouble()
    }

    fun formatStrike(strike: Double): String {
        return when {
            strike >= 1000.0 && strike % 1.0 == 0.0 -> String.format(Locale.US, "%.0f", strike)
            strike >= 10.0 && strike % 1.0 == 0.0 -> String.format(Locale.US, "%.0f", strike)
            strike >= 1.0 -> String.format(Locale.US, "%.2f", strike).trimEnd('0').trimEnd('.')
            else -> String.format(Locale.US, "%.3f", strike).trimEnd('0').trimEnd('.')
        }
    }

    fun formatContractSymbol(
        baseAsset: String,
        expiry: OptionExpiry,
        strike: Double,
        type: OptionType
    ): String {
        val cleanBase = baseAsset.take(6)
        val strikeStr = formatStrike(strike)
        val full = "$cleanBase-${expiry.dateCode}-$strikeStr-${type.name}"
        if (full.length <= 20) return full

        val compact = "$cleanBase-${expiry.compactDateCode}-$strikeStr-${type.name}"
        if (compact.length <= 20) return compact

        val availableBaseLen = (20 - (1 + expiry.compactDateCode.length + 1 + strikeStr.length + 1 + type.name.length))
            .coerceAtLeast(2)
        return "${cleanBase.take(availableBaseLen)}-${expiry.compactDateCode}-$strikeStr-${type.name}".take(20)
    }

    private fun strikeStepForPrice(price: Double): Double = when {
        price >= 50_000.0 -> 1000.0
        price >= 10_000.0 -> 500.0
        price >= 2_000.0 -> 50.0
        price >= 500.0 -> 25.0
        price >= 100.0 -> 5.0
        price >= 20.0 -> 1.0
        price >= 2.0 -> 0.25
        price >= 0.5 -> 0.05
        else -> 0.02
    }

    private fun minTickForPrice(price: Double): Double = when {
        price >= 100.0 -> 0.5
        price >= 1.0 -> 0.05
        else -> 0.005
    }

    private fun baseVolatilityForCategory(category: AssetCategory): Double = when (category) {
        AssetCategory.CRYPTO -> 0.58
        AssetCategory.US_SHARES -> 0.34
        AssetCategory.INTL_SHARES -> 0.36
        AssetCategory.COMMODITIES -> 0.20
    }

    private fun blackScholesPrice(
        spot: Double,
        strike: Double,
        timeYears: Double,
        sigma: Double,
        isCall: Boolean
    ): Double {
        val r = 0.045
        val sqrtT = sqrt(timeYears)
        val d1 = (ln(spot / strike) + (r + 0.5 * sigma * sigma) * timeYears) / (sigma * sqrtT)
        val d2 = d1 - sigma * sqrtT
        val discount = exp(-r * timeYears)

        val raw = if (isCall) {
            spot * normCdf(d1) - strike * discount * normCdf(d2)
        } else {
            strike * discount * normCdf(-d2) - spot * normCdf(-d1)
        }
        return max(raw, minTickForPrice(spot * 0.001))
    }

    private fun blackScholesDelta(
        spot: Double,
        strike: Double,
        timeYears: Double,
        sigma: Double,
        isCall: Boolean
    ): Double {
        val r = 0.045
        val sqrtT = sqrt(timeYears)
        val d1 = (ln(spot / strike) + (r + 0.5 * sigma * sigma) * timeYears) / (sigma * sqrtT)
        val callDelta = normCdf(d1)
        return if (isCall) callDelta else callDelta - 1.0
    }

    private fun normCdf(x: Double): Double {
        val absX = abs(x)
        val t = 1.0 / (1.0 + 0.2316419 * absX)
        val poly = t * (0.319381530 + t * (-0.356563782 + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429))))
        val pdf = 0.3989422804014327 * exp(-0.5 * absX * absX)
        val cdf = 1.0 - pdf * poly
        return if (x >= 0.0) cdf else 1.0 - cdf
    }
}
