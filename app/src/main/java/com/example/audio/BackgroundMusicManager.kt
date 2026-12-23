package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.util.Log
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Synthesizes and streams a brand-new, upbeat royal tabletop soundtrack
 * with expressive flute + plucked santoor phrasing, off-beat royal chords,
 * bouncy bass, and a crisp dholak/tabla groove.
 */
class BackgroundMusicManager {
  private val audioDispatcher =
    Executors
      .newSingleThreadExecutor { runnable ->
        Thread(runnable, "LudoMusicThread").apply { isDaemon = true }
      }
      .asCoroutineDispatcher()

  private val scope = CoroutineScope(SupervisorJob() + audioDispatcher)
  private val stateLock = Any()

  private var playbackJob: Job? = null
  @Volatile private var activeTrack: AudioTrack? = null
  @Volatile private var isEnabled: Boolean = true
  @Volatile private var isForeground: Boolean = true

  private val loopSamples: ShortArray by lazy { synthesizeRoyalThemeLoop() }

  fun updateState(enabled: Boolean, foreground: Boolean) {
    synchronized(stateLock) {
      isEnabled = enabled
      isForeground = foreground
      if (enabled && foreground) {
        startIfNeededLocked()
      } else {
        stopPlaybackLocked()
      }
    }
  }

