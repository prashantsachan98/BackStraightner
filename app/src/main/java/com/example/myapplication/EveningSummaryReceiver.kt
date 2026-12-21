package com.prashantsachan.postureguard

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.prashantsachan.postureguard.data.PostureDataManager
import com.prashantsachan.postureguard.sensor.PostureScheduleHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class EveningSummaryReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val dataManager = PostureDataManager(appContext)
                if (!dataManager.eveningSummaryEnabled.first()) {
                    return@launch
                }
                dataManager.updateStreak()
                val todayWarnings = dataManager.todayWarnings.first()
                val dailyGoal = dataManager.dailyGoal.first()
                val streak = dataManager.streakDays.first()

                showSummaryNotification(appContext, todayWarnings, dailyGoal, streak)
                schedule(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showSummaryNotification(
        context: Context,
        todayWarnings: Int,
        dailyGoal: Int,
        streakDays: Int
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daily Summary",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Calm daily posture summary"
                setShowBadge(false)
                enableVibration(false)
                enableLights(false)
            }
            manager.createNotificationChannel(channel)
        }

        val openIntent = PendingIntent.getActivity(
            context,
            20,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = when {
            todayWarnings == 0 -> "Perfect posture day"
            todayWarnings <= dailyGoal -> "Daily goal met"
            else -> "Evening posture check-in"
        }
        val body = when {
            todayWarnings == 0 -> "0 warnings today · ${streakDays}d streak"
            todayWarnings <= dailyGoal -> "$todayWarnings / $dailyGoal warnings today"
            else -> "$todayWarnings warnings today (goal: $dailyGoal)"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setSilent(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val CHANNEL_ID = "posture_summary_channel"
        private const val NOTIFICATION_ID = 2
        private const val REQUEST_CODE = 200

        fun schedule(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val triggerAt = PostureScheduleHelper.nextEveningSummaryMillis(System.currentTimeMillis())
            val pendingIntent = buildPendingIntent(context)
            // Use inexact RTC (non-wakeup) to avoid waking the device from Doze
            alarmManager.set(AlarmManager.RTC, triggerAt, pendingIntent)
        }

        fun cancel(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(buildPendingIntent(context))
        }

        private fun buildPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, EveningSummaryReceiver::class.java)
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
    }
}
