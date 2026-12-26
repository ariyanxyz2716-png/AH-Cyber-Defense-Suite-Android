package com.ahcyberdefense.suite.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ahcyberdefense.suite.AHCyberDefenseApp
import com.ahcyberdefense.suite.MainActivity
import com.ahcyberdefense.suite.R
import com.ahcyberdefense.suite.domain.model.ExecutionEngineState
import com.ahcyberdefense.suite.domain.model.ExecutionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground service for user-initiated recurring Website Security monitoring.
 * Respects Android 14+ foreground service types (dataSync) and prevents duplicate instances.
 */
class CyberDefenseForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val app = application as AHCyberDefenseApp
        serviceScope.launch {
            app.executionEngine.state.collectLatest { state ->
                if (state.isActive) {
                    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    manager.notify(NOTIFICATION_ID, buildNotification(state))
                } else if (state.status == ExecutionStatus.IDLE) {
                    stopForegroundAndSelf()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as AHCyberDefenseApp
        when (intent?.action) {
            ACTION_START -> {
                val initial = app.executionEngine.state.value
                promoteToForeground(buildNotification(initial))
            }
            ACTION_PAUSE -> {
                serviceScope.launch { app.executionEngine.pause() }
            }
            ACTION_RESUME -> {
                serviceScope.launch { app.executionEngine.resume() }
            }
            ACTION_STOP -> {
                serviceScope.launch {
                    app.executionEngine.stop("Stopped from notification")
                    stopForegroundAndSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun promoteToForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundAndSelf() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(state: ExecutionEngineState): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, CyberDefenseForegroundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle("AH Cyber Defense Engine • ${state.status.label}")
            .setContentText(
                "Cycle #${state.cycleCount} • ${state.intervalSeconds}s interval" +
                    if (state.activeTarget.isNotBlank()) " • ${state.activeTarget}" else ""
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)

        if (state.isRunning) {
            val pauseIntent = PendingIntent.getService(
                this,
                1,
                Intent(this, CyberDefenseForegroundService::class.java).setAction(ACTION_PAUSE),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder.addAction(0, getString(R.string.action_pause), pauseIntent)
        } else if (state.isPaused) {
            val resumeIntent = PendingIntent.getService(
                this,
                2,
                Intent(this, CyberDefenseForegroundService::class.java).setAction(ACTION_RESUME),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder.addAction(0, getString(R.string.action_resume), resumeIntent)
        }

        builder.addAction(0, getString(R.string.action_stop), stopIntent)
        return builder.build()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "ah_cyber_defense_engine_channel"
        private const val NOTIFICATION_ID = 4101
        const val ACTION_START = "com.ahcyberdefense.suite.action.START"
        const val ACTION_PAUSE = "com.ahcyberdefense.suite.action.PAUSE"
        const val ACTION_RESUME = "com.ahcyberdefense.suite.action.RESUME"
        const val ACTION_STOP = "com.ahcyberdefense.suite.action.STOP"

        fun start(context: Context) {
            val intent = Intent(context, CyberDefenseForegroundService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, CyberDefenseForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }
}
