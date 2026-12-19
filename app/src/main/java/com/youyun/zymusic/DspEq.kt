package com.youyun.zymusic

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.abs
import kotlin.math.tanh

object DspEqState {
    val frequencies = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    val frequencyLabels = listOf("31Hz", "62Hz", "125Hz", "250Hz", "500Hz", "1kHz", "2kHz", "4kHz", "8kHz", "16kHz")
    @Volatile var enabled: Boolean = false
    @Volatile var gains: List<Int> = List(10) { 0 }
    @Volatile var version: Int = 0
    @Volatile var stereoWidth: Int = 100
    @Volatile var crossfeed: Int = 0
    @Volatile var harmonic: Int = 0
    @Volatile var compressor: Int = 0
    @Volatile var balance: Int = 0
    @Volatile var preamp: Int = 0

    fun applyExtras(width: Int, cross: Int, harm: Int, comp: Int, bal: Int, pre: Int) {
        stereoWidth = width.coerceIn(0, 200)
        crossfeed = cross.coerceIn(0, 100)
        harmonic = harm.coerceIn(0, 100)
        compressor = comp.coerceIn(0, 100)
        balance = bal.coerceIn(-100, 100)
        preamp = pre.coerceIn(-12, 12)
        version++
    }
    fun extrasActive(): Boolean = stereoWidth != 100 || crossfeed > 0 || harmonic > 0 ||
        compressor > 0 || balance != 0 || preamp != 0

    val presets: List<Triple<String, String, List<Int>>> = listOf(
        Triple("original", "原声", listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)),
        Triple("pop", "流行", listOf(-1, 2, 4, 5, 4, 2, 1, 2, 3, 2)),
        Triple("rock", "摇滚", listOf(6, 5, 3, 1, -1, 0, 2, 4, 5, 6)),
        Triple("classical", "古典", listOf(4, 3, 2, 1, 0, 0, 1, 2, 3, 4)),
        Triple("vocal", "人声", listOf(-3, -2, 0, 2, 5, 6, 5, 3, 1, 0)),
        Triple("bass", "重低音", listOf(9, 8, 6, 3, 1, 0, -1, -1, 0, 0)),
        Triple("jazz", "爵士", listOf(4, 3, 2, 2, 1, 0, 1, 2, 3, 4)),
        Triple("blues", "蓝调", listOf(3, 4, 3, 2, 1, 1, 2, 3, 2, 1)),
        Triple("electronic", "电子", listOf(7, 6, 4, 1, -1, 1, 3, 5, 6, 5)),
        Triple("dance", "舞曲", listOf(8, 7, 5, 2, 0, 1, 3, 4, 5, 4)),
        Triple("hiphop", "嘻哈", listOf(8, 7, 5, 3, 1, 0, 1, 2, 3, 2)),
        Triple("acoustic", "原声吉他", listOf(2, 3, 4, 3, 2, 2, 3, 4, 3, 2)),
        Triple("piano", "钢琴", listOf(2, 2, 1, 1, 2, 3, 3, 2, 2, 3)),
        Triple("treble", "清亮高音", listOf(-2, -1, 0, 0, 1, 2, 4, 6, 7, 8)),
        Triple("custom", "自定义", listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0))
    )

    fun apply(enabledNow: Boolean, gainsNow: List<Int>) {
        enabled = enabledNow
        gains = List(10) { gainsNow.getOrElse(it) { 0 }.coerceIn(-12, 12) }
        version++
    }
}

class DspEqAudioProcessor : AudioProcessor {
    private var format = AudioProcessor.AudioFormat.NOT_SET
    private var outBuffer: ByteBuffer = EMPTY
    private var ended = false
    private var appliedVersion = -1
    private var coeffs: Array<DoubleArray> = emptyArray()
    private var stateL: Array<DoubleArray> = emptyArray()
    private var stateR: Array<DoubleArray> = emptyArray()
    private var crossL = 0.0
    private var crossR = 0.0
    private var compEnv = 0.0

