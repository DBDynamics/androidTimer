package com.example.mytimer.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mytimer.service.TimerService
import com.example.mytimer.utils.SoundManager
import com.example.mytimer.utils.TextToSpeechManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TimerViewModel(application: Application) : AndroidViewModel(application) {
    
    private val ttsManager = TextToSpeechManager(application)
    private val soundManager = SoundManager(application)

    val isRunning = TimerState.isRunning
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    val selectedIntervalMinutes = TimerState.selectedIntervalMinutes
        .stateIn(viewModelScope, SharingStarted.Lazily, 5)

    val selectedMode = TimerState.selectedMode
        .stateIn(viewModelScope, SharingStarted.Lazily, AnnouncementMode.TIME)

    val isTtsReady = ttsManager.isInitialized
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun toggleTimer() {
        if (isRunning.value) {
            stopService()
        } else {
            startService()
        }
    }

    private fun startService() {
        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = TimerService.ACTION_START
        }
        getApplication<Application>().startForegroundService(intent)
    }

    private fun stopService() {
        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = TimerService.ACTION_STOP
        }
        getApplication<Application>().startService(intent)
    }

    fun setInterval(minutes: Int) {
        TimerState.setInterval(minutes)
    }

    fun setMode(mode: AnnouncementMode) {
        TimerState.setMode(mode)
    }

    fun testAnnouncement() {
        when (selectedMode.value) {
            AnnouncementMode.TIME -> {
                val calendar = Calendar.getInstance()
                val hour = calendar.get(Calendar.HOUR_OF_DAY)
                val minute = calendar.get(Calendar.MINUTE)
                
                val text = if (minute == 0) {
                    "现在是 $hour 点整"
                } else {
                    "现在是 $hour 点 $minute 分"
                }
                ttsManager.speak(text)
            }
            AnnouncementMode.SOUND -> {
                soundManager.playSound()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsManager.shutdown()
        soundManager.release()
    }
}
