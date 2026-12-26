package com.bookverse.contacts.utils

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator

object DTMFTonePlayer {
    private var toneGenerator: ToneGenerator? = null

    fun init() {
        if (toneGenerator == null) {
            try {
                toneGenerator = ToneGenerator(
                    AudioManager.STREAM_DTMF,
                    ToneGenerator.MAX_VOLUME / 2
                )
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }

    fun playTone(context: Context, digit: String) {
        val ringerMode = context.getSystemService(AudioManager::class.java)?.ringerMode
        if (ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        try {
            init()
            val tone = when (digit) {
                "0" -> ToneGenerator.TONE_DTMF_0
                "1" -> ToneGenerator.TONE_DTMF_1
                "2" -> ToneGenerator.TONE_DTMF_2
                "3" -> ToneGenerator.TONE_DTMF_3
                "4" -> ToneGenerator.TONE_DTMF_4
                "5" -> ToneGenerator.TONE_DTMF_5
                "6" -> ToneGenerator.TONE_DTMF_6
                "7" -> ToneGenerator.TONE_DTMF_7
                "8" -> ToneGenerator.TONE_DTMF_8
                "9" -> ToneGenerator.TONE_DTMF_9
                "*" -> ToneGenerator.TONE_DTMF_S
                "#" -> ToneGenerator.TONE_DTMF_P
                else -> return
            }
            toneGenerator?.startTone(tone, 150)
        } catch (_: Exception) {
        }
    }
}

