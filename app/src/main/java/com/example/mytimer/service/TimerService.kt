package com.example.mytimer.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.mytimer.MainActivity
import com.example.mytimer.R
import com.example.mytimer.utils.SoundManager
import com.example.mytimer.utils.TextToSpeechManager
import com.example.mytimer.viewmodel.AnnouncementMode
import com.example.mytimer.viewmodel.TimerState
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*

class TimerService : Service() {

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val CHANNEL_ID = "TimerServiceChannel"
        const val NOTIFICATION_ID = 1
        private const val TAG = "TimerService"
    }

    private val serviceScope = CoroutineScope(Dispatchers.Default + Job())
    private var timerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private lateinit var ttsManager: TextToSpeechManager
    private lateinit var soundManager: SoundManager

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "onCreate")
        ttsManager = TextToSpeechManager(this)
        soundManager = SoundManager(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand: ${intent?.action}")
        when (intent?.action) {
            ACTION_START -> startTimer()
            ACTION_STOP -> stopTimer()
        }
        return START_STICKY
    }

    private fun startTimer() {
        if (TimerState.isRunning.value) {
             Log.d(TAG, "Timer already running, ignoring start request")
             return
        }

        Log.d(TAG, "Starting timer")
        TimerState.setRunning(true)
        startForeground(NOTIFICATION_ID, createNotification())
        acquireWakeLock()

        timerJob = serviceScope.launch {
            var lastTriggeredMinute = -1
            
            while (isActive) {
                val calendar = Calendar.getInstance()
                val currentMinute = calendar.get(Calendar.MINUTE)
                val currentSecond = calendar.get(Calendar.SECOND)
                val interval = TimerState.selectedIntervalMinutes.value
                
                // Log every 10 seconds for debug
                if (currentSecond % 10 == 0) {
                     Log.d(TAG, "Tick: $currentMinute, Interval: $interval")
                }

                if (currentMinute % interval == 0 && currentMinute != lastTriggeredMinute) {
                    Log.d(TAG, "Triggering announcement at $currentMinute (Interval: $interval)")
                    performAnnouncement()
                    lastTriggeredMinute = currentMinute
                }

                delay(1000)
            }
        }
    }

    private fun stopTimer() {
        Log.d(TAG, "Stopping timer")
        TimerState.setRunning(false)
        timerJob?.cancel()
        timerJob = null
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun performAnnouncement() {
        Log.d(TAG, "performAnnouncement mode: ${TimerState.selectedMode.value}")
        serviceScope.launch(Dispatchers.Main) {
             when (TimerState.selectedMode.value) {
                AnnouncementMode.TIME -> {
                    val calendar = Calendar.getInstance()
                    val hour = calendar.get(Calendar.HOUR_OF_DAY)
                    val minute = calendar.get(Calendar.MINUTE)
                    
                    val text = if (minute == 0) {
                        "现在是 $hour 点整"
                    } else {
                        "现在是 $hour 点 $minute 分"
                    }
                    Log.d(TAG, "Speaking: $text")
                    ttsManager.speak(text)
                }
                AnnouncementMode.SOUND -> {
                    Log.d(TAG, "Playing sound")
                    soundManager.playSound()
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "Timer Service Channel",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    private fun createNotification(): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("定时报时器正在运行")
            .setContentText("保持后台运行中...")
            .setSmallIcon(R.drawable.ic_launcher_foreground) // Use default launcher icon or system icon
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyTimer::ServiceWakeLock")
        wakeLock?.acquire(24 * 60 * 60 * 1000L) // Max 24 hours just in case
    }

    private fun releaseWakeLock() {
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        wakeLock = null
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy")
        timerJob?.cancel()
        serviceScope.cancel()
        ttsManager.shutdown()
        soundManager.release()
        releaseWakeLock()
    }
}
