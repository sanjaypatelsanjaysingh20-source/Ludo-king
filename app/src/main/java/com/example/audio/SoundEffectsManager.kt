package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SoundEffectsManager {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  @Volatile var enabled: Boolean = true

  fun playDiceRoll() {
    if (!enabled) return
    playSequence(listOf(340.0 to 35, 460.0 to 35, 400.0 to 35, 560.0 to 45))
  }

  fun playStepHop(stepIndex: Int = 0) {
    if (!enabled) return
    val baseFreq = 540.0 + (stepIndex % 6) * 45.0
    playTone(freqHz = baseFreq, durationMs = 55, volume = 0.40f)
  }

  fun playCapture() {
    if (!enabled) return
    playSequence(listOf(390.0 to 70, 240.0 to 130))
  }

  fun playHomeChime() {
    if (!enabled) return
    playSequence(listOf(523.25 to 75, 659.25 to 75, 783.99 to 140))
  }

  fun playVictoryFanfare() {
    if (!enabled) return
    playSequence(listOf(523.25 to 95, 659.25 to 95, 783.99 to 95, 1046.5 to 280))
  }

  private fun playTone(freqHz: Double, durationMs: Int, volume: Float = 0.42f) {
    if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
    scope.launch {
      runCatching {
        val count = (SAMPLE_RATE * durationMs / 1000).coerceAtLeast(1)
        val buffer = ShortArray(count)
        for (i in 0 until count) {
          val t = i.toDouble() / SAMPLE_RATE
          val attack = if (i < 90) i / 90.0 else 1.0
          val envelope = attack * exp(-4.5 * i / count)
          val wave = sin(2.0 * PI * freqHz * t) + 0.25 * sin(2.0 * PI * freqHz * 2.0 * t)
          val sample = wave * envelope * volume
          buffer[i] =
            (sample * Short.MAX_VALUE)
              .toInt()
              .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
              .toShort()
        }
        writePcm(buffer)
      }
    }
  }

  private fun playSequence(notes: List<Pair<Double, Int>>) {
    if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
    scope.launch {
      runCatching {
        val chunks =
          notes.map { (freq, ms) ->
            val count = (SAMPLE_RATE * ms / 1000).coerceAtLeast(1)
            ShortArray(count) { i ->
              val t = i.toDouble() / SAMPLE_RATE
              val attack = if (i < 90) i / 90.0 else 1.0
              val envelope = attack * exp(-3.6 * i / count)
              val wave = sin(2.0 * PI * freq * t) + 0.22 * sin(2.0 * PI * freq * 2.0 * t)
              val sample = wave * envelope * 0.42
              (sample * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            }
          }
        val totalSize = chunks.sumOf { it.size }
        val combined = ShortArray(totalSize)
        var offset = 0
        for (chunk in chunks) {
          chunk.copyInto(combined, offset)
          offset += chunk.size
        }
        writePcm(combined)
      }
    }
  }

  private suspend fun writePcm(samples: ShortArray) {
    val byteCount = samples.size * 2
    val minBuffer =
      AudioTrack.getMinBufferSize(
        SAMPLE_RATE,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
      )
    if (minBuffer <= 0) return

    val track =
      AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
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
        .setBufferSizeInBytes(maxOf(minBuffer, byteCount))
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()

    try {
      if (track.state != AudioTrack.STATE_INITIALIZED) return
      track.write(samples, 0, samples.size)
      track.play()
      val waitMs = (samples.size * 1000L / SAMPLE_RATE) + 45L
      delay(waitMs)
    } finally {
      runCatching {
        track.stop()
        track.release()
      }
    }
  }

  private companion object {
    const val SAMPLE_RATE = 44100
  }
}
