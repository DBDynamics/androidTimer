package com.example.mytimer.utils

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.util.Log

class SoundManager(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var toneGenerator: ToneGenerator? = null
    
    init {
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 100)
        } catch (e: Exception) {
            Log.e("SoundManager", "Failed to initialize ToneGenerator", e)
        }
    }
    
    fun playSound() {
        Log.d("SoundManager", "playSound called")
        try {
            // Re-init if needed (though init block should handle it)
            if (toneGenerator == null) {
                 try {
                    toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 100)
                } catch (e: Exception) {
                    Log.e("SoundManager", "Failed to re-initialize ToneGenerator", e)
                }
            }

            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 500) // 500ms
            
        } catch (e: Exception) {
            Log.e("SoundManager", "Error playing sound", e)
            e.printStackTrace()
            // Fallback to default notification if ToneGenerator fails
            playDefaultNotification()
        }
    }
    
    private fun playDefaultNotification() {
         try {
            val notification = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
            val r = android.media.RingtoneManager.getRingtone(context, notification)
            r.play()
         } catch (e: Exception) {
             e.printStackTrace()
         }
    }

    fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
        
        toneGenerator?.release()
        toneGenerator = null
    }
}
