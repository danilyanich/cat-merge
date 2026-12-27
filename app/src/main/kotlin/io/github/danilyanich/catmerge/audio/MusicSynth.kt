package io.github.danilyanich.catmerge.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

enum class MusicMode { Off, Calm }

internal enum class Part { Bells }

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
    }
    return ShortArray(LENGTH) { (mix[it] * Short.MAX_VALUE).roundToInt().toShort() }
  }
}

/** All parts use one sample cursor, including while a part is silent. */
internal class MusicMixer(private val parts: Map<Part, ShortArray>) {
  private var cursor = 0
  private var gain = 0f
  val silent get() = gain == 0f

  fun fill(out: ShortArray, mode: MusicMode) {
    val target = if (mode == MusicMode.Off) 0f else 0.4f
    val bells = parts.getValue(Part.Bells)
    for (i in out.indices) {
      gain += (target - gain).coerceIn(-0.0002f, 0.00008f)
      out[i] = (bells[cursor] * gain).roundToInt().toShort()
      if (++cursor == MusicSynth.LENGTH) cursor = 0
    }
  }
}
