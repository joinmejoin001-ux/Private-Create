package com.syntheticsignals.ai.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.syntheticsignals.ai.SyntheticSignalsApp
import com.syntheticsignals.ai.data.preferences.UserSettings
import com.syntheticsignals.ai.domain.model.Candle
import com.syntheticsignals.ai.domain.model.ConnectionTelemetry
import com.syntheticsignals.ai.domain.model.MarketSymbol
import com.syntheticsignals.ai.domain.model.PerformanceSummary
import com.syntheticsignals.ai.domain.model.TradingSignal
import com.syntheticsignals.ai.domain.model.TradingStrategy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val markets: List<MarketSymbol> = emptyList(),
    val selectedMarket: MarketSymbol? = null,
    val candles: List<Candle> = emptyList(),
    val currentSignal: TradingSignal? = null,
    val recentSignals: List<TradingSignal> = emptyList(),
    val performance: PerformanceSummary = PerformanceSummary(),
    val telemetry: ConnectionTelemetry = ConnectionTelemetry(),
    val settings: UserSettings = UserSettings(),
    val lastError: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SyntheticSignalsApp
    private val repository = app.marketRepository
    private val settingsRepo = app.settingsRepository
    val notificationHelper = app.notificationHelper

    val uiState: StateFlow<MainUiState> = combine(
        repository.markets,
        repository.candles,
        repository.currentSignal,
        repository.allSignalsFlow,
        repository.performanceSummaryFlow,
        repository.telemetry,
        repository.settingsFlow,
        repository.lastError
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val markets = values[0] as List<MarketSymbol>
        @Suppress("UNCHECKED_CAST")
        val candles = values[1] as List<Candle>
        val currentSignal = values[2] as TradingSignal?
        @Suppress("UNCHECKED_CAST")
        val allSignals = values[3] as List<TradingSignal>
        val perf = values[4] as PerformanceSummary
        val telemetry = values[5] as ConnectionTelemetry
        val settings = values[6] as UserSettings
        val lastError = values[7] as String?

        val selected = markets.firstOrNull {
            it.requestedMarket.requestedName == settings.selectedMarketName
        } ?: markets.firstOrNull()

        MainUiState(
            markets = markets,
            selectedMarket = selected,
            candles = candles,
            currentSignal = currentSignal,
            recentSignals = allSignals,
            performance = perf,
            telemetry = telemetry,
            settings = settings,
            lastError = lastError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    fun startFeed() {
        repository.startLiveFeed()
    }

    fun stopFeed() {
        repository.stopLiveFeed()
    }

    fun selectMarket(marketName: String) {
        repository.selectMarket(marketName)
    }

    fun selectStrategy(strategy: TradingStrategy) {
        repository.selectStrategy(strategy)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setNotificationsEnabled(enabled) }
    }

    fun setNotifyBuy(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setNotifyBuy(enabled) }
    }

    fun setNotifySell(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setNotifySell(enabled) }
    }

    fun toggleFollowedMarket(marketName: String) {
        viewModelScope.launch { settingsRepo.toggleFollowedMarket(marketName) }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoReconnect(enabled) }
    }

    fun setShowEmaOverlays(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setShowEmaOverlays(enabled) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun observeSignalById(id: Long): Flow<TradingSignal?> = repository.observeSignalById(id)
}
