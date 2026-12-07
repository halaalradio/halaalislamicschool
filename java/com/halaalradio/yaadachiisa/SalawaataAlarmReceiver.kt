package com.halaalradio.yaadachiisa

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager

class SalawaataAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val action = intent?.action.orEmpty()

        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            try {
                YaadachiisaSalawaataa.scheduleEvery20Minutes(appContext, showToast = false)
            } catch (_: Exception) {
            }
            return
        }

        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "HalaalRadio:SalawaataWakeLock"
        )?.apply {
            setReferenceCounted(false)
            acquire(30_000L)
        }

        try {
            YaadachiisaSalawaataa.playSalawatAudio(appContext)
        } catch (_: Exception) {
        } finally {
            try {
                YaadachiisaSalawaataa.scheduleEvery20Minutes(appContext, showToast = false)
            } catch (_: Exception) {
            }
            try {
                if (wakeLock?.isHeld == true) {
                    wakeLock.release()
                }
            } catch (_: Exception) {
            }
        }
    }
}
