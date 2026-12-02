package com.yike.focus.data

import android.media.audiofx.Visualizer
import androidx.compose.runtime.mutableStateOf

/** 抓取当前播放音频的波形，供表盘可视化使用（需要录音权限） */
object AudioViz {

    val wave = mutableStateOf(FloatArray(0))
    private var visualizer: Visualizer? = null
    private var session = -1

    fun attach(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == session) return
        detach()
        runCatching {
            val v = Visualizer(audioSessionId)
            v.captureSize = Visualizer.getCaptureSizeRange()[0].coerceAtMost(128)
            v.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(
                        visualizer: Visualizer?,
                        waveform: ByteArray?,
                        samplingRate: Int,
                    ) {
                        if (waveform == null) return
                        wave.value = FloatArray(waveform.size) { i ->
                            // 8bit 有符号转 -1..1
                            waveform[i] / 128f
                        }
                    }

                    override fun onFftDataCapture(
                        visualizer: Visualizer?,
                        fft: ByteArray?,
                        samplingRate: Int,
                    ) = Unit
                },
                Visualizer.getMaxCaptureRate() / 2,
                true,
                false,
            )
            v.enabled = true
            visualizer = v
            session = audioSessionId
        }
    }

    fun detach() {
        runCatching { visualizer?.enabled = false }
        runCatching { visualizer?.release() }
        visualizer = null
        session = -1
        wave.value = FloatArray(0)
    }
}
