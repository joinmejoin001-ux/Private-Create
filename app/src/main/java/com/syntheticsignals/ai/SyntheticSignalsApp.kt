package com.syntheticsignals.ai

import android.app.Application
import com.syntheticsignals.ai.data.local.AppDatabase
import com.syntheticsignals.ai.data.preferences.SettingsRepository
import com.syntheticsignals.ai.data.remote.DerivWebSocketClient
import com.syntheticsignals.ai.data.repository.MarketRepository
import com.syntheticsignals.ai.notifications.SignalNotificationHelper

class SyntheticSignalsApp : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var notificationHelper: SignalNotificationHelper
        private set
    lateinit var marketRepository: MarketRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        settingsRepository = SettingsRepository(this)
        notificationHelper = SignalNotificationHelper(this)
        marketRepository = MarketRepository(
            wsClient = DerivWebSocketClient(),
            signalDao = database.signalDao(),
            settingsRepository = settingsRepository,
            notificationHelper = notificationHelper
        )
    }
}
