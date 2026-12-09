package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Re-schedules WorkManager background notification sync after device reboot or app update
 * so both signed-in and Guest-mode users continue receiving Admin updates even before reopening the app.
 */
class BulletinBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == ACTION_QUICKBOOT_POWERON ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val appContext = context.applicationContext
            PedomanDailyScheduler.ensureScheduled(appContext)
            BulletinNotificationManager.ensureNotificationChannel(appContext)
            if (BulletinNotificationManager.isMasterPushEnabled(appContext) &&
                !BulletinNotificationManager.hasUserOptedOut(appContext)
            ) {
                BulletinNotificationManager.scheduleBackgroundSync(appContext)
                BulletinNotificationManager.triggerImmediateBackgroundSync(appContext, delaySeconds = 5L)
            }
        }
    }

    private companion object {
        const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    }
}
