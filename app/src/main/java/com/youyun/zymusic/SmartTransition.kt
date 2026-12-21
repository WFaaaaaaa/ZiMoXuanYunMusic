package com.youyun.zymusic

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

internal data class EnergyProfile(
    val rms: Float,
    val tailRatio: Float = 1f,
    val leadingSilenceMs: Long = 0L,
    val beatPeriodMs: Long? = null
)

internal class TrackEnergyProbe {
    @Volatile var enabled: Boolean = false
    private val samples = ArrayDeque<Pair<Float, Float>>()

    @Synchronized fun reset() { samples.clear() }

    @Synchronized fun publish(rms: Float, bass: Float) {
        if (!enabled || !rms.isFinite() || !bass.isFinite()) return
        samples.addLast(rms.coerceIn(0f, 1f) to bass.coerceIn(0f, 1f))
        while (samples.size > 250) samples.removeFirst()
    }

    @Synchronized fun profile(): EnergyProfile? {
        if (samples.size < 8) return null
        val values = samples.toList()
        fun average(part: List<Pair<Float, Float>>): Float =
            if (part.isEmpty()) 0f else part.map { it.first.toDouble() }.average().toFloat()
        val split = values.size / 2
        val first = average(values.take(split))
        val last = average(values.drop(split))
        val onsets = mutableListOf<Int>()
        for (i in 5 until values.size) {
            val energy = values[i].first + values[i].second
            val baseline = values.subList(i - 5, i).map { it.first + it.second }.average()
            if (energy > maxOf(0.015, baseline * 1.5) &&
                (onsets.isEmpty() || i - onsets.last() >= 5)) onsets += i
        }
        val intervals = onsets.zipWithNext { a, b -> (b - a) * 40L }.filter { it in 280L..1000L }
        val period = intervals.sorted().getOrNull(intervals.size / 2)?.takeIf { median ->
            intervals.size >= 3 &&
                intervals.count { abs(it - median) <= median * 0.18 } >= intervals.size * 0.75
        }
        val firstAudible = values.indexOfFirst { it.first > 0.001f }
        return EnergyProfile(
            rms = average(values),
            tailRatio = if (first > 0.001f) last / first else 1f,
            leadingSilenceMs = if (firstAudible >= 0) firstAudible * 40L else 0L,
            beatPeriodMs = period
        )
    }
}

@UnstableApi
internal class EnergyProbeAudioProcessor(
    private val probe: TrackEnergyProbe
) : BaseAudioProcessor() {
    private var count = 0
    private var square = 0.0
    private var bassSquare = 0.0
    private var low = 0.0
    private var coefficient = 0.0
    private var window = 1

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat =
        if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT) inputAudioFormat
        else AudioProcessor.AudioFormat.NOT_SET

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        count = 0; square = 0.0; bassSquare = 0.0; low = 0.0
        val rate = inputAudioFormat.sampleRate.coerceAtLeast(1)
        coefficient = 1.0 - exp(-2.0 * PI * 180.0 / rate)
        window = (rate / 25).coerceAtLeast(1)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        if (probe.enabled) {
            val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
            val sampleBytes = if (inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT) 4 else 2
            val frameBytes = channels * sampleBytes
            var offset = inputBuffer.position()
            while (offset + frameBytes <= inputBuffer.limit()) {
                var mono = 0.0
                repeat(channels) { channel ->
                    val at = offset + channel * sampleBytes
                    val value = if (sampleBytes == 2) {
                        ((inputBuffer.get(at).toInt() and 255) or
                            (inputBuffer.get(at + 1).toInt() shl 8)).toShort() / 32768.0
                    } else {
                        val bits = (inputBuffer.get(at).toInt() and 255) or
                            ((inputBuffer.get(at + 1).toInt() and 255) shl 8) or
                            ((inputBuffer.get(at + 2).toInt() and 255) shl 16) or
                            (inputBuffer.get(at + 3).toInt() shl 24)
                        Float.fromBits(bits).toDouble().let { if (it.isFinite()) it else 0.0 }
                    }
                    square += value * value / channels
                    mono += value / channels
                }
                low += coefficient * (mono - low)
                bassSquare += low * low
                count++
                if (count >= window) {
                    probe.publish(
                        sqrt(square / count).toFloat(),
                        sqrt(bassSquare / count).toFloat()
                    )
                    count = 0; square = 0.0; bassSquare = 0.0
                }
                offset += frameBytes
            }
        } else {
            count = 0; square = 0.0; bassSquare = 0.0; low = 0.0
        }
        val output = replaceOutputBuffer(inputBuffer.remaining())
        output.put(inputBuffer).flip()
    }
}

internal data class SmartTransitionPlan(
    val durationMs: Long,
    val incomingStartMs: Long = 0L,
    val incomingGain: Float = 1f
)

internal fun smartTransitionPlan(
    outgoing: EnergyProfile?,
    incoming: EnergyProfile?
): SmartTransitionPlan {
    if (outgoing == null || incoming == null) return SmartTransitionPlan(5000L)
    var duration = when {
        outgoing.tailRatio < 0.5f -> 7500L
        outgoing.rms > 0.16f && incoming.rms > 0.16f -> 2800L
        incoming.rms < 0.04f || outgoing.rms < 0.04f -> 6500L
        else -> 4800L
    }
    outgoing.beatPeriodMs?.let { beat ->
        duration = ((duration.toDouble() / beat).roundToLong() * beat).coerceIn(2500L, 8000L)
    }
    val gain = if (incoming.rms > outgoing.rms && outgoing.rms > 0.01f)
        sqrt(outgoing.rms / incoming.rms).coerceIn(0.7f, 1f) else 1f
    return SmartTransitionPlan(duration, incoming.leadingSilenceMs.coerceIn(0L, 1500L), gain)
}

internal fun smartTransitionGains(progress: Float, incomingGain: Float = 1f): Pair<Float, Float> {
    val p = progress.coerceIn(0f, 1f)
    val correction = incomingGain + (1f - incomingGain) * p
    return cos(p * PI / 2).toFloat().coerceAtLeast(0f) to
        (sin(p * PI / 2).toFloat() * correction)
}
