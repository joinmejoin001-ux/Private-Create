package com.syntheticsignals.ai.data.repository

import com.syntheticsignals.ai.data.local.SignalDao
import com.syntheticsignals.ai.data.local.SignalEntity
import com.syntheticsignals.ai.data.preferences.SettingsRepository
import com.syntheticsignals.ai.data.preferences.UserSettings
import com.syntheticsignals.ai.data.remote.DerivWebSocketClient
import com.syntheticsignals.ai.data.remote.DerivWsEvent
import com.syntheticsignals.ai.domain.analysis.SignalEngine
import com.syntheticsignals.ai.domain.analysis.SignalEvaluator
import com.syntheticsignals.ai.domain.model.Candle
import com.syntheticsignals.ai.domain.model.ConnectionTelemetry
import com.syntheticsignals.ai.domain.model.MarketPerformance
import com.syntheticsignals.ai.domain.model.MarketSymbol
import com.syntheticsignals.ai.domain.model.PerformanceSummary
import com.syntheticsignals.ai.domain.model.RequestedMarket
import com.syntheticsignals.ai.domain.model.SignalAction
import com.syntheticsignals.ai.domain.model.SignalOutcome
import com.syntheticsignals.ai.domain.model.StrategyPerformance
import com.syntheticsignals.ai.domain.model.TradingSignal
import com.syntheticsignals.ai.domain.model.TradingStrategy
import com.syntheticsignals.ai.notifications.SignalNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MarketRepository(
    private val wsClient: DerivWebSocketClient,
    private val signalDao: SignalDao,
    private val settingsRepository: SettingsRepository,
    private val notificationHelper: SignalNotificationHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _markets = MutableStateFlow(
        RequestedMarket.entries.map {
            MarketSymbol(
                requestedMarket = it,
                resolvedSymbol = null,
                resolvedDisplayName = null,
                isAvailable = false,
                unavailableReason = "Awaiting Deriv active_symbols response",
                pipSize = 0.01,
                decimals = 2
            )
        }
    )
    val markets: StateFlow<List<MarketSymbol>> = _markets.asStateFlow()

    private val _candles = MutableStateFlow<List<Candle>>(emptyList())
    val candles: StateFlow<List<Candle>> = _candles.asStateFlow()

    private val _currentSignal = MutableStateFlow<TradingSignal?>(null)
    val currentSignal: StateFlow<TradingSignal?> = _currentSignal.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    val telemetry: StateFlow<ConnectionTelemetry> = wsClient.telemetry
    val settingsFlow: Flow<UserSettings> = settingsRepository.settingsFlow

    val allSignalsFlow: Flow<List<TradingSignal>> =
        signalDao.observeAllSignals().map { list -> list.map { it.toDomain() } }

    val performanceSummaryFlow: Flow<PerformanceSummary> = allSignalsFlow.map { signals ->
        computePerformanceSummary(signals)
    }

    init {
        observeWsEvents()
    }

    fun startLiveFeed() {
        wsClient.connect()
    }

    fun stopLiveFeed() {
        wsClient.unsubscribeAllTicks()
        wsClient.disconnect()
    }

    fun selectMarket(marketName: String) {
        scope.launch {
            settingsRepository.setSelectedMarket(marketName)
            val target = _markets.value.firstOrNull { it.requestedMarket.requestedName == marketName }
            val sym = target?.resolvedSymbol
            if (target?.isAvailable == true && sym != null) {
                _candles.value = emptyList()
                _currentSignal.value = null
                wsClient.requestCandlesHistory(sym)
                wsClient.subscribeTicks(sym)
            } else {
                wsClient.unsubscribeAllTicks()
                _candles.value = emptyList()
                _currentSignal.value = null
            }
        }
    }

    fun selectStrategy(strategy: TradingStrategy) {
        scope.launch {
            settingsRepository.setSelectedStrategy(strategy)
            recomputeCurrentSignal()
        }
    }

    fun observeSignalById(id: Long): Flow<TradingSignal?> =
        signalDao.observeSignalById(id).map { it?.toDomain() }

    suspend fun clearHistory() {
        signalDao.clearAll()
    }

    private fun observeWsEvents() {
        scope.launch {
            wsClient.events.collect { event ->
                when (event) {
                    is DerivWsEvent.ActiveSymbolsLoaded -> {
                        val prevByReq = _markets.value.associateBy { it.requestedMarket }
                        _markets.value = event.markets.map { m ->
                            val prev = prevByReq[m.requestedMarket]
                            m.copy(
                                lastPrice = prev?.lastPrice,
                                previousPrice = prev?.previousPrice,
                                lastTickEpochSec = prev?.lastTickEpochSec
                            )
                        }
                        val settings = settingsRepository.settingsFlow.first()
                        val selected = _markets.value.firstOrNull {
                            it.requestedMarket.requestedName == settings.selectedMarketName
                        } ?: _markets.value.firstOrNull { it.isAvailable }
                        selected?.resolvedSymbol?.let { sym ->
                            if (selected.isAvailable) {
                                wsClient.requestCandlesHistory(sym)
                                wsClient.subscribeTicks(sym)
                            }
                        }
                    }

                    is DerivWsEvent.CandlesHistoryLoaded -> {
                        val settings = settingsRepository.settingsFlow.first()
                        val selected = _markets.value.firstOrNull {
                            it.requestedMarket.requestedName == settings.selectedMarketName
                        }
                        if (selected?.resolvedSymbol == event.symbol) {
                            _candles.value = event.candles
                            evaluatePendingSignals(event.symbol, event.candles)
                            recomputeCurrentSignal()
                        }
                    }

                    is DerivWsEvent.TickReceived -> {
                        updateMarketPrice(event.symbol, event.quote, event.epochSeconds)
                        val settings = settingsRepository.settingsFlow.first()
                        val selected = _markets.value.firstOrNull {
                            it.requestedMarket.requestedName == settings.selectedMarketName
                        }
                        if (selected?.resolvedSymbol == event.symbol) {
                            mergeTickInto5mCandle(event.quote, event.epochSeconds)
                            evaluatePendingSignals(event.symbol, _candles.value)
                            recomputeCurrentSignal()
                        }
                    }

                    is DerivWsEvent.ApiError -> {
                        _lastError.value = event.message
                    }
                }
            }
        }
    }

    private fun updateMarketPrice(symbol: String, quote: Double, epochSeconds: Long) {
        _markets.value = _markets.value.map { m ->
            if (m.resolvedSymbol == symbol) {
                m.copy(
                    previousPrice = m.lastPrice ?: quote,
                    lastPrice = quote,
                    lastTickEpochSec = epochSeconds
                )
            } else m
        }
    }

    private fun mergeTickInto5mCandle(quote: Double, epochSeconds: Long) {
        val bucketEpoch = (epochSeconds / 300L) * 300L
        val list = _candles.value.toMutableList()
        if (list.isEmpty()) {
            list.add(Candle(bucketEpoch, quote, quote, quote, quote))
            _candles.value = list
            return
        }
        val last = list.last()
        if (last.epochSeconds == bucketEpoch) {
            list[list.lastIndex] = last.copy(
                high = maxOf(last.high, quote),
                low = minOf(last.low, quote),
                close = quote
            )
        } else if (bucketEpoch > last.epochSeconds) {
            list.add(Candle(bucketEpoch, quote, quote, quote, quote))
            if (list.size > 160) {
                list.removeAt(0)
            }
        }
        _candles.value = list
    }

    private suspend fun recomputeCurrentSignal() {
        val settings = settingsRepository.settingsFlow.first()
        val selected = _markets.value.firstOrNull {
            it.requestedMarket.requestedName == settings.selectedMarketName
        } ?: return
        val symbol = selected.resolvedSymbol ?: return
        val candleList = _candles.value
        val livePrice = selected.lastPrice ?: candleList.lastOrNull()?.close ?: return

        val signal = SignalEngine.analyze(
            marketName = selected.requestedMarket.requestedName,
            symbol = symbol,
            candles = candleList,
            livePrice = livePrice,
            strategy = settings.selectedStrategy,
            decimals = selected.decimals
        ) ?: return

        _currentSignal.value = signal

        if (signal.action == SignalAction.BUY || signal.action == SignalAction.SELL) {
            val insertedId = signalDao.insertIgnore(SignalEntity.fromDomain(signal))
            if (insertedId > 0L) {
                val persisted = signal.copy(id = insertedId)
                maybeSendNotification(persisted, settings)
            }
        }
    }

    private suspend fun maybeSendNotification(signal: TradingSignal, settings: UserSettings) {
        if (!settings.notificationsEnabled) return
        if (!settings.followedMarkets.contains(signal.marketName)) return
        if (signal.action == SignalAction.BUY && !settings.notifyBuySignals) return
        if (signal.action == SignalAction.SELL && !settings.notifySellSignals) return
        if (settings.lastNotifiedSignalKeys.contains(signal.signalKey)) return

        notificationHelper.showSignalNotification(signal)
        settingsRepository.recordNotifiedSignalKey(signal.signalKey)
    }

    private suspend fun evaluatePendingSignals(symbol: String, candles: List<Candle>) {
        if (candles.isEmpty()) return
        val pending = signalDao.getPendingSignalsForSymbol(symbol)
        for (entity in pending) {
            val domain = entity.toDomain()
            val result = SignalEvaluator.evaluateAgainstCandles(domain, candles)
            if (result != null) {
                signalDao.updateOutcome(
                    id = entity.id,
                    outcome = result.outcome.name,
                    evaluatedAtEpochMs = result.evaluatedAtEpochMs,
                    note = result.note
                )
            }
        }
    }

    private fun computePerformanceSummary(signals: List<TradingSignal>): PerformanceSummary {
        val actionable = signals.filter { it.action == SignalAction.BUY || it.action == SignalAction.SELL }
        val wins = actionable.count { it.outcome == SignalOutcome.WIN }
        val losses = actionable.count { it.outcome == SignalOutcome.LOSS }
        val ambiguous = actionable.count { it.outcome == SignalOutcome.AMBIGUOUS }
        val unresolvedOrExpired = actionable.count {
            it.outcome == SignalOutcome.PENDING || it.outcome == SignalOutcome.EXPIRED
        }
        val decisive = wins + losses
        val winRate = if (decisive > 0) (wins.toDouble() / decisive.toDouble()) * 100.0 else null

        val byMarket = actionable.groupBy { it.marketName }.map { (marketName, list) ->
            MarketPerformance(
                marketName = marketName,
                totalSignals = list.size,
                wins = list.count { it.outcome == SignalOutcome.WIN },
                losses = list.count { it.outcome == SignalOutcome.LOSS },
                ambiguous = list.count { it.outcome == SignalOutcome.AMBIGUOUS },
                expired = list.count { it.outcome == SignalOutcome.EXPIRED },
                pending = list.count { it.outcome == SignalOutcome.PENDING }
            )
        }.sortedByDescending { it.totalSignals }

        val byStrategy = TradingStrategy.entries.map { strategy ->
            val list = actionable.filter { it.strategy == strategy }
            StrategyPerformance(
                strategy = strategy,
                totalSignals = list.size,
                wins = list.count { it.outcome == SignalOutcome.WIN },
                losses = list.count { it.outcome == SignalOutcome.LOSS },
                ambiguous = list.count { it.outcome == SignalOutcome.AMBIGUOUS },
                expired = list.count { it.outcome == SignalOutcome.EXPIRED },
                pending = list.count { it.outcome == SignalOutcome.PENDING }
            )
        }

        return PerformanceSummary(
            totalActionableSignals = actionable.size,
            buySignals = actionable.count { it.action == SignalAction.BUY },
            sellSignals = actionable.count { it.action == SignalAction.SELL },
            winningSignals = wins,
            losingSignals = losses,
            ambiguousSignals = ambiguous,
            unresolvedOrExpiredSignals = unresolvedOrExpired,
            winRatePercent = winRate,
            byMarket = byMarket,
            byStrategy = byStrategy
        )
    }
}
