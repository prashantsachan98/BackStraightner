package com.prashantsachan.postureguard

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.prashantsachan.postureguard.data.PostureDataManager
import com.prashantsachan.postureguard.sensor.PostureScheduleHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PostureTileService : TileService() {
    private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val dataManager = PostureDataManager(applicationContext)
        tileScope.launch {
            val running = dataManager.serviceRunning.first()
            val pausedUntil = dataManager.pausedUntilMillis.first()
            val now = System.currentTimeMillis()
            val currentlyActive = running && !PostureScheduleHelper.isPaused(pausedUntil, now)

            if (currentlyActive) {
                // Pause for 30 minutes from the shade
                dataManager.setPausedUntilMillis(now + 30L * 60L * 1000L)
                sendServiceAction(PostureService.ACTION_PAUSE_30M)
            } else {
                // Resume monitoring
                dataManager.setServiceRunning(true)
                dataManager.setPausedUntilMillis(0L)
                sendServiceAction(PostureService.ACTION_RESUME)
            }
            refreshTile()
        }
    }

    private fun sendServiceAction(action: String) {
        val intent = Intent(applicationContext, PostureService::class.java).apply {
            this.action = action
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                applicationContext.startForegroundService(intent)
            } else {
                applicationContext.startService(intent)
            }
        } catch (e: Exception) {
            // Best-effort start from tile
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val dataManager = PostureDataManager(applicationContext)
        tileScope.launch {
            val running = dataManager.serviceRunning.first()
            val pausedUntil = dataManager.pausedUntilMillis.first()
            val remainingMin = PostureScheduleHelper.remainingPauseMinutes(
                pausedUntil,
                System.currentTimeMillis()
            )
            when {
                !running -> {
                    tile.state = Tile.STATE_INACTIVE
                    tile.label = "Posture Guard"
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = "Stopped"
                    }
                }
                remainingMin > 0 -> {
                    tile.state = Tile.STATE_INACTIVE
                    tile.label = "Posture Guard"
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = "Paused · ${remainingMin}m"
                    }
                }
                else -> {
                    tile.state = Tile.STATE_ACTIVE
                    tile.label = "Posture Guard"
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = "Active"
                    }
                }
            }
            tile.updateTile()
        }
    }

    override fun onDestroy() {
        tileScope.cancel()
        super.onDestroy()
    }
}
