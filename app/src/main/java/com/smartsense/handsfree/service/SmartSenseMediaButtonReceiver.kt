package com.smartsense.handsfree.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.media.session.MediaButtonReceiver
import com.smartsense.handsfree.SmartSenseApp

/**
 * Receives hardware media button broadcasts from wired & Bluetooth earphones/TWS earbuds
 * and forwards them to SmartSense's active EarphoneController / ForegroundService.
 */
class SmartSenseMediaButtonReceiver : MediaButtonReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        if (Intent.ACTION_MEDIA_BUTTON != intent.action) {
            super.onReceive(context, intent)
            return
        }

        val app = context.applicationContext as? SmartSenseApp
        val enabled = app?.orchestrator?.uiState?.value?.settings?.earphone?.enabled ?: false
        if (!enabled) return

        val serviceIntent = Intent(context, SmartSenseForegroundService::class.java).apply {
            action = SmartSenseForegroundService.ACTION_MEDIA_BUTTON
            putExtra(Intent.EXTRA_INTENT, intent)
        }
        runCatching {
            ContextCompat.startForegroundService(context, serviceIntent)
        }.onFailure {
            app.orchestrator.earphoneController.handleMediaButtonIntent(intent)
        }
    }
}
