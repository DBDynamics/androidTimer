package com.example.mytimer.utils

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class TextToSpeechManager(context: Context) {
    private var tts: TextToSpeech? = null
    
    private val _isInitialized = MutableStateFlow(false)
    val isInitialized = _isInitialized.asStateFlow()

    init {
        Log.i("TTS", "Initializing TTS...")
        tts = TextToSpeech(context) { status ->
            Log.i("TTS", "OnInit status: $status")
            if (status == TextToSpeech.SUCCESS) {
                
                // IMPORTANT: Set AudioAttributes to USAGE_ALARM to ensure it plays even in silent mode/lock screen if system permits
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                tts?.setAudioAttributes(audioAttributes)
                
                // Try Chinese first, fallback to US if not available
                var result = tts?.setLanguage(Locale.SIMPLIFIED_CHINESE)
                Log.i("TTS", "Set language SIMPLIFIED_CHINESE result: $result")
                
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.e("TTS", "Simplified Chinese not supported, trying generic Chinese")
                    result = tts?.setLanguage(Locale.CHINA)
                    Log.i("TTS", "Set language CHINA result: $result")
                }

                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                     Log.e("TTS", "Chinese not supported, trying English")
                     result = tts?.setLanguage(Locale.US)
                     Log.i("TTS", "Set language US result: $result")
                }

                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.e("TTS", "Language not supported")
                    _isInitialized.value = true 
                } else {
                    _isInitialized.value = true
                    Log.i("TTS", "TTS Initialized successfully")
                }
            } else {
                Log.e("TTS", "Initialization failed with status: $status")
            }
        }
    }

    fun speak(text: String) {
        Log.d("TTS", "Speak called with: $text, initialized: ${_isInitialized.value}")
        if (_isInitialized.value) {
            val params = Bundle()
            params.putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_ALARM)
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "MyTimerTTS")
        } else {
            Log.e("TTS", "TTS not initialized")
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
    }
}
