package com.example.mytimer.viewmodel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object TimerState {
    private val _isRunning = MutableStateFlow(false)
    val isRunning = _isRunning.asStateFlow()

    private val _selectedIntervalMinutes = MutableStateFlow(5)
    val selectedIntervalMinutes = _selectedIntervalMinutes.asStateFlow()

    private val _selectedMode = MutableStateFlow(AnnouncementMode.TIME)
    val selectedMode = _selectedMode.asStateFlow()

    fun setRunning(running: Boolean) {
        _isRunning.value = running
    }

    fun setInterval(minutes: Int) {
        _selectedIntervalMinutes.value = minutes
    }

    fun setMode(mode: AnnouncementMode) {
        _selectedMode.value = mode
    }
}
