package com.syntheticsignals.ai.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.syntheticsignals.ai.MainActivity
import com.syntheticsignals.ai.domain.model.SignalAction
import com.syntheticsignals.ai.domain.model.TradingSignal
import java.util.Locale

class SignalNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "synthetic_signals_alerts"
        const val CHANNEL_NAME = "Market Analysis Signals"
        const val EXTRA_SIGNAL_ID = "extra_signal_id"
    }

    init {
        createChannel()
    }

    private fun createChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when rule-based BUY or SELL analysis conditions align on followed markets."
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showSignalNotification(signal: TradingSignal) {
        if (signal.action == SignalAction.WAIT) return
        if (!hasNotificationPermission()) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SIGNAL_ID, signal.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            signal.signalKey.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val slText = signal.suggestedStopLoss?.let { String.format(Locale.US, "%.4f", it) } ?: "N/A"
        val tpText = signal.suggestedTakeProfit?.let { String.format(Locale.US, "%.4f", it) } ?: "N/A"
        val entryText = signal.entryReferencePrice?.let { String.format(Locale.US, "%.4f", it) } ?: "N/A"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle("${signal.action.name} Signal · ${signal.marketName}")
            .setContentText("${signal.strategy.displayName} (5m) · Entry $entryText · SL $slText · TP $tpText")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "${signal.strategy.displayName} (${signal.confidenceLabel})\nEntry Ref: $entryText | SL: $slText | TP: $tpText\n${signal.explanation}"
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(signal.signalKey.hashCode(), notification)
    }
}
