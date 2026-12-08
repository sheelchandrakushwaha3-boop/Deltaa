package com.example.data.remote

import android.util.Log
import com.example.data.model.AssetCategory
import com.example.data.model.Candle
import com.example.data.model.FeedConnectionStatus
import com.example.data.model.LiveMarketTrade
import com.example.data.model.MarketInstrument
import com.example.data.model.OrderBookLevel
import com.example.data.model.OrderBookSnapshot
import com.example.data.model.SupportedMarkets
import com.example.data.model.Timeframe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class LiveMarketDataSource {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private val _instruments = MutableStateFlow(SupportedMarkets.defaultInstruments)
    val instruments: StateFlow<List<MarketInstrument>> = _instruments.asStateFlow()

    private val _activeSymbol = MutableStateFlow("BTC/USDT")
    val activeSymbol: StateFlow<String> = _activeSymbol.asStateFlow()

    private val _activeTimeframe = MutableStateFlow(Timeframe.M15)
    val activeTimeframe: StateFlow<Timeframe> = _activeTimeframe.asStateFlow()

    private val _candles = MutableStateFlow<List<Candle>>(emptyList())
    val candles: StateFlow<List<Candle>> = _candles.asStateFlow()

    private val _orderBook = MutableStateFlow(OrderBookSnapshot())
    val orderBook: StateFlow<OrderBookSnapshot> = _orderBook.asStateFlow()

    private val _recentTrades = MutableStateFlow<List<LiveMarketTrade>>(emptyList())
    val recentTrades: StateFlow<List<LiveMarketTrade>> = _recentTrades.asStateFlow()

    private val _connectionStatus = MutableStateFlow(FeedConnectionStatus.CONNECTING)
    val connectionStatus: StateFlow<FeedConnectionStatus> = _connectionStatus.asStateFlow()

    private var tickerWebSocket: WebSocket? = null
    private var detailWebSocket: WebSocket? = null
    private var pollerJob: Job? = null
    private var detailLoadJob: Job? = null

    @Volatile
    private var tickerWsConnected = false

    @Volatile
    private var detailWsConnected = false

    init {
        startLiveFeed()
    }

    fun startLiveFeed() {
        connectTickerWebSocket()
        connectDetailWebSocket(_activeSymbol.value)
        startPollingLoop()
        loadSelectedPairDetails(_activeSymbol.value, _activeTimeframe.value)
    }

    fun selectMarket(symbol: String, timeframe: Timeframe = _activeTimeframe.value) {
        val symbolChanged = _activeSymbol.value != symbol
        val timeframeChanged = _activeTimeframe.value != timeframe
        _activeSymbol.value = symbol
        _activeTimeframe.value = timeframe

        if (symbolChanged) {
            _orderBook.value = OrderBookSnapshot()
            _recentTrades.value = emptyList()
            connectDetailWebSocket(symbol)
        }
        if (symbolChanged || timeframeChanged || _candles.value.isEmpty()) {
            loadSelectedPairDetails(symbol, timeframe)
        }
    }

    fun refreshNow() {
        scope.launch {
            fetchAllTickersRest()
            fetchPairRestData(_activeSymbol.value, _activeTimeframe.value)
        }
    }

    private fun startPollingLoop() {
        pollerJob?.cancel()
        pollerJob = scope.launch {
            fetchAllTickersRest()
            var cycle = 0
            while (isActive) {
                delay(if (tickerWsConnected) 12_000L else 3_500L)
                fetchAllTickersRest()
                if (!detailWsConnected || cycle % 4 == 0) {
                    fetchDepthAndTradesRest(_activeSymbol.value)
                }
                if (cycle % 5 == 0) {
                    fetchCandlesRest(_activeSymbol.value, _activeTimeframe.value)
                }
                cycle++
            }
        }
    }

    private fun loadSelectedPairDetails(symbol: String, timeframe: Timeframe) {
        detailLoadJob?.cancel()
        detailLoadJob = scope.launch {
            fetchPairRestData(symbol, timeframe)
        }
    }

    private suspend fun fetchPairRestData(symbol: String, timeframe: Timeframe) {
        fetchCandlesRest(symbol, timeframe)
        fetchDepthAndTradesRest(symbol)
    }

    private fun connectTickerWebSocket() {
        tickerWebSocket?.cancel()
        val binanceStreams = SupportedMarkets.defaultInstruments
            .filter { it.binanceSymbol.isNotBlank() }
            .joinToString("/") { "${it.binanceSymbol.lowercase()}@miniTicker" }
        val url = "wss://stream.binance.com:9443/stream?streams=$binanceStreams"
        val request = Request.Builder().url(url).build()

        tickerWebSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                tickerWsConnected = true
                _connectionStatus.value = FeedConnectionStatus.LIVE_STREAM
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val root = JSONObject(text)
                    val data = root.optJSONObject("data") ?: return
                    val binanceSym = data.optString("s")
                    val closePrice = data.optString("c").toDoubleOrNull() ?: return
                    val openPrice = data.optString("o").toDoubleOrNull() ?: closePrice
                    val highPrice = data.optString("h").toDoubleOrNull() ?: closePrice
                    val lowPrice = data.optString("l").toDoubleOrNull() ?: closePrice
                    val quoteVol = data.optString("q").toDoubleOrNull() ?: 0.0
                    val change24h = closePrice - openPrice
                    val changePct = if (openPrice > 0.0) (change24h / openPrice) * 100.0 else 0.0

                    updateInstrumentTickByBinance(
                        binanceSymbol = binanceSym,
                        lastPrice = closePrice,
                        change24h = change24h,
                        changePct24h = changePct,
                        high24h = highPrice,
                        low24h = lowPrice,
                        volume24h = quoteVol
                    )

                    val activeInst = _instruments.value.firstOrNull { it.symbol == _activeSymbol.value }
                    if (activeInst?.binanceSymbol == binanceSym) {
                        updateLastCandleWithTick(closePrice)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Ticker WS parse error: ${e.message}")
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                tickerWsConnected = false
                if (_connectionStatus.value == FeedConnectionStatus.LIVE_STREAM) {
                    _connectionStatus.value = FeedConnectionStatus.LIVE_POLLING
                }
                Log.w(TAG, "Ticker WS failed: ${t.message}")
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                tickerWsConnected = false
            }
        })
    }

    private fun connectDetailWebSocket(symbol: String) {
        detailWebSocket?.cancel()
        detailWsConnected = false
        val instrument = SupportedMarkets.defaultInstruments.firstOrNull { it.symbol == symbol } ?: return
        if (instrument.binanceSymbol.isBlank()) return

        val streamSym = instrument.binanceSymbol.lowercase()
        val url = "wss://stream.binance.com:9443/stream?streams=$streamSym@depth10@500ms/$streamSym@trade"
        val request = Request.Builder().url(url).build()

        detailWebSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                detailWsConnected = true
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val root = JSONObject(text)
                    val stream = root.optString("stream")
                    val data = root.optJSONObject("data") ?: return
                    if (_activeSymbol.value != symbol) return

                    if (stream.contains("@depth")) {
                        val bidsArr = data.optJSONArray("bids") ?: return
                        val asksArr = data.optJSONArray("asks") ?: return
                        parseOrderBookArrays(bidsArr, asksArr)
                    } else if (stream.contains("@trade")) {
                        val price = data.optString("p").toDoubleOrNull() ?: return
                        val qty = data.optString("q").toDoubleOrNull() ?: return
                        val tradeId = data.optLong("t").toString()
                        val isBuyerMaker = data.optBoolean("m", false)
                        val ts = data.optLong("T", System.currentTimeMillis())
                        val newTrade = LiveMarketTrade(
                            id = tradeId,
                            price = price,
                            quantity = qty,
                            isBuyerMaker = isBuyerMaker,
                            timestampMs = ts
                        )
                        _recentTrades.update { current ->
                            (listOf(newTrade) + current).take(24)
                        }
                        updateLastCandleWithTick(price)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Detail WS parse error: ${e.message}")
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                detailWsConnected = false
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                detailWsConnected = false
            }
        })
    }

    private suspend fun fetchAllTickersRest() {
        coroutineScope {
            val binanceJob = async { fetchBinanceTickers() }
            val yahooJob = async { fetchYahooTickers() }
            val binanceOk = binanceJob.await()
            val yahooOk = yahooJob.await()

            if ((binanceOk || yahooOk) && !tickerWsConnected) {
                _connectionStatus.value = FeedConnectionStatus.LIVE_POLLING
            } else if (!tickerWsConnected && _instruments.value.all { it.lastPrice <= 0.0 }) {
                _connectionStatus.value = FeedConnectionStatus.RECONNECTING
            }
        }
    }

    private suspend fun fetchBinanceTickers(): Boolean {
        val binanceInstruments = SupportedMarkets.defaultInstruments.filter { it.binanceSymbol.isNotBlank() }
        val symbolsJson = JSONArray(binanceInstruments.map { it.binanceSymbol }).toString()
        val encoded = URLEncoder.encode(symbolsJson, "UTF-8")
        val endpoints = listOf(
            "https://data-api.binance.vision/api/v3/ticker/24hr?symbols=$encoded",
            "https://api.binance.com/api/v3/ticker/24hr?symbols=$encoded"
        )

        for (url in endpoints) {
            try {
                val body = executeGet(url) ?: continue
                val arr = JSONArray(body)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val binanceSym = obj.optString("symbol")
                    val lastPrice = obj.optString("lastPrice").toDoubleOrNull() ?: continue
                    val change = obj.optString("priceChange").toDoubleOrNull() ?: 0.0
                    val changePct = obj.optString("priceChangePercent").toDoubleOrNull() ?: 0.0
                    val high = obj.optString("highPrice").toDoubleOrNull() ?: lastPrice
                    val low = obj.optString("lowPrice").toDoubleOrNull() ?: lastPrice
                    val quoteVol = obj.optString("quoteVolume").toDoubleOrNull() ?: 0.0

                    updateInstrumentTickByBinance(
                        binanceSymbol = binanceSym,
                        lastPrice = lastPrice,
                        change24h = change,
                        changePct24h = changePct,
                        high24h = high,
                        low24h = low,
                        volume24h = quoteVol
                    )
                }
                return true
            } catch (e: Exception) {
                Log.w(TAG, "Ticker REST failed on $url: ${e.message}")
            }
        }

        // Parallel Coinbase fallback for crypto + PAXG gold
        val results = coroutineScope {
            binanceInstruments.filter { it.coinbaseId.isNotBlank() }.map { inst ->
                async {
                    try {
                        val tickerBody = executeGet("https://api.exchange.coinbase.com/products/${inst.coinbaseId}/ticker")
                        val statsBody = executeGet("https://api.exchange.coinbase.com/products/${inst.coinbaseId}/stats")
                        if (tickerBody != null) {
                            val tJson = JSONObject(tickerBody)
                            val price = tJson.optString("price").toDoubleOrNull() ?: return@async false
                            var open = price
                            var high = price
                            var low = price
                            var vol = tJson.optString("volume").toDoubleOrNull()?.times(price) ?: 0.0
                            if (statsBody != null) {
                                val sJson = JSONObject(statsBody)
                                open = sJson.optString("open").toDoubleOrNull() ?: price
                                high = sJson.optString("high").toDoubleOrNull() ?: price
                                low = sJson.optString("low").toDoubleOrNull() ?: price
                                vol = sJson.optString("volume").toDoubleOrNull()?.times(price) ?: vol
                            }
                            val change = price - open
                            val pct = if (open > 0.0) (change / open) * 100.0 else 0.0
                            updateInstrumentTickBySymbol(inst.symbol, price, change, pct, high, low, vol)
                            true
                        } else false
                    } catch (e: Exception) {
                        Log.w(TAG, "Coinbase fallback failed for ${inst.coinbaseId}: ${e.message}")
                        false
                    }
                }
            }.awaitAll()
        }
        return results.any { it }
    }

    private suspend fun fetchYahooTickers(): Boolean {
        val yahooInstruments = SupportedMarkets.defaultInstruments.filter { it.yahooSymbol.isNotBlank() }
        val results = coroutineScope {
            yahooInstruments.map { inst ->
                async {
                    fetchSingleYahooChart(inst, "15m", "1d", updateCandlesIfActive = false)
                }
            }.awaitAll()
        }
        return results.any { it }
    }

    private fun fetchSingleYahooChart(
        inst: MarketInstrument,
        interval: String,
        range: String,
        updateCandlesIfActive: Boolean
    ): Boolean {
        val candidates = listOfNotNull(
            inst.yahooSymbol.takeIf { it.isNotBlank() },
            inst.yahooFallbackSymbol.takeIf { it.isNotBlank() }
        )
        for (ticker in candidates) {
            val encodedTicker = URLEncoder.encode(ticker, "UTF-8")
            val urls = listOf(
                "https://query1.finance.yahoo.com/v8/finance/chart/$encodedTicker?interval=$interval&range=$range",
                "https://query2.finance.yahoo.com/v8/finance/chart/$encodedTicker?interval=$interval&range=$range"
            )
            for (url in urls) {
                try {
                    val body = executeYahooGet(url) ?: continue
                    val root = JSONObject(body)
                    val resultArr = root.optJSONObject("chart")?.optJSONArray("result") ?: continue
                    if (resultArr.length() == 0) continue
                    val resultObj = resultArr.getJSONObject(0)
                    val meta = resultObj.optJSONObject("meta") ?: continue

                    val price = meta.optDouble("regularMarketPrice", Double.NaN)
                        .takeIf { !it.isNaN() && it > 0.0 } ?: continue
                    val prevClose = meta.optDouble("chartPreviousClose", Double.NaN)
                        .takeIf { !it.isNaN() && it > 0.0 }
                        ?: meta.optDouble("previousClose", price).takeIf { !it.isNaN() && it > 0.0 }
                        ?: price
                    val high = meta.optDouble("regularMarketDayHigh", price).takeIf { !it.isNaN() && it > 0.0 } ?: price
                    val low = meta.optDouble("regularMarketDayLow", price).takeIf { !it.isNaN() && it > 0.0 } ?: price
                    val volShares = meta.optDouble("regularMarketVolume", 0.0).takeIf { !it.isNaN() } ?: 0.0
                    val volUsd = if (volShares > 0.0) volShares * price else 0.0

                    val change = price - prevClose
                    val pct = if (prevClose > 0.0) (change / prevClose) * 100.0 else 0.0

                    val parsedCandles = parseYahooCandles(resultObj)
                    val spark = parsedCandles.map { it.close }.takeLast(28)

                    updateInstrumentTickBySymbol(
                        symbol = inst.symbol,
                        lastPrice = price,
                        change24h = change,
                        changePct24h = pct,
                        high24h = high,
                        low24h = low,
                        volume24h = volUsd,
                        sparklineOverride = spark.takeIf { it.size >= 3 }
                    )

                    if (updateCandlesIfActive && _activeSymbol.value == inst.symbol && parsedCandles.isNotEmpty()) {
                        _candles.value = parsedCandles.takeLast(60)
                    }
                    return true
                } catch (e: Exception) {
                    Log.w(TAG, "Yahoo fetch failed ($ticker): ${e.message}")
                }
            }
        }
        return false
    }

    private fun parseYahooCandles(resultObj: JSONObject): List<Candle> {
        val timestamps = resultObj.optJSONArray("timestamp") ?: return emptyList()
        val quotes = resultObj.optJSONObject("indicators")?.optJSONArray("quote") ?: return emptyList()
        if (quotes.length() == 0) return emptyList()
        val quote = quotes.getJSONObject(0)
        val opens = quote.optJSONArray("open") ?: return emptyList()
        val highs = quote.optJSONArray("high") ?: return emptyList()
        val lows = quote.optJSONArray("low") ?: return emptyList()
        val closes = quote.optJSONArray("close") ?: return emptyList()
        val volumes = quote.optJSONArray("volume")

        val list = ArrayList<Candle>(timestamps.length())
        for (i in 0 until timestamps.length()) {
            val ts = timestamps.optLong(i, 0L)
            val o = opens.optDouble(i, Double.NaN)
            val h = highs.optDouble(i, Double.NaN)
            val l = lows.optDouble(i, Double.NaN)
            val c = closes.optDouble(i, Double.NaN)
            if (ts <= 0L || o.isNaN() || h.isNaN() || l.isNaN() || c.isNaN()) continue
            val v = volumes?.optDouble(i, 0.0)?.takeIf { !it.isNaN() } ?: 0.0
            list.add(Candle(ts * 1000L, o, h, l, c, v))
        }
        return list
    }

    private fun fetchCandlesRest(symbol: String, timeframe: Timeframe) {
        val inst = SupportedMarkets.defaultInstruments.firstOrNull { it.symbol == symbol } ?: return
        if (inst.binanceSymbol.isNotBlank()) {
            val endpoints = listOf(
                "https://data-api.binance.vision/api/v3/klines?symbol=${inst.binanceSymbol}&interval=${timeframe.binanceInterval}&limit=60",
                "https://api.binance.com/api/v3/klines?symbol=${inst.binanceSymbol}&interval=${timeframe.binanceInterval}&limit=60"
            )
            for (url in endpoints) {
                try {
                    val body = executeGet(url) ?: continue
                    val arr = JSONArray(body)
                    val parsed = ArrayList<Candle>(arr.length())
                    for (i in 0 until arr.length()) {
                        val row = arr.getJSONArray(i)
                        parsed.add(
                            Candle(
                                openTimeMs = row.getLong(0),
                                open = row.getString(1).toDouble(),
                                high = row.getString(2).toDouble(),
                                low = row.getString(3).toDouble(),
                                close = row.getString(4).toDouble(),
                                volume = row.getString(5).toDouble()
                            )
                        )
                    }
                    if (_activeSymbol.value == symbol && _activeTimeframe.value == timeframe && parsed.isNotEmpty()) {
                        _candles.value = parsed
                    }
                    return
                } catch (e: Exception) {
                    Log.w(TAG, "Candles REST failed on $url: ${e.message}")
                }
            }

            if (inst.coinbaseId.isNotBlank()) {
                try {
                    val cbUrl = "https://api.exchange.coinbase.com/products/${inst.coinbaseId}/candles?granularity=${timeframe.coinbaseGranularitySec}"
                    val body = executeGet(cbUrl)
                    if (body != null) {
                        val arr = JSONArray(body)
                        val parsed = ArrayList<Candle>()
                        val count = minOf(60, arr.length())
                        for (i in count - 1 downTo 0) {
                            val row = arr.getJSONArray(i)
                            parsed.add(
                                Candle(
                                    openTimeMs = row.getLong(0) * 1000L,
                                    low = row.getDouble(1),
                                    high = row.getDouble(2),
                                    open = row.getDouble(3),
                                    close = row.getDouble(4),
                                    volume = row.getDouble(5)
                                )
                            )
                        }
                        if (_activeSymbol.value == symbol && _activeTimeframe.value == timeframe && parsed.isNotEmpty()) {
                            _candles.value = parsed
                        }
                        return
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Coinbase candles fallback failed: ${e.message}")
                }
            }
        }

        if (inst.yahooSymbol.isNotBlank()) {
            fetchSingleYahooChart(inst, timeframe.yahooInterval, timeframe.yahooRange, updateCandlesIfActive = true)
        }
    }

    private fun fetchDepthAndTradesRest(symbol: String) {
        val inst = SupportedMarkets.defaultInstruments.firstOrNull { it.symbol == symbol } ?: return
        if (inst.binanceSymbol.isNotBlank()) {
            val depthEndpoints = listOf(
                "https://data-api.binance.vision/api/v3/depth?symbol=${inst.binanceSymbol}&limit=10",
                "https://api.binance.com/api/v3/depth?symbol=${inst.binanceSymbol}&limit=10"
            )
            for (url in depthEndpoints) {
                try {
                    val body = executeGet(url) ?: continue
                    val obj = JSONObject(body)
                    val bids = obj.optJSONArray("bids") ?: continue
                    val asks = obj.optJSONArray("asks") ?: continue
                    if (_activeSymbol.value == symbol) {
                        parseOrderBookArrays(bids, asks)
                    }
                    break
                } catch (e: Exception) {
                    Log.w(TAG, "Depth REST failed: ${e.message}")
                }
            }

            val tradeEndpoints = listOf(
                "https://data-api.binance.vision/api/v3/trades?symbol=${inst.binanceSymbol}&limit=20",
                "https://api.binance.com/api/v3/trades?symbol=${inst.binanceSymbol}&limit=20"
            )
            for (url in tradeEndpoints) {
                try {
                    val body = executeGet(url) ?: continue
                    val arr = JSONArray(body)
                    val list = ArrayList<LiveMarketTrade>(arr.length())
                    for (i in arr.length() - 1 downTo 0) {
                        val obj = arr.getJSONObject(i)
                        val price = obj.optString("price").toDoubleOrNull() ?: continue
                        val qty = obj.optString("qty").toDoubleOrNull() ?: continue
                        list.add(
                            LiveMarketTrade(
                                id = obj.optLong("id").toString(),
                                price = price,
                                quantity = qty,
                                isBuyerMaker = obj.optBoolean("isBuyerMaker", false),
                                timestampMs = obj.optLong("time", System.currentTimeMillis())
                            )
                        )
                    }
                    if (_activeSymbol.value == symbol && list.isNotEmpty()) {
                        _recentTrades.value = list
                    }
                    return
                } catch (e: Exception) {
                    Log.w(TAG, "Trades REST failed: ${e.message}")
                }
            }
        } else {
            // Build live spread depth ladder from Yahoo live quote for US/Intl shares & Silver
            val liveInst = _instruments.value.firstOrNull { it.symbol == symbol }
            val mid = liveInst?.lastPrice ?: 0.0
            if (mid > 0.0 && _activeSymbol.value == symbol) {
                val tick = if (mid >= 100.0) 0.05 else 0.01
                val bids = (1..8).map { i ->
                    val p = mid - (i * tick)
                    val q = (12 + i * 7).toDouble()
                    OrderBookLevel(p, q, p * q, (i / 8f).coerceIn(0.15f, 1f))
                }
                val asks = (1..8).map { i ->
                    val p = mid + (i * tick)
                    val q = (10 + i * 6).toDouble()
                    OrderBookLevel(p, q, p * q, (i / 8f).coerceIn(0.15f, 1f))
                }
                val spread = tick * 2
                _orderBook.value = OrderBookSnapshot(
                    bids = bids,
                    asks = asks,
                    spread = spread,
                    spreadPct = (spread / mid) * 100.0
                )
            }
        }
    }

    private fun parseOrderBookArrays(bidsArr: JSONArray, asksArr: JSONArray) {
        val rawBids = mutableListOf<Pair<Double, Double>>()
        for (i in 0 until minOf(10, bidsArr.length())) {
            val row = bidsArr.getJSONArray(i)
            val p = row.getString(0).toDoubleOrNull() ?: continue
            val q = row.getString(1).toDoubleOrNull() ?: continue
            rawBids.add(p to q)
        }

        val rawAsks = mutableListOf<Pair<Double, Double>>()
        for (i in 0 until minOf(10, asksArr.length())) {
            val row = asksArr.getJSONArray(i)
            val p = row.getString(0).toDoubleOrNull() ?: continue
            val q = row.getString(1).toDoubleOrNull() ?: continue
            rawAsks.add(p to q)
        }

        val maxBidQty = rawBids.maxOfOrNull { it.second }?.coerceAtLeast(0.0001) ?: 1.0
        val maxAskQty = rawAsks.maxOfOrNull { it.second }?.coerceAtLeast(0.0001) ?: 1.0
        val maxQty = maxOf(maxBidQty, maxAskQty)

        val bids = rawBids.map { (p, q) ->
            OrderBookLevel(
                price = p,
                quantity = q,
                total = p * q,
                depthRatio = (q / maxQty).toFloat().coerceIn(0.05f, 1f)
            )
        }
        val asks = rawAsks.map { (p, q) ->
            OrderBookLevel(
                price = p,
                quantity = q,
                total = p * q,
                depthRatio = (q / maxQty).toFloat().coerceIn(0.05f, 1f)
            )
        }

        val bestBid = bids.firstOrNull()?.price ?: 0.0
        val bestAsk = asks.firstOrNull()?.price ?: 0.0
        val spread = if (bestBid > 0 && bestAsk > 0) abs(bestAsk - bestBid) else 0.0
        val spreadPct = if (bestAsk > 0) (spread / bestAsk) * 100.0 else 0.0

        _orderBook.value = OrderBookSnapshot(
            bids = bids,
            asks = asks,
            spread = spread,
            spreadPct = spreadPct
        )
    }

    private fun updateInstrumentTickByBinance(
        binanceSymbol: String,
        lastPrice: Double,
        change24h: Double,
        changePct24h: Double,
        high24h: Double,
        low24h: Double,
        volume24h: Double
    ) {
        _instruments.update { list ->
            list.map { inst ->
                if (inst.binanceSymbol == binanceSymbol) {
                    if (inst.category == AssetCategory.COMMODITIES && inst.lastPrice > 0.0 && inst.yahooSymbol.isNotBlank()) {
                        return@map inst
                    }
                    val prev = if (inst.lastPrice > 0.0) inst.lastPrice else lastPrice
                    val nextSpark = (inst.sparkline + lastPrice).takeLast(28)
                    inst.copy(
                        previousPrice = prev,
                        lastPrice = lastPrice,
                        priceChange24h = change24h,
                        priceChangePct24h = changePct24h,
                        high24h = if (high24h > 0.0) high24h else inst.high24h,
                        low24h = if (low24h > 0.0) low24h else inst.low24h,
                        volume24h = if (volume24h > 0.0) volume24h else inst.volume24h,
                        sparkline = nextSpark,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                } else inst
            }
        }
    }

    private fun updateInstrumentTickBySymbol(
        symbol: String,
        lastPrice: Double,
        change24h: Double,
        changePct24h: Double,
        high24h: Double,
        low24h: Double,
        volume24h: Double,
        sparklineOverride: List<Double>? = null
    ) {
        _instruments.update { list ->
            list.map { inst ->
                if (inst.symbol == symbol) {
                    val prev = if (inst.lastPrice > 0.0) inst.lastPrice else lastPrice
                    val nextSpark = sparklineOverride ?: (inst.sparkline + lastPrice).takeLast(28)
                    inst.copy(
                        previousPrice = prev,
                        lastPrice = lastPrice,
                        priceChange24h = change24h,
                        priceChangePct24h = changePct24h,
                        high24h = if (high24h > 0.0) high24h else inst.high24h,
                        low24h = if (low24h > 0.0) low24h else inst.low24h,
                        volume24h = if (volume24h > 0.0) volume24h else inst.volume24h,
                        sparkline = nextSpark,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                } else inst
            }
        }
    }

    private fun updateLastCandleWithTick(price: Double) {
        _candles.update { list ->
            if (list.isEmpty()) return@update list
            val last = list.last()
            val updated = last.copy(
                close = price,
                high = maxOf(last.high, price),
                low = minOf(last.low, price)
            )
            list.dropLast(1) + updated
        }
    }

    private fun executeGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "DeltaaExchange-Android/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }

    private fun executeYahooGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }

    fun close() {
        pollerJob?.cancel()
        detailLoadJob?.cancel()
        tickerWebSocket?.cancel()
        detailWebSocket?.cancel()
        scope.cancel()
    }

    private companion object {
        const val TAG = "LiveMarketDataSource"
    }
}
