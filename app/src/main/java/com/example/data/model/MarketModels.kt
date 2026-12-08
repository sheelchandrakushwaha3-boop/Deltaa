package com.example.data.model

enum class Timeframe(val label: String, val binanceInterval: String, val coinbaseGranularitySec: Int, val yahooInterval: String, val yahooRange: String) {
    M1("1m", "1m", 60, "1m", "1d"),
    M5("5m", "5m", 300, "5m", "1d"),
    M15("15m", "15m", 900, "15m", "5d"),
    H1("1H", "1h", 3600, "1h", "1mo"),
    H4("4H", "4h", 14400, "1h", "3mo"),
    D1("1D", "1d", 86400, "1d", "6mo")
}

enum class FeedConnectionStatus {
    CONNECTING,
    LIVE_STREAM,
    LIVE_POLLING,
    RECONNECTING
}

enum class AssetCategory(val label: String) {
    CRYPTO("Crypto"),
    US_SHARES("US Shares"),
    INTL_SHARES("Intl Shares"),
    COMMODITIES("Gold & Silver")
}

data class MarketInstrument(
    val symbol: String,        // e.g. "BTC/USDT", "AAPL/USD", "XAU/USD"
    val binanceSymbol: String, // e.g. "BTCUSDT", or empty for non-crypto
    val coinbaseId: String,    // e.g. "BTC-USD", or empty
    val yahooSymbol: String = "", // e.g. "AAPL", "TSM", "XAUUSD=X"
    val yahooFallbackSymbol: String = "", // e.g. "GC=F", "SI=F"
    val baseAsset: String,     // e.g. "BTC", "AAPL", "XAU"
    val name: String,          // e.g. "Bitcoin", "Apple Inc.", "Gold International"
    val category: AssetCategory = AssetCategory.CRYPTO,
    val lastPrice: Double = 0.0,
    val previousPrice: Double = 0.0,
    val priceChange24h: Double = 0.0,
    val priceChangePct24h: Double = 0.0,
    val high24h: Double = 0.0,
    val low24h: Double = 0.0,
    val volume24h: Double = 0.0,
    val sparkline: List<Double> = emptyList(),
    val lastUpdatedMs: Long = 0L
)

data class Candle(
    val openTimeMs: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double
)

data class OrderBookLevel(
    val price: Double,
    val quantity: Double,
    val total: Double,
    val depthRatio: Float
)

data class OrderBookSnapshot(
    val bids: List<OrderBookLevel> = emptyList(),
    val asks: List<OrderBookLevel> = emptyList(),
    val spread: Double = 0.0,
    val spreadPct: Double = 0.0
)

data class LiveMarketTrade(
    val id: String,
    val price: Double,
    val quantity: Double,
    val isBuyerMaker: Boolean,
    val timestampMs: Long
)

