package com.yike.focus.data

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator

/** 专注 / 锁机结束时的一声提示音（短促合成音，不依赖通知音） */
object SoundFx {

    fun done(context: Context) {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 400)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                runCatching { tone.release() }
            }, 900)
        }
    }
}
