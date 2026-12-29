package com.smartsense.handsfree.service

import android.content.Context
import android.content.Intent
import androidx.media.session.MediaButtonReceiver
import com.smartsense.handsfree.SmartSenseApp

/**
 * Receives hardware media button broadcasts from wired & Bluetooth earphones/TWS earbuds.
 * Dispatches synchronously into EarphoneController to avoid Android 12+ foreground-service
 * startup delays or ForegroundServiceStartNotAllowedException.
 */
class SmartSenseMediaButtonReceiver : MediaButtonReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        if (Intent.ACTION_MEDIA_BUTTON != intent.action) {
            super.onReceive(context, intent)
            return
        }

        val app = context.applicationContext as? SmartSenseApp ?: return
        val enabled = app.orchestrator.uiState.value.settings.earphone.enabled
        if (!enabled) return

        // Handle synchronously immediately!
        app.orchestrator.earphoneController.handleMediaButtonIntent(intent)
    }
}
