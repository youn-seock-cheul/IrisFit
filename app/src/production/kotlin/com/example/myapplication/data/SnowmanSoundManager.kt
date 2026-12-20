package com.example.myapplication.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.RingtoneManager
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Acoustic physical-modeling sound engine for the 3D Snowman.
 * - Uses non-blocking delay() on Dispatchers.IO and cleanly stops/releases any active AudioTrack on rapid taps.
 */
object SnowmanSoundManager {

    private const val SAMPLE_RATE = 44100
    private val synthScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val playScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var activePlayJob: Job? = null
    @Volatile
    private var activeTrack: AudioTrack? = null

    private var snowCrunchPcm: ShortArray? = null
    private var marimbaPcm: ShortArray? = null
    private var xylophonePcm: ShortArray? = null
    private var crystalClinkPcm: ShortArray? = null
    private var musicBoxPcm: ShortArray? = null
    private var sparkleChimePcm: ShortArray? = null

    fun preload() {
        synthScope.launch {
            if (snowCrunchPcm == null) snowCrunchPcm = generateSnowCrunch()
            if (marimbaPcm == null) marimbaPcm = generateMarimba()
            if (xylophonePcm == null) xylophonePcm = generateXylophoneChord()
            if (crystalClinkPcm == null) crystalClinkPcm = generateCrystalClink()
            if (musicBoxPcm == null) musicBoxPcm = generateMusicBoxArpeggio()
            if (sparkleChimePcm == null) sparkleChimePcm = generateSparkleChime()
        }
    }

    fun playStageTouchSound(context: Context, stage: Int, isSoundEnabled: Boolean = true) {
        if (!canPlaySound(context, isSoundEnabled)) return
        val pcm = when (stage.coerceIn(0, 5)) {
            0 -> snowCrunchPcm ?: generateSnowCrunch().also { snowCrunchPcm = it }
            1, 2 -> marimbaPcm ?: generateMarimba().also { marimbaPcm = it }
            3 -> xylophonePcm ?: generateXylophoneChord().also { xylophonePcm = it }
            4 -> crystalClinkPcm ?: generateCrystalClink().also { crystalClinkPcm = it }
            else -> musicBoxPcm ?: generateMusicBoxArpeggio().also { musicBoxPcm = it }
        }
        playPcmBuffer(pcm)
    }

    fun playSendCheerSound(context: Context, isSoundEnabled: Boolean = true) {
        if (!canPlaySound(context, isSoundEnabled)) return
        val playedSystemSound = runCatching {
            val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(context, defaultUri)
            if (ringtone != null) {
                ringtone.play()
                true
            } else false
        }.getOrDefault(false)

        if (!playedSystemSound) {
            val pcm = sparkleChimePcm ?: generateSparkleChime().also { sparkleChimePcm = it }
            playPcmBuffer(pcm)
        }
    }

