package com.prashantsachan.postureguard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.prashantsachan.postureguard.PostureService

class ScreenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return

        when (intent.action) {
            Intent.ACTION_SCREEN_ON -> {
                // Start your posture service when the screen turns on
                val serviceIntent = Intent(context, PostureService::class.java)
                context.startService(serviceIntent)
                Log.d("ScreenReceiver", "PostureService started on screen ON")
            }
            Intent.ACTION_SCREEN_OFF -> {
                // Optionally stop the service when the screen turns off
                val serviceIntent = Intent(context, PostureService::class.java)
                context.stopService(serviceIntent)
                Log.d("ScreenReceiver", "PostureService stopped on screen OFF")
            }
        }
    }
}
