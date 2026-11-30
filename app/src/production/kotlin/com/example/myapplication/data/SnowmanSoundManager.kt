package com.example.myapplication.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * 어쿠스틱 물리 모델링 기반 감성 사운드 엔진 (비프음 완벽 배제)
 * - 눈 밟는 소리(필터드 노이즈), 마림바(목재 배음), 실로폰, 크리스탈 벨, 오르골 아르페지오 구현
 */
object SnowmanSoundManager {

    private const val SAMPLE_RATE = 44100
    private val soundScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // 미리 합성해 둔 고음질 PCM 버퍼 캐시 (터치 시 0ms 즉시 반응)
    private var snowCrunchPcm: ShortArray? = null
    private var marimbaPcm: ShortArray? = null
    private var xylophonePcm: ShortArray? = null
    private var crystalClinkPcm: ShortArray? = null
    private var musicBoxPcm: ShortArray? = null
    private var sparkleChimePcm: ShortArray? = null

    fun preload() {
        soundScope.launch {
            if (snowCrunchPcm == null) snowCrunchPcm = generateSnowCrunch()
            if (marimbaPcm == null) marimbaPcm = generateMarimba()
            if (xylophonePcm == null) xylophonePcm = generateXylophoneChord()
            if (crystalClinkPcm == null) crystalClinkPcm = generateCrystalClink()
            if (musicBoxPcm == null) musicBoxPcm = generateMusicBoxArpeggio()
            if (sparkleChimePcm == null) sparkleChimePcm = generateSparkleChime()
        }
    }

    /**
     * 눈사람 터치 시 단계별(0~5) 사운드 재생
     */
    fun playStageTouchSound(context: Context, stage: Int, isSoundEnabled: Boolean = true) {
        if (!canPlaySound(context, isSoundEnabled)) return
        soundScope.launch {
            val pcm = when (stage.coerceIn(0, 5)) {
                0 -> snowCrunchPcm ?: generateSnowCrunch().also { snowCrunchPcm = it }
                1, 2 -> marimbaPcm ?: generateMarimba().also { marimbaPcm = it }
                3 -> xylophonePcm ?: generateXylophoneChord().also { xylophonePcm = it }
                4 -> crystalClinkPcm ?: generateCrystalClink().also { crystalClinkPcm = it }
                5 -> musicBoxPcm ?: generateMusicBoxArpeggio().also { musicBoxPcm = it }
                else -> snowCrunchPcm!!
            }
            playPcmBuffer(pcm)
        }
    }

    /**
     * 눈송이 응원 발송 시 영롱한 스파클 차임 재생
     */
    fun playSendCheerSound(context: Context, isSoundEnabled: Boolean = true) {
        if (!canPlaySound(context, isSoundEnabled)) return
        soundScope.launch {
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
        try {
            val minBufferSize = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val track = AudioTrack.Builder()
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

            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep((buffer.size * 1000L / SAMPLE_RATE) + 50L)
            track.release()
        } catch (_: Exception) {
        }
    }

    // 0단계: 뽀드득 눈 밟는 소리 (2중 엔벨로프 로우패스 필터 노이즈)
    private fun generateSnowCrunch(): ShortArray {
        val duration = 0.28
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(numSamples)
        var lastFiltered = 0.0
        val random = Random(42)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            // 두 번 뽀드득거리는 눈 결정 압착 파형
            val burst1 = exp(-((t - 0.05) / 0.032).pow(2))
            val burst2 = 0.85 * exp(-((t - 0.14) / 0.045).pow(2))
            val env = burst1 + burst2

            val white = random.nextDouble(-1.0, 1.0)
            // 부드러운 눈 질감을 위한 1차 로우패스 필터
            lastFiltered = 0.72 * lastFiltered + 0.28 * white
            val sample = (lastFiltered * env * 0.65 * Short.MAX_VALUE).toInt()
            out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    // 1~2단계: 포근한 저음 마림바 (기본음 + 4배음 목재 공명 + 피치 드롭)
    private fun generateMarimba(): ShortArray {
        val duration = 0.45
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(numSamples)
        val f0 = 261.63 // C4 (도)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.008).coerceAtMost(1.0)
            val env = attack * exp(-t * 7.5)
            // 마림바 특유의 타격 순간 미세 피치 하강
            val pitchBend = 1.0 + 0.03 * exp(-t * 80.0)
            val phase = 2.0 * PI * f0 * pitchBend * t

            val fundamental = sin(phase)
            val overtone = 0.35 * sin(phase * 4.0) * exp(-t * 18.0) // 목재 4배음
            val sample = ((fundamental + overtone) * env * 0.55 * Short.MAX_VALUE).toInt()
            out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    // 3단계: 맑은 우드 실로폰 3화음 (도-미-솔 살짝 엇갈린 아르페지오)
    private fun generateXylophoneChord(): ShortArray {
        val notes = listOf(523.25 to 0.0, 659.25 to 0.035, 783.99 to 0.07) // C5, E5, G5
        return synthesizePolyphonicNotes(notes, duration = 0.55, decay = 8.5, harmonicRatio = 0.28, harmonicMult = 3.0, volume = 0.42)
    }

    // 4단계: 맑은 유리/도자기 벨 소리 (Crystal Clink - 고차 배음 공명)
    private fun generateCrystalClink(): ShortArray {
        val duration = 0.65
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(numSamples)
        val f0 = 1046.50 // C6

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.004).coerceAtMost(1.0)
            val env = attack * exp(-t * 6.5)

            val p1 = sin(2.0 * PI * f0 * t)
            val p2 = 0.45 * sin(2.0 * PI * (f0 * 2.756) * t) * exp(-t * 11.0) // 유리/크리스탈 고유 비정수 배음
            val p3 = 0.25 * sin(2.0 * PI * (f0 * 5.404) * t) * exp(-t * 18.0)

            val sample = ((p1 + p2 + p3) * env * 0.40 * Short.MAX_VALUE).toInt()
            out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    // 5단계: 따뜻한 오르골 아르페지오 선율 (C5 - E5 - G5 - B5 - C6)
    private fun generateMusicBoxArpeggio(): ShortArray {
        val notes = listOf(
            523.25 to 0.00,
            659.25 to 0.08,
            783.99 to 0.16,
            987.77 to 0.24,
            1046.50 to 0.33
        )
        return synthesizePolyphonicNotes(notes, duration = 1.15, decay = 4.2, harmonicRatio = 0.22, harmonicMult = 2.0, volume = 0.38)
    }

    // 발송음: 밤하늘에 눈송이가 퍼지는 영롱한 윈드차임 (G5 - B5 - D6 - F#6 - A6)
    private fun generateSparkleChime(): ShortArray {
        val notes = listOf(
            783.99 to 0.00,
            987.77 to 0.06,
            1174.66 to 0.12,
            1479.98 to 0.18,
            1760.00 to 0.25
        )
        return synthesizePolyphonicNotes(notes, duration = 1.10, decay = 4.8, harmonicRatio = 0.30, harmonicMult = 2.5, volume = 0.35)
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
                    val attack = (dt / 0.012).coerceAtMost(1.0) // 부드러운 어택으로 '틱' 소리 방지
                    val env = attack * exp(-dt * decay)
                    val fundamental = sin(2.0 * PI * freq * dt)
                    val overtone = harmonicRatio * sin(2.0 * PI * (freq * harmonicMult) * dt) * exp(-dt * (decay * 1.8))
                    mix += (fundamental + overtone) * env
                }
            }
            val sample = (mix * volume * Short.MAX_VALUE).toInt()
            out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