object SupportedMarkets {
    val defaultInstruments = listOf(
        // Crypto Coins
        MarketInstrument(
            symbol = "BTC/USDT",
            binanceSymbol = "BTCUSDT",
            coinbaseId = "BTC-USD",
            baseAsset = "BTC",
            name = "Bitcoin",
            category = AssetCategory.CRYPTO
        ),
        MarketInstrument(
            symbol = "ETH/USDT",
            binanceSymbol = "ETHUSDT",
            coinbaseId = "ETH-USD",
            baseAsset = "ETH",
            name = "Ethereum",
            category = AssetCategory.CRYPTO
        ),
        MarketInstrument(
            symbol = "SOL/USDT",
            binanceSymbol = "SOLUSDT",
            coinbaseId = "SOL-USD",
            baseAsset = "SOL",
            name = "Solana",
            category = AssetCategory.CRYPTO
        ),
        MarketInstrument(
            symbol = "BNB/USDT",
            binanceSymbol = "BNBUSDT",
            coinbaseId = "BNB-USD",
            baseAsset = "BNB",
            name = "BNB",
            category = AssetCategory.CRYPTO
        ),
        MarketInstrument(
            symbol = "XRP/USDT",
            binanceSymbol = "XRPUSDT",
            coinbaseId = "XRP-USD",
            baseAsset = "XRP",
            name = "Ripple",
            category = AssetCategory.CRYPTO
        ),
        MarketInstrument(
            symbol = "DOGE/USDT",
            binanceSymbol = "DOGEUSDT",
            coinbaseId = "DOGE-USD",
            baseAsset = "DOGE",
            name = "Dogecoin",
            category = AssetCategory.CRYPTO
        ),
        MarketInstrument(
            symbol = "AVAX/USDT",
            binanceSymbol = "AVAXUSDT",
            coinbaseId = "AVAX-USD",
            baseAsset = "AVAX",
            name = "Avalanche",
            category = AssetCategory.CRYPTO
        ),
        MarketInstrument(
            symbol = "LINK/USDT",
            binanceSymbol = "LINKUSDT",
            coinbaseId = "LINK-USD",
            baseAsset = "LINK",
            name = "Chainlink",
            category = AssetCategory.CRYPTO
        ),
        MarketInstrument(
            symbol = "ADA/USDT",
            binanceSymbol = "ADAUSDT",
            coinbaseId = "ADA-USD",
            baseAsset = "ADA",
            name = "Cardano",
            category = AssetCategory.CRYPTO
        ),
        MarketInstrument(
            symbol = "DOT/USDT",
            binanceSymbol = "DOTUSDT",
            coinbaseId = "DOT-USD",
            baseAsset = "DOT",
            name = "Polkadot",
            category = AssetCategory.CRYPTO
        ),
        MarketInstrument(
            symbol = "LTC/USDT",
            binanceSymbol = "LTCUSDT",
            coinbaseId = "LTC-USD",
            baseAsset = "LTC",
            name = "Litecoin",
            category = AssetCategory.CRYPTO
        ),
        MarketInstrument(
            symbol = "SUI/USDT",
            binanceSymbol = "SUIUSDT",
            coinbaseId = "SUI-USD",
            baseAsset = "SUI",
            name = "Sui",
            category = AssetCategory.CRYPTO
        ),

        // International Gold & Silver
        MarketInstrument(
            symbol = "XAU/USD",
            binanceSymbol = "PAXGUSDT",
            coinbaseId = "PAXG-USD",
            yahooSymbol = "GC=F",
            yahooFallbackSymbol = "XAUUSD=X",
            baseAsset = "XAU",
            name = "Gold International",
            category = AssetCategory.COMMODITIES
        ),
        MarketInstrument(
            symbol = "XAG/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "SI=F",
            yahooFallbackSymbol = "XAGUSD=X",
            baseAsset = "XAG",
            name = "Silver International",
            category = AssetCategory.COMMODITIES
        ),

        // US Shares (America)
        MarketInstrument(
            symbol = "AAPL/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "AAPL",
            baseAsset = "AAPL",
            name = "Apple (USA)",
            category = AssetCategory.US_SHARES
        ),
        MarketInstrument(
            symbol = "NVDA/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "NVDA",
            baseAsset = "NVDA",
            name = "NVIDIA (USA)",
            category = AssetCategory.US_SHARES
        ),
        MarketInstrument(
            symbol = "TSLA/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "TSLA",
            baseAsset = "TSLA",
            name = "Tesla (USA)",
            category = AssetCategory.US_SHARES
        ),
        MarketInstrument(
            symbol = "MSFT/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "MSFT",
            baseAsset = "MSFT",
            name = "Microsoft (USA)",
            category = AssetCategory.US_SHARES
        ),
        MarketInstrument(
            symbol = "AMZN/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "AMZN",
            baseAsset = "AMZN",
            name = "Amazon (USA)",
            category = AssetCategory.US_SHARES
        ),
        MarketInstrument(
            symbol = "GOOGL/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "GOOGL",
            baseAsset = "GOOGL",
            name = "Google Alphabet (USA)",
            category = AssetCategory.US_SHARES
        ),
        MarketInstrument(
            symbol = "META/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "META",
            baseAsset = "META",
            name = "Meta (USA)",
            category = AssetCategory.US_SHARES
        ),
        MarketInstrument(
            symbol = "AMD/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "AMD",
            baseAsset = "AMD",
            name = "AMD (USA)",
            category = AssetCategory.US_SHARES
        ),

        // International Shares
        MarketInstrument(
            symbol = "TSM/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "TSM",
            baseAsset = "TSM",
            name = "TSMC (Taiwan)",
            category = AssetCategory.INTL_SHARES
        ),
        MarketInstrument(
            symbol = "ASML/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "ASML",
            baseAsset = "ASML",
            name = "ASML (Europe)",
            category = AssetCategory.INTL_SHARES
        ),
        MarketInstrument(
            symbol = "BABA/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "BABA",
            baseAsset = "BABA",
            name = "Alibaba (China)",
            category = AssetCategory.INTL_SHARES
        ),
        MarketInstrument(
            symbol = "NVO/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "NVO",
            baseAsset = "NVO",
            name = "Novo Nordisk (DK)",
            category = AssetCategory.INTL_SHARES
        ),
        MarketInstrument(
            symbol = "SONY/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "SONY",
            baseAsset = "SONY",
            name = "Sony (Japan)",
            category = AssetCategory.INTL_SHARES
        ),
        MarketInstrument(
            symbol = "TM/USD",
            binanceSymbol = "",
            coinbaseId = "",
            yahooSymbol = "TM",
            baseAsset = "TM",
            name = "Toyota (Japan)",
            category = AssetCategory.INTL_SHARES
        )
    )
}
