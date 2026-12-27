package io.github.danilyanich.catmerge.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

enum class MusicMode { Off, Calm, Play, Warning }

internal enum class Part { Bells, Arpeggio, Ticks }

/** Eight bars of original music in 4/4. Each slot is an eighth note at 96 bpm. */
internal object MusicSynth {
  const val RATE = 22_050
  const val LENGTH = RATE * 20

  fun render(part: Part): ShortArray {
    val mix = DoubleArray(LENGTH)
    fun note(slot: Int, pitch: Int, gain: Double, decay: Double) {
      val start = slot * LENGTH / 64
      val frequency = 440 * 2.0.pow((pitch - 69) / 12.0)
      val duration = (RATE * decay * 7).roundToInt()
      for (i in 0 until duration) {
        val t = i.toDouble() / RATE
        val phase = 2 * PI * frequency * t
        val envelope = minOf(t / 0.012, 1.0, (duration - i) / 440.0) * exp(-t / decay)
        // Wrap the release of each bell into the next pass through the loop.
        mix[(start + i) % LENGTH] += gain * envelope * (sin(phase) + 0.24 * sin(2 * phase) + 0.08 * sin(3.01 * phase))
      }
    }

    val bass = intArrayOf(50, 47, 43, 45, 50, 54, 43, 45)
    when (part) {
      Part.Bells -> {
        val bars = listOf(
          intArrayOf(0, 0, 69, 74, 0, 78, 76, 0),
          intArrayOf(71, 0, 0, 66, 0, 0, 69, 0),
          intArrayOf(67, 0, 74, 0, 0, 71, 78, 0),
          intArrayOf(76, 0, 0, 0, 73, 0, 0, 0),
          intArrayOf(0, 69, 0, 74, 78, 0, 0, 81),
          intArrayOf(78, 0, 0, 73, 0, 69, 0, 0),
          intArrayOf(71, 0, 67, 0, 74, 0, 0, 76),
          intArrayOf(73, 0, 0, 69, 0, 0, 0, 64),
        )
        bars.forEachIndexed { bar, notes ->
          note(bar * 8, bass[bar], 0.105, 0.48)
          notes.forEachIndexed { slot, pitch ->
            if (pitch != 0) note(bar * 8 + slot, pitch, if (slot % 2 == 0) 0.15 else 0.12, 0.29)
          }
        }
      }
      Part.Arpeggio -> {
        val chords = listOf(
          intArrayOf(62, 66, 69), intArrayOf(59, 62, 66),
          intArrayOf(55, 59, 62), intArrayOf(57, 61, 64),
          intArrayOf(62, 66, 69), intArrayOf(54, 57, 61),
          intArrayOf(55, 59, 62), intArrayOf(57, 61, 64),
        )
        chords.forEachIndexed { bar, chord ->
          intArrayOf(0, 1, 2, 1).forEachIndexed { index, voice ->
            note(bar * 8 + 1 + 2 * index, chord[voice], 0.065, 0.145)
          }
        }
      }
      Part.Ticks -> repeat(32) { beat ->
        note(beat * 2, if (beat % 2 == 0) 84 else 77, 0.085, 0.044)
      }
    }
    return ShortArray(LENGTH) { (mix[it] * Short.MAX_VALUE).roundToInt().toShort() }
  }
}

/** All parts use one sample cursor, including while a part is silent. */
internal class MusicMixer(private val parts: Map<Part, ShortArray>) {
  private var cursor = 0
  private var bellsGain = 0f
  private var playGain = 0f
  private var tickGain = 0f
  val silent get() = bellsGain == 0f && playGain == 0f && tickGain == 0f

  private fun approach(gain: Float, target: Float) = gain + (target - gain).coerceIn(-0.0002f, 0.00008f)

  fun fill(out: ShortArray, mode: MusicMode) {
    val bellsTarget = if (mode == MusicMode.Off) 0f else 0.4f
    val playTarget = if (mode == MusicMode.Play || mode == MusicMode.Warning) 0.4f else 0f
    val tickTarget = if (mode == MusicMode.Warning) 0.4f else 0f
    val bells = parts.getValue(Part.Bells)
    val play = parts.getValue(Part.Arpeggio)
    val ticks = parts.getValue(Part.Ticks)
    for (i in out.indices) {
      bellsGain = approach(bellsGain, bellsTarget)
      playGain = approach(playGain, playTarget)
      tickGain = approach(tickGain, tickTarget)
      val sample = bells[cursor] * bellsGain + play[cursor] * playGain + ticks[cursor] * tickGain
      out[i] = sample.roundToInt().coerceIn(-32768, 32767).toShort()
      if (++cursor == MusicSynth.LENGTH) cursor = 0
    }
  }
}
