package io.github.danilyanich.catmerge.audio

import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MusicTest {
  @get:Rule val temp = TemporaryFolder()

  @Test fun cachedPartsAreSeamlessAndHaveHeadroom() {
    val cache = SoundCache(temp.root, 1)
    for (part in Part.entries) {
      val pcm = cache.music(part)
      assertEquals(20 * MusicSynth.RATE, pcm.size)
      assertArrayEquals(MusicSynth.render(part), cache.music(part))
      assertTrue(pcm.maxOf { abs(it.toInt()) } in 500..20000)
      assertTrue(abs(pcm.last() - pcm.first()) < 250)
    }
  }

  @Test fun mixerWrapsAndFadesToSilence() {
    val mixer = MusicMixer(Part.entries.associateWith { MusicSynth.render(it) })
    val loop = ShortArray(MusicSynth.LENGTH + 9000)
    mixer.fill(loop, MusicMode.Calm)
    assertEquals(0, loop.first().toInt())
    assertTrue(loop.any { abs(it.toInt()) > 1000 })
    assertArrayEquals(loop.copyOfRange(6000, 9000), loop.copyOfRange(MusicSynth.LENGTH + 6000, loop.size))
    val tail = ShortArray(3000)
    mixer.fill(tail, MusicMode.Off)
    assertTrue(mixer.silent)
    assertTrue(tail.takeLast(500).all { it.toInt() == 0 })
  }
}
