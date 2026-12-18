package com.example.myapplication.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Serene crystalline wind-chime (맑은 풍경 소리) acoustic synthesizer for Eye Training.
 * - Replaces robotic TTS speech during Focus Shift and Smooth Pursuit with universal spa-grade chimes.
 * - Zero audio asset bloat and zero copyright risk for global Play Store distribution.
 * - Automatically respects Silent / Vibrate manner mode.
 */
object IrisChimePlayer {

    private const val SAMPLE_RATE = 44100
    private val synthScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val playScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var activePlayJob: Job? = null
    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    private var startChimePcm: ShortArray? = null
    @Volatile
    private var lookFarChimePcm: ShortArray? = null
    @Volatile
    private var lookNearChimePcm: ShortArray? = null
    @Volatile
    private var completeChimePcm: ShortArray? = null

    private data class ChimeStrike(
        val freqHz: Double,
        val startSec: Double,
        val gain: Double,
        val decay: Double
    )

    /** Pre-synthesizes PCM buffers off the main thread for instant 0ms playback latency. */
    fun preload() {
        synthScope.launch {
            if (startChimePcm == null) startChimePcm = generateStartChime()
            if (lookFarChimePcm == null) lookFarChimePcm = generateLookFarChime()
            if (lookNearChimePcm == null) lookNearChimePcm = generateLookNearChime()
            if (completeChimePcm == null) completeChimePcm = generateCompleteChime()
        }
    }

    /** Bright ascending two-note wind chime when starting Focus Shift or Smooth Pursuit. */
    fun playStart(context: Context) {
        if (!canPlayAudio(context)) return
        val pcm = startChimePcm ?: generateStartChime().also { startChimePcm = it }
        playPcm(pcm)
    }

    /** High crystalline single chime signaling "Look Far (6m+)" during Near-Far Focus Shift. */
    fun playLookFar(context: Context) {
        if (!canPlayAudio(context)) return
        val pcm = lookFarChimePcm ?: generateLookFarChime().also { lookFarChimePcm = it }
        playPcm(pcm)
    }

    /** Warm mellow mid chime signaling "Look Near (Screen)" during Near-Far Focus Shift. */
    fun playLookNear(context: Context) {
        if (!canPlayAudio(context)) return
        val pcm = lookNearChimePcm ?: generateLookNearChime().also { lookNearChimePcm = it }
        playPcm(pcm)
    }

    /** Peaceful pentatonic wind-chime cascade on training completion. */
    fun playComplete(context: Context) {
        if (!canPlayAudio(context)) return
        val pcm = completeChimePcm ?: generateCompleteChime().also { completeChimePcm = it }
        playPcm(pcm)
    }

    fun stopAll() {
        activePlayJob?.cancel()
        activePlayJob = null
        releaseActiveTrack()
    }

    private fun canPlayAudio(context: Context): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    private fun playPcm(buffer: ShortArray) {
        activePlayJob?.cancel()
        releaseActiveTrack()
        activePlayJob = playScope.launch {
            var track: AudioTrack? = null
            try {
                val minBuffer = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuffer, buffer.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                activeTrack = track
                track.write(buffer, 0, buffer.size)
                track.play()
                delay((buffer.size * 1000L / SAMPLE_RATE) + 60L)
            } catch (_: Exception) {
            } finally {
                runCatching { track?.stop() }
                runCatching { track?.release() }
                if (activeTrack === track) activeTrack = null
            }
        }
    }

    private fun releaseActiveTrack() {
        val current = activeTrack
        activeTrack = null
        runCatching { current?.stop() }
        runCatching { current?.release() }
    }

    internal fun generateStartChime(): ShortArray = synthesizeWindChime(
        strikes = listOf(
            ChimeStrike(freqHz = 1318.51, startSec = 0.00, gain = 0.34, decay = 2.6), // E6
            ChimeStrike(freqHz = 1975.53, startSec = 0.14, gain = 0.28, decay = 2.3)  // B6
        ),
        durationSec = 1.25
    )

    internal fun generateLookFarChime(): ShortArray = synthesizeWindChime(
        strikes = listOf(
            ChimeStrike(freqHz = 1760.00, startSec = 0.00, gain = 0.30, decay = 3.0), // A6 (bright high)
            ChimeStrike(freqHz = 2637.02, startSec = 0.06, gain = 0.14, decay = 3.6)  // E7 sparkle
        ),
        durationSec = 0.95
    )

    internal fun generateLookNearChime(): ShortArray = synthesizeWindChime(
        strikes = listOf(
            ChimeStrike(freqHz = 1174.66, startSec = 0.00, gain = 0.32, decay = 3.2)  // D6 (calm mid)
        ),
        durationSec = 0.85
    )

    internal fun generateCompleteChime(): ShortArray = synthesizeWindChime(
        strikes = listOf(
            ChimeStrike(freqHz = 987.77, startSec = 0.00, gain = 0.26, decay = 2.0),  // B5
            ChimeStrike(freqHz = 1318.51, startSec = 0.11, gain = 0.28, decay = 2.0), // E6
            ChimeStrike(freqHz = 1479.98, startSec = 0.22, gain = 0.24, decay = 2.1), // F#6
            ChimeStrike(freqHz = 1975.53, startSec = 0.35, gain = 0.26, decay = 1.8)  // B6
        ),
        durationSec = 1.85
    )

    private fun synthesizeWindChime(
        strikes: List<ChimeStrike>,
        durationSec: Double
    ): ShortArray {
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for (s in strikes) {
                if (t >= s.startSec) {
                    val dt = t - s.startSec
                    val attack = (dt / 0.005).coerceAtMost(1.0)
                    val env = attack * exp(-dt * s.decay)
                    // Fundamental + subtle shimmer beat + metallic/glass bell partials (2.756x, 5.404x)
                    val fundamental = sin(2.0 * PI * s.freqHz * dt) +
                        0.32 * sin(2.0 * PI * (s.freqHz * 1.0024) * dt)
                    val bellPartial = 0.24 * sin(2.0 * PI * (s.freqHz * 2.756) * dt) * exp(-dt * s.decay * 2.3)
                    val glassSparkle = 0.10 * sin(2.0 * PI * (s.freqHz * 5.404) * dt) * exp(-dt * s.decay * 4.2)
                    mix += (fundamental + bellPartial + glassSparkle) * env * s.gain
                }
            }
            // Gentle fade-out on final 25ms to eliminate any click at buffer end
            val remaining = durationSec - t
            val endFade = if (remaining < 0.025) (remaining / 0.025).coerceIn(0.0, 1.0) else 1.0
            val softSample = tanh(mix * 1.15) * 0.78 * endFade
            out[i] = (softSample * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
