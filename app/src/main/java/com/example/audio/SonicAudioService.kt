package com.example.audio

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
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.SonicAppContainer
import com.example.model.EqState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persistent Foreground Service keeping Sonic31's system-wide DynamicsProcessing
 * equalizer active in the background when the app is closed or screen is off.
 */
class SonicAudioService : Service() {

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        val container = SonicAppContainer.getInstance(applicationContext)
        container.audioEngine.initialize()
        val saved = container.preferences.loadEqState()
        container.audioEngine.applyState(saved)
        _isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val container = SonicAppContainer.getInstance(applicationContext)
        when (intent?.action) {
            ACTION_TOGGLE_ENABLED -> {
                val current = container.preferences.loadEqState()
                val updated = current.copy(isEnabled = !current.isEnabled)
                container.preferences.saveEqState(updated)
                container.audioEngine.applyState(updated)
                container.notifyExternalStateChange(updated)
                updateNotification(updated)
            }
            ACTION_STOP -> {
                val current = container.preferences.loadEqState()
                container.audioEngine.applyState(current.copy(isEnabled = false))
                _isRunning.value = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE_NOTIFICATION -> {
                val current = container.preferences.loadEqState()
                container.audioEngine.applyState(current)
                promoteToForeground(current)
            }
            else -> {
                val current = container.preferences.loadEqState()
                container.audioEngine.applyState(current)
                promoteToForeground(current)
            }
        }
        return START_STICKY
    }

    private fun promoteToForeground(state: EqState) {
        val notification = buildNotification(state)
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
        _isRunning.value = true
    }

    private fun updateNotification(state: EqState) {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, buildNotification(state))
    }

    private fun buildNotification(state: EqState): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = Intent(this, SonicAudioService::class.java).apply {
            action = ACTION_TOGGLE_ENABLED
        }
        val togglePendingIntent = PendingIntent.getService(
            this,
            1,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, SonicAudioService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = if (state.isEnabled) {
            "Active · ${state.activePresetName}${if (state.spatialEnabled) " · Spatial" else ""}"
        } else {
            "Bypassed · ${state.activePresetName}"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_eq_notification)
            .setContentTitle("Sonic31 Equalizer")
            .setContentText(statusText)
            .setSubText("31-Band Global Mix")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_eq_notification,
                if (state.isEnabled) "Bypass" else "Enable",
                togglePendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop",
                stopPendingIntent
            )
            .build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Sonic31 Background Equalizer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps system-wide 31-band audio processing active in the background"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        _isRunning.value = false
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "sonic31_audio_service"
        const val NOTIFICATION_ID = 3101
        const val ACTION_START = "com.example.action.START_EQ"
        const val ACTION_UPDATE_NOTIFICATION = "com.example.action.UPDATE_EQ"
        const val ACTION_TOGGLE_ENABLED = "com.example.action.TOGGLE_EQ"
        const val ACTION_STOP = "com.example.action.STOP_EQ"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, SonicAudioService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun updateNotification(context: Context) {
            if (!_isRunning.value) return
            val intent = Intent(context, SonicAudioService::class.java).apply {
                action = ACTION_UPDATE_NOTIFICATION
            }
            runCatching { context.startService(intent) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, SonicAudioService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
