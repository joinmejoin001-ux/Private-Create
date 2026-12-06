package com.syntheticsignals.ai.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.syntheticsignals.ai.domain.model.RequestedMarket
import com.syntheticsignals.ai.domain.model.TradingStrategy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "synthetic_signals_prefs")

data class UserSettings(
    val selectedMarketName: String = RequestedMarket.VOLATILITY_75.requestedName,
    val selectedStrategy: TradingStrategy = TradingStrategy.SCALPING,
    val notificationsEnabled: Boolean = false,
    val notifyBuySignals: Boolean = true,
    val notifySellSignals: Boolean = true,
    val followedMarkets: Set<String> = RequestedMarket.entries.map { it.requestedName }.toSet(),
    val lastNotifiedSignalKeys: Set<String> = emptySet(),
    val autoReconnectEnabled: Boolean = true,
    val showEmaOverlays: Boolean = true
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val SELECTED_MARKET = stringPreferencesKey("selected_market")
        val SELECTED_STRATEGY = stringPreferencesKey("selected_strategy")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFY_BUY = booleanPreferencesKey("notify_buy")
        val NOTIFY_SELL = booleanPreferencesKey("notify_sell")
        val FOLLOWED_MARKETS = stringSetPreferencesKey("followed_markets")
        val LAST_NOTIFIED_KEYS = stringSetPreferencesKey("last_notified_keys")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val SHOW_EMA = booleanPreferencesKey("show_ema")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val defaultMarkets = RequestedMarket.entries.map { it.requestedName }.toSet()
        UserSettings(
            selectedMarketName = prefs[Keys.SELECTED_MARKET] ?: RequestedMarket.VOLATILITY_75.requestedName,
            selectedStrategy = prefs[Keys.SELECTED_STRATEGY]?.let {
                runCatching { TradingStrategy.valueOf(it) }.getOrNull()
            } ?: TradingStrategy.SCALPING,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            notifyBuySignals = prefs[Keys.NOTIFY_BUY] ?: true,
            notifySellSignals = prefs[Keys.NOTIFY_SELL] ?: true,
            followedMarkets = prefs[Keys.FOLLOWED_MARKETS] ?: defaultMarkets,
            lastNotifiedSignalKeys = prefs[Keys.LAST_NOTIFIED_KEYS] ?: emptySet(),
            autoReconnectEnabled = prefs[Keys.AUTO_RECONNECT] ?: true,
            showEmaOverlays = prefs[Keys.SHOW_EMA] ?: true
        )
    }

    suspend fun setSelectedMarket(marketName: String) {
        context.dataStore.edit { it[Keys.SELECTED_MARKET] = marketName }
    }

    suspend fun setSelectedStrategy(strategy: TradingStrategy) {
        context.dataStore.edit { it[Keys.SELECTED_STRATEGY] = strategy.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setNotifyBuy(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_BUY] = enabled }
    }

    suspend fun setNotifySell(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_SELL] = enabled }
    }

    suspend fun toggleFollowedMarket(marketName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FOLLOWED_MARKETS]?.toMutableSet()
                ?: RequestedMarket.entries.map { it.requestedName }.toMutableSet()
            if (current.contains(marketName)) current.remove(marketName) else current.add(marketName)
            prefs[Keys.FOLLOWED_MARKETS] = current
        }
    }

    suspend fun recordNotifiedSignalKey(signalKey: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.LAST_NOTIFIED_KEYS] ?: emptySet()).toMutableList()
            current.add(signalKey)
            prefs[Keys.LAST_NOTIFIED_KEYS] = current.takeLast(100).toSet()
        }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setShowEmaOverlays(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_EMA] = enabled }
    }
}
