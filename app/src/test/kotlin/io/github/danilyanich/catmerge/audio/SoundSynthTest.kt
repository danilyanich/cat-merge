package io.github.danilyanich.catmerge.audio

import io.github.danilyanich.catmerge.game.CatTier
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundSynthTest {
  // Subtract the energy of the low DFT bins via the Goertzel recurrence.
  private fun above700(sound: SynthSound): Double {
    val samples = SoundSynth.render(sound)
    var low = 0.0
    for (bin in 0..(700 * samples.size / SoundSynth.SAMPLE_RATE)) {
      val coefficient = 2 * kotlin.math.cos(2 * Math.PI * bin / samples.size)
      var a = 0.0
      var b = 0.0
      for (sample in samples) {
        val next = sample + coefficient * a - b
        b = a
        a = next
      }
      low += (a * a + b * b - coefficient * a * b) * (if (bin == 0) 1 else 2)
    }
    return 1 - low / (samples.size * samples.sumOf { it.toDouble() * it })
  }

  @Test fun smallSpeakerEnergy() {
    val purr = above700(SynthSound.Purr)
    val land = above700(SynthSound.Land)
    println("High energy: $purr $land")
    assertTrue(purr in 0.035..0.15)
    assertTrue(land in 0.025..0.12)
  }


  @Test
  fun everySoundIsShortLoudEnoughAndNeverClips() {
    for (sound in SynthSound.entries) {
      val samples = SoundSynth.render(sound)
      val seconds = samples.size.toDouble() / SoundSynth.SAMPLE_RATE
      val peak = samples.maxOf { abs(it.toInt()) }
      assertTrue("$sound lasts $seconds s", seconds in 0.05..2.0)
      assertTrue("$sound peaks at $peak", peak in 10_000 until Short.MAX_VALUE)
    }
  }

  @Test
  fun everySoundEndsInSilenceWithoutAClick() {
    for (sound in SynthSound.entries) {
      val samples = SoundSynth.render(sound)
      val tail = samples.takeLast(20).maxOf { abs(it.toInt()) }
      assertTrue("$sound ends at level $tail", tail < 1_500)
    }
  }

  @Test
  fun theSameSoundComesOutTheSameEveryTime() {
    assertArrayEquals(SoundSynth.render(SynthSound.Pop), SoundSynth.render(SynthSound.Pop))
  }

  @Test
  fun theWavHeaderDescribesMono16BitPcm() {
    val samples = shortArrayOf(0, 1000, -1000, 0)
    val wav = SoundSynth.wav(samples)
    val header = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)

    assertEquals("RIFF", String(wav, 0, 4))
    assertEquals(36 + 8, header.getInt(4))
    assertEquals("WAVE", String(wav, 8, 4))
    assertEquals(1, header.getShort(20).toInt()) // PCM
    assertEquals(1, header.getShort(22).toInt()) // Mono
    assertEquals(SoundSynth.SAMPLE_RATE, header.getInt(24))
    assertEquals(16, header.getShort(34).toInt())
    assertEquals("data", String(wav, 36, 4))
    assertEquals(8, header.getInt(40))
    assertEquals(1000, header.getShort(46).toInt())
    assertEquals(44 + 8, wav.size)
  }

  @Test
  fun biggerCatsMeowLowerAndEveryRateStaysPlayable() {
    val rates = CatTier.entries.map(::meowRate)
    rates.zipWithNext().forEach { (smaller, bigger) -> assertTrue(bigger < smaller) }
    assertTrue(rates.all { it in 0.5f..2f })
    assertTrue(CatTier.entries.map(::thumpRate).all { it in 0.5f..2f })
  }
}