    override fun configure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        format = inputAudioFormat
        appliedVersion = -1
        flush()
        return inputAudioFormat
    }

    override fun isActive(): Boolean = format != AudioProcessor.AudioFormat.NOT_SET

    private fun rebuild() {
        appliedVersion = DspEqState.version
        val sr = format.sampleRate.toDouble()
        coeffs = Array(10) { i ->
            val gainDb = DspEqState.gains[i].toDouble()
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * DspEqState.frequencies[i] / sr
            val alpha = sin(w0) / (2.0 * 1.41)
            val cw = cos(w0)
            val b0 = 1.0 + alpha * a
            val b1 = -2.0 * cw
            val b2 = 1.0 - alpha * a
            val a0 = 1.0 + alpha / a
            val a1 = -2.0 * cw
            val a2 = 1.0 - alpha / a
            doubleArrayOf(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
        }
        stateL = Array(10) { DoubleArray(4) }
        stateR = Array(10) { DoubleArray(4) }
    }

    private fun process(sample: Double, states: Array<DoubleArray>): Double {
        var x = sample
        for (i in 0 until 10) {
            if (DspEqState.gains[i] == 0) continue
            val c = coeffs[i]
            val s = states[i]
            val y = c[0] * x + c[1] * s[0] + c[2] * s[1] - c[3] * s[2] - c[4] * s[3]
            s[1] = s[0]; s[0] = x
            s[3] = s[2]; s[2] = y
            x = y
        }
        return x
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val bytesPerFrame = format.channelCount * if (format.encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        if (bytesPerFrame <= 0 || format.channelCount !in 1..2 ||
            (format.encoding != C.ENCODING_PCM_16BIT && format.encoding != C.ENCODING_PCM_FLOAT)
        ) {
            outBuffer = inputBuffer
            return
        }
        if (!DspEqState.enabled || (DspEqState.gains.all { it == 0 } && !DspEqState.extrasActive())) {
            outBuffer = inputBuffer
            return
        }
        if (appliedVersion != DspEqState.version || coeffs.isEmpty()) rebuild()
        val frames = inputBuffer.remaining() / bytesPerFrame
        val buffer = ByteBuffer.allocateDirect(frames * bytesPerFrame).order(ByteOrder.nativeOrder())
        val preGain = 0.89
        for (i in 0 until frames) {
            var l: Double
            var r: Double
            if (format.encoding == C.ENCODING_PCM_FLOAT) {
                l = inputBuffer.float.toDouble()
                r = if (format.channelCount == 2) inputBuffer.float.toDouble() else l
            } else {
                l = inputBuffer.short / 32768.0
                r = if (format.channelCount == 2) inputBuffer.short / 32768.0 else l
            }
            val pre = preGain * 10.0.pow(DspEqState.preamp / 20.0)
            l = process(l * pre, stateL)
            r = process(r * pre, stateR)
            if (format.channelCount == 2) {
                val width = DspEqState.stereoWidth / 100.0
                val mid = (l + r) / 2.0
                val side = (l - r) / 2.0 * width
                l = mid + side
                r = mid - side
                val cross = DspEqState.crossfeed / 100.0
                if (cross > 0) {
                    val alpha = 0.08
                    crossL += alpha * (r - crossL)
                    crossR += alpha * (l - crossR)
                    l += crossL * cross * 0.45
                    r += crossR * cross * 0.45
                }
                val bal = DspEqState.balance / 100.0
                if (bal > 0) l *= (1.0 - bal * 0.7) else if (bal < 0) r *= (1.0 + bal * 0.7)
            }
            val harm = DspEqState.harmonic / 100.0
            if (harm > 0) {
                val drive = 1.0 + harm * 2.5
                l = l * (1.0 - harm * 0.55) + tanh(l * drive) / drive * harm * 0.9
                r = r * (1.0 - harm * 0.55) + tanh(r * drive) / drive * harm * 0.9
            }
            val comp = DspEqState.compressor / 100.0
            if (comp > 0) {
                val level = maxOf(abs(l), abs(r))
                val coeff = if (level > compEnv) 0.02 else 0.0008
                compEnv += coeff * (level - compEnv)
                val threshold = 0.85 - comp * 0.45
                if (compEnv > threshold) {
                    val over = compEnv - threshold
                    val gain = (threshold + over * (1.0 - comp * 0.75)) / compEnv
                    l *= gain
                    r *= gain
                }
            }
            l = l.coerceIn(-1.0, 1.0)
            r = r.coerceIn(-1.0, 1.0)
            if (format.encoding == C.ENCODING_PCM_FLOAT) {
                buffer.putFloat(l.toFloat())
                if (format.channelCount == 2) buffer.putFloat(r.toFloat())
            } else {
                buffer.putShort((l * 32767.0).roundToInt().toShort())
                if (format.channelCount == 2) buffer.putShort((r * 32767.0).roundToInt().toShort())
            }
        }
        buffer.flip()
        outBuffer = buffer
    }

    override fun queueEndOfStream() {
        ended = true
    }

    override fun getOutput(): ByteBuffer {
        val out = outBuffer
        outBuffer = EMPTY
        return out
    }

    override fun isEnded(): Boolean = ended && !outBuffer.hasRemaining()

    override fun flush() {
        ended = false
        outBuffer = EMPTY
        stateL = Array(10) { DoubleArray(4) }
        stateR = Array(10) { DoubleArray(4) }
        crossL = 0.0
        crossR = 0.0
        compEnv = 0.0
    }

    override fun reset() {
        flush()
        format = AudioProcessor.AudioFormat.NOT_SET
    }

    companion object {
        private val EMPTY: ByteBuffer = ByteBuffer.allocateDirect(0).order(ByteOrder.nativeOrder())
    }
}