    private fun canPlaySound(context: Context, isSoundEnabled: Boolean): Boolean {
        if (!isSoundEnabled) return false
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        return audioManager?.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    private fun playPcmBuffer(buffer: ShortArray) {
        activePlayJob?.cancel()
        releaseActiveTrack()
        activePlayJob = playScope.launch {
            var track: AudioTrack? = null
            try {
                val minBufferSize = AudioTrack.getMinBufferSize(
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
                    .setBufferSizeInBytes(maxOf(minBufferSize, buffer.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                activeTrack = track
                track.write(buffer, 0, buffer.size)
                track.play()
                delay((buffer.size * 1000L / SAMPLE_RATE) + 50L)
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

    private fun generateSnowCrunch(): ShortArray {
        val numSamples = (SAMPLE_RATE * 0.28).toInt()
        val out = ShortArray(numSamples)
        var lastFiltered = 0.0
        val random = Random(42)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-((t - 0.05) / 0.032).pow(2)) + 0.85 * exp(-((t - 0.14) / 0.045).pow(2))
            lastFiltered = 0.72 * lastFiltered + 0.28 * random.nextDouble(-1.0, 1.0)
            out[i] = (lastFiltered * env * 0.65 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun generateMarimba(): ShortArray {
        val numSamples = (SAMPLE_RATE * 0.45).toInt()
        val out = ShortArray(numSamples)
        val f0 = 261.63
        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = (t / 0.008).coerceAtMost(1.0) * exp(-t * 7.5)
            val phase = 2.0 * PI * f0 * (1.0 + 0.03 * exp(-t * 80.0)) * t
            val sample = ((sin(phase) + 0.35 * sin(phase * 4.0) * exp(-t * 18.0)) * env * 0.55 * Short.MAX_VALUE).toInt()
            out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun generateXylophoneChord(): ShortArray = synthesizePolyphonicNotes(
        listOf(523.25 to 0.0, 659.25 to 0.035, 783.99 to 0.07),
        duration = 0.55, decay = 8.5, harmonicRatio = 0.28, harmonicMult = 3.0, volume = 0.42
    )

    private fun generateCrystalClink(): ShortArray {
        val numSamples = (SAMPLE_RATE * 0.65).toInt()
        val out = ShortArray(numSamples)
        val f0 = 1046.50
        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = (t / 0.004).coerceAtMost(1.0) * exp(-t * 6.5)
            val mix = sin(2.0 * PI * f0 * t) +
                0.45 * sin(2.0 * PI * (f0 * 2.756) * t) * exp(-t * 11.0) +
                0.25 * sin(2.0 * PI * (f0 * 5.404) * t) * exp(-t * 18.0)
            out[i] = (mix * env * 0.40 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun generateMusicBoxArpeggio(): ShortArray = synthesizePolyphonicNotes(
        listOf(523.25 to 0.00, 659.25 to 0.08, 783.99 to 0.16, 987.77 to 0.24, 1046.50 to 0.33),
        duration = 1.15, decay = 4.2, harmonicRatio = 0.22, harmonicMult = 2.0, volume = 0.38
    )

    private fun generateSparkleChime(): ShortArray = synthesizeWarmGentleChime(
        listOf(523.25 to 0.00, 659.25 to 0.07, 783.99 to 0.14, 1046.50 to 0.22, 1318.51 to 0.30),
        duration = 1.25, decay = 3.5, volume = 0.32
    )

    private fun synthesizeWarmGentleChime(
        notes: List<Pair<Double, Double>>,
        duration: Double,
        decay: Double,
        volume: Double
    ): ShortArray {
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for ((freq, startTime) in notes) {
                if (t >= startTime) {
                    val dt = t - startTime
                    // Soft, gentle attack over 25ms + smooth exponential decay
                    val attack = (dt / 0.025).coerceAtMost(1.0)
                    val env = attack * exp(-dt * decay)
                    val pureTone = sin(2.0 * PI * freq * dt)
                    val warmHarmonic = 0.12 * sin(2.0 * PI * (freq * 2.0) * dt) * exp(-dt * (decay * 1.5))
                    mix += (pureTone + warmHarmonic) * env
                }
            }
            out[i] = (mix * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizePolyphonicNotes(
        notes: List<Pair<Double, Double>>,
        duration: Double,
        decay: Double,
        harmonicRatio: Double,
        harmonicMult: Double,
        volume: Double
    ): ShortArray {
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for ((freq, startTime) in notes) {
                if (t >= startTime) {
                    val dt = t - startTime
                    val env = (dt / 0.012).coerceAtMost(1.0) * exp(-dt * decay)
                    val fundamental = sin(2.0 * PI * freq * dt)
                    val overtone = harmonicRatio * sin(2.0 * PI * (freq * harmonicMult) * dt) * exp(-dt * (decay * 1.8))
                    mix += (fundamental + overtone) * env
                }
            }
            out[i] = (mix * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
