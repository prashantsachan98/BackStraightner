package com.prashantsachan.postureguard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.prashantsachan.postureguard.data.PostureDataManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON" ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val dataManager = PostureDataManager(appContext)
                    dataManager.updateStreak()

                    if (dataManager.eveningSummaryEnabled.first()) {
                        EveningSummaryReceiver.schedule(appContext)
                    }

                    if (dataManager.serviceRunning.first()) {
                        val serviceIntent = Intent(appContext, PostureService::class.java)
                        try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                appContext.startForegroundService(serviceIntent)
                            } else {
                                appContext.startService(serviceIntent)
                            }
                        } catch (e: Exception) {
                            // Some OEM ROMs / Android versions restrict FGS auto-start after boot.
                            // Fall back to a gentle one-tap notification so monitoring isn't silently lost.
                            postResumeNotification(appContext)
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private fun postResumeNotification(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "posture_channel",
                "Posture Monitoring",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Monitoring device orientation for posture"
                setShowBadge(false)
                enableVibration(false)
                enableLights(false)
            }
            manager.createNotificationChannel(channel)
        }

        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, "posture_channel")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Posture Guard paused after restart")
            .setContentText("Tap to resume posture monitoring")
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setSilent(true)
            .build()

        manager.notify(3, notification)
    }
}