  private fun startIfNeededLocked() {
    if (playbackJob?.isActive == true) return
    if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return

    playbackJob =
      scope.launch {
        val samples = loopSamples
        val minBuffer =
          AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
          )
        if (minBuffer <= 0) {
          Log.w(TAG, "AudioTrack.getMinBufferSize returned $minBuffer")
          return@launch
        }

        val chunkSamples = 4096
        val bufferBytes = maxOf(minBuffer * 2, chunkSamples * 4)
        var track: AudioTrack? = null
        try {
          track =
            AudioTrack.Builder()
              .setAudioAttributes(
                AudioAttributes.Builder()
                  .setUsage(AudioAttributes.USAGE_GAME)
                  .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                  .build()
              )
              .setAudioFormat(
                AudioFormat.Builder()
                  .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                  .setSampleRate(SAMPLE_RATE)
                  .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                  .build()
              )
              .setBufferSizeInBytes(bufferBytes)
              .setTransferMode(AudioTrack.MODE_STREAM)
              .build()

          if (track.state != AudioTrack.STATE_INITIALIZED) {
            Log.w(TAG, "AudioTrack failed to initialize: state=${track.state}")
            return@launch
          }

          activeTrack = track
          track.setVolume(0.95f)
          track.play()

          var cursor = 0
          val chunk = ShortArray(chunkSamples)
          while (isActive && isEnabled && isForeground) {
            for (i in 0 until chunkSamples) {
              chunk[i] = samples[cursor]
              cursor++
              if (cursor >= samples.size) cursor = 0
            }
            val written = track.write(chunk, 0, chunkSamples, AudioTrack.WRITE_BLOCKING)
            if (written < 0) {
              Log.w(TAG, "AudioTrack write error: $written")
              break
            }
          }
        } catch (t: Throwable) {
          Log.w(TAG, "Background music playback error", t)
        } finally {
          if (activeTrack === track) {
            activeTrack = null
          }
          runCatching {
            track?.pause()
            track?.flush()
            track?.stop()
            track?.release()
          }
        }
      }
  }

  private fun stopPlaybackLocked() {
    playbackJob?.cancel()
    playbackJob = null
    runCatching {
      activeTrack?.pause()
      activeTrack?.flush()
      activeTrack?.stop()
    }
  }

  fun release() {
    synchronized(stateLock) {
      isEnabled = false
      isForeground = false
      stopPlaybackLocked()
    }
    scope.cancel()
    audioDispatcher.close()
  }

  private fun synthesizeRoyalThemeLoop(): ShortArray {
    // 64 eighth-note steps at ~146 BPM (0.205s per step -> ~13.12s lively loop)
    val stepSamples = (SAMPLE_RATE * 0.205).toInt()
    val totalSteps = 64
    val totalSamples = stepSamples * totalSteps
    val mix = DoubleArray(totalSamples)

    val hold = -1.0
    val rest = 0.0

    // G Major / Royal Bhupali-Bilawal scale (Hz)
    val g4 = 392.00
    val b4 = 493.88
    val d5 = 587.33
    val e5 = 659.25
    val g5 = 783.99
    val a5 = 880.00
    val b5 = 987.77
    val c6 = 1046.50
    val d6 = 1174.66
    val e6 = 1318.51

    val g2 = 98.00
    val a2 = 110.00
    val b2 = 123.47
    val c3 = 130.81
    val d3 = 146.83
    val e3 = 164.81
    val fs3 = 185.00
    val g3 = 196.00

    // Catchy, rhythmic royal melody with held notes & breathing rests
    val melody =
      doubleArrayOf(
        // Bar 1 (G royal fanfare hook)
        d5, hold, g5, a5, b5, hold, g5, rest,
        // Bar 2 (Playful Em -> D answer)
        a5, b5, a5, g5, e5, hold, d5, rest,
        // Bar 3 (G -> C uplifting climb)
        g5, hold, a5, b5, d6, hold, b5, a5,
        // Bar 4 (D -> G bounce turnaround)
        g5, e5, d5, e5, g5, hold, rest, rest,
        // Bar 5 (B5 royal call)
        b5, hold, d6, b5, a5, hold, g5, rest,
        // Bar 6 (C -> D response)
        e5, g5, a5, b5, a5, hold, d5, rest,
        // Bar 7 (Ascending crown flourish)
        g5, a5, b5, d6, e6, d6, b5, a5,
        // Bar 8 (Grand royal cadence)
        g5, hold, d5, b4, g4, hold, rest, rest,
      )

    // Off-beat royal chord stabs (bars 1..8)
    val barChords =
      arrayOf(
        doubleArrayOf(g4 / 2, b4 / 2, d5 / 2),     // G
        doubleArrayOf(e5 / 4, g4 / 2, b4 / 2),     // Em
        doubleArrayOf(c5Hz() / 2, e5 / 2, g5 / 2), // C
        doubleArrayOf(d5 / 2, fs4Hz() / 2, a5 / 4),// D
        doubleArrayOf(g4 / 2, b4 / 2, d5 / 2),     // G
        doubleArrayOf(c5Hz() / 2, e5 / 2, g5 / 2), // C
        doubleArrayOf(a4Hz() / 2, c5Hz() / 2, e5 / 2), // Am
        doubleArrayOf(g4 / 2, b4 / 2, d5 / 2),     // G
      )

    // Lively octave bassline
    val bass =
      doubleArrayOf(
        g2, rest, d3, g3, g2, rest, b2, d3,
        e3, rest, b2, e3, d3, rest, a2, d3,
        c3, rest, g2, c3, g2, rest, d3, b2,
        d3, rest, fs3, a2, g2, rest, d3, rest,
        g2, rest, d3, g3, d3, rest, fs3, d3,
        c3, rest, g2, c3, d3, rest, a2, fs3,
        a2, rest, e3, c3, d3, rest, fs3, a2,
        g2, rest, d3, b2, g2, rest, d3, rest,
      )

    // 1. Lead Flute + Plucked Santoor hybrid (supports held notes with warm vibrato)
    var step = 0
    while (step < totalSteps) {
      val freq = melody[step]
      if (freq > 0.0) {
        var spanSteps = 1
        while (step + spanSteps < totalSteps && melody[step + spanSteps] == hold) {
          spanSteps++
        }
        val start = step * stepSamples
        val sustainSamples = spanSteps * stepSamples
        val releaseSamples = (stepSamples * 0.28).toInt()
        val totalLen = sustainSamples + releaseSamples
        val isSustained = spanSteps > 1
        var phase = 0.0

        for (i in 0 until totalLen) {
          val idx = (start + i) % totalSamples
          val norm = i.toDouble() / totalLen
          val attack = if (i < 180) i / 180.0 else 1.0
          val releaseEnv =
            if (i >= sustainSamples) {
              val relNorm = (i - sustainSamples).toDouble() / releaseSamples.coerceAtLeast(1)
              (1.0 - relNorm).coerceIn(0.0, 1.0)
            } else {
              1.0
            }
          val bodyDecay = if (isSustained) exp(-1.35 * norm) else exp(-3.1 * norm)
          val env = attack * bodyDecay * releaseEnv

          // Gentle expressive vibrato on held notes + crisp pluck onset
          val vibrato =
            if (isSustained && i > 3200) {
              1.0 + 0.0045 * sin(2.0 * PI * 5.6 * (i / SAMPLE_RATE.toDouble()))
            } else {
              1.0
            }
          val grace = if (i < 650) 0.97 + 0.03 * (i / 650.0) else 1.0
          phase += 2.0 * PI * (freq * vibrato * grace) / SAMPLE_RATE

          val pluckPing = exp(-12.0 * norm) * (0.42 * sin(phase * 2.0) + 0.22 * sin(phase * 3.0))
          val fluteBody = sin(phase) + 0.16 * sin(phase * 2.0) + 0.05 * sin(phase * 3.0)
          mix[idx] += (fluteBody * 0.85 + pluckPing) * env * 0.24
        }
        step += spanSteps
      } else {
        step++
      }
    }

    // 2. Syncopated off-beat chord chops (gives upbeat royal bounce)
    for (bar in 0 until 8) {
      val chord = barChords[bar]
      for (hitStep in intArrayOf(1, 3, 5, 7)) {
        val start = (bar * 8 + hitStep) * stepSamples
        val len = (stepSamples * 0.95).toInt()
        for (i in 0 until len) {
          val idx = (start + i) % totalSamples
          val norm = i.toDouble() / len
          val attack = if (i < 160) i / 160.0 else 1.0
          val env = attack * exp(-5.2 * norm)
          val t = i.toDouble() / SAMPLE_RATE
          var sum = 0.0
          for (noteFreq in chord) {
            sum += sin(2.0 * PI * noteFreq * t) + 0.18 * sin(2.0 * PI * noteFreq * 2.0 * t)
          }
          mix[idx] += sum * env * 0.048
        }
      }
    }

    // 3. Punchy octave bassline
    for (s in 0 until totalSteps) {
      val freq = bass[s]
      if (freq > 0.0) {
        val start = s * stepSamples
        val len = (stepSamples * 1.25).toInt()
        for (i in 0 until len) {
          val idx = (start + i) % totalSamples
          val norm = i.toDouble() / len
          val attack = if (i < 200) i / 200.0 else 1.0
          val env = attack * exp(-3.5 * norm)
          val t = i.toDouble() / SAMPLE_RATE
          val wave = sin(2.0 * PI * freq * t) + 0.28 * sin(2.0 * PI * freq * 2.0 * t) * exp(-4.8 * norm)
          mix[idx] += wave * env * 0.22
        }
      }
    }

    // 4. Lively dholak / tabla + ghungroo groove (Dha - Dhin Na | Dha Dha Dhin Na)
    for (s in 0 until totalSteps) {
      val beatPos = s % 8
      val start = s * stepSamples
      if (beatPos == 0 || beatPos == 3 || beatPos == 4) {
        val len = (SAMPLE_RATE * 0.11).toInt()
        val strength = if (beatPos == 0 || beatPos == 4) 0.21 else 0.15
        for (i in 0 until len) {
          val idx = (start + i) % totalSamples
          val norm = i.toDouble() / len
          val freq = 162.0 - 94.0 * norm
          val env = exp(-7.2 * norm)
          val t = i.toDouble() / SAMPLE_RATE
          mix[idx] += sin(2.0 * PI * freq * t) * env * strength
        }
      }
      if (beatPos == 2 || beatPos == 6) {
        val len = (SAMPLE_RATE * 0.055).toInt()
        for (i in 0 until len) {
          val idx = (start + i) % totalSamples
          val norm = i.toDouble() / len
          val env = exp(-11.5 * norm)
          val t = i.toDouble() / SAMPLE_RATE
          val tap =
            sin(2.0 * PI * 760.0 * t) * 0.55 +
              sin(2.0 * PI * 1160.0 * t) * 0.35 +
              sin(2.0 * PI * 1720.0 * t) * 0.22
          mix[idx] += tap * env * 0.105
        }
      }
      if (beatPos % 2 == 1) {
        val len = (SAMPLE_RATE * 0.03).toInt()
        for (i in 0 until len) {
          val idx = (start + i) % totalSamples
          val norm = i.toDouble() / len
          val env = exp(-15.5 * norm)
          val t = i.toDouble() / SAMPLE_RATE
          val jingle =
            sin(2.0 * PI * 2550.0 * t) * 0.45 +
              sin(2.0 * PI * 3780.0 * t) * 0.35 +
              sin(2.0 * PI * 5040.0 * t) * 0.20
          mix[idx] += jingle * env * 0.042
        }
      }
    }

    return ShortArray(totalSamples) { idx ->
      val shaped = tanh(mix[idx] * 1.15) * 0.62
      (shaped * Short.MAX_VALUE)
        .toInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
        .toShort()
    }
  }

  private fun a4Hz(): Double = 440.00
  private fun c5Hz(): Double = 523.25
  private fun fs4Hz(): Double = 369.99

  private companion object {
    const val TAG = "LudoMusic"
    const val SAMPLE_RATE = 44100
  }
}
