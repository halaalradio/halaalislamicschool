package com.halaalradio.app.prayer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.content.ContextCompat

class PrayerAlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "PrayerAlarmReceiver"
        private const val RECEIVER_WAKELOCK_TIMEOUT_MS = 10_000L

        const val ACTION_ADHAN = "com.halaalradio.app.ACTION_ADHAN"
        const val ACTION_REMINDER = "com.halaalradio.app.ACTION_REMINDER"
        const val ACTION_IQAMA = "com.halaalradio.app.ACTION_IQAMA"
        const val ACTION_ZIKR = "com.halaalradio.app.ACTION_ZIKR"
        const val ACTION_STOP = "com.halaalradio.app.ACTION_STOP"

        const val EXTRA_ACTION = "extra_action"
        const val EXTRA_PRAYER = "extra_prayer"
        const val EXTRA_RES = "extra_res"
        const val EXTRA_ASSET = "extra_asset"

        fun stopAdhanService(context: Context) {
            val appContext = context.applicationContext
            val serviceIntent = Intent(appContext, AdhanService::class.java)

            try {
                if (AdhanService.isAudioPlaying) {
                    val stopIntent = Intent(appContext, AdhanService::class.java).apply {
                        action = ACTION_STOP
                        putExtra(EXTRA_ACTION, ACTION_STOP)
                    }
                    ContextCompat.startForegroundService(appContext, stopIntent)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Could not start foreground service to stop AdhanService", e)
            }

            try {
                appContext.stopService(serviceIntent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to stop AdhanService", e)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return

        val appContext = context.applicationContext
        val action = intent.getStringExtra(EXTRA_ACTION)
            ?: intent.action
            ?: return

        if (action == ACTION_STOP) {
            stopAdhanService(appContext)
            return
        }

        if (action == ACTION_ADHAN && !AdhanController.isEnabled(appContext)) {
            Log.d(TAG, "Adhan is disabled; skipping action=$action")
            return
        }

        val serviceIntent = Intent(appContext, AdhanService::class.java).apply {
            putExtra(EXTRA_ACTION, action)
            putExtra(EXTRA_PRAYER, intent.getStringExtra(EXTRA_PRAYER).orEmpty())
            putExtra(EXTRA_RES, intent.getIntExtra(EXTRA_RES, 0))
            putExtra(EXTRA_ASSET, intent.getStringExtra(EXTRA_ASSET).orEmpty())
        }

        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "HalaalRadio:PrayerAlarmWakeLock"
        )?.apply {
            setReferenceCounted(false)
        }

        try {
            wakeLock?.acquire(RECEIVER_WAKELOCK_TIMEOUT_MS)
            ContextCompat.startForegroundService(appContext, serviceIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start AdhanService for action=$action", e)
        } finally {
            if (wakeLock?.isHeld == true) {
                try {
                    wakeLock.release()
                } catch (_: Exception) {
                }
            }
        }
    }
}
