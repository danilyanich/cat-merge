package io.github.danilyanich.catmerge.audio

import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameEvent
import io.github.danilyanich.catmerge.ui.game.MergeChain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.random.Random

class SoundDirectorTest {
  @get:Rule val temp = TemporaryFolder()
  private var now = 0L
  private val cues = mutableListOf<String>()
  private val rates = mutableListOf<Float>()
  private val output = object : SoundOutput {
    override fun music(mode: MusicMode) = Unit
    override fun play(sound: SynthSound, volume: Float, rate: Float) {
      cues += sound.name
      if (sound == SynthSound.Pop) rates += rate
    }

    override fun meow(voice: Meow, volume: Float, rate: Float) {
      cues += "Meow"
    }

    override fun release() = Unit
  }
  private val director = SoundDirector(output) { now }
  private val merge = GameEvent.Merged(1, CatTier.GRAY_TABBY, 1f, 1f, 30)

  @Test fun everyBreedHasAChoiceAndAdjacentMeowsNeverRepeat() {
    val voices = Voices(Random(73))
    val calls = CatTier.entries.map { tier -> List(100) { voices.next(tier) } }
    assertTrue(calls.all { it.distinct().size >= 2 })
    assertTrue(calls.flatten().zipWithNext().none { (first, second) -> first == second })
    assertEquals(Meow.entries.toSet(), calls.flatten().toSet())
  }

  @Test fun buttonsAndBreedResponsesRespectMute() {
    director.onButton(false)
    director.onPoke(CatTier.PERSIAN)
    now += 800
    director.onPet(CatTier.SIAMESE)
    director.muted = true
    director.onButton(true)
    director.onEvent(GameEvent.WarningEnded)
    assertEquals(listOf("Button", "Purr", "Meow"), cues)
  }

  @Test
  fun pettingRespectsMuteAndSpacesPurrsAcrossCats() {
    director.muted = true
    director.onPet(CatTier.LION)
    director.onPoke(CatTier.LION)
    director.muted = false
    director.onPet(CatTier.BLACK_KITTEN)
    now = 699
    director.onPet(CatTier.LION)
    now = 700
    director.onPet(CatTier.LION)
    director.onPoke(CatTier.LION)
    assertEquals(listOf("Purr", "Purr", "Meow"), cues)
  }

  @Test
  fun consecutivePopsRiseUntilAnOctaveThenReset() {
    val chain = MergeChain()
    repeat(7) {
      director.onEvent(merge, chain.merge(now * 1_000_000))
      now += 599
    }
    now++
    director.onEvent(merge, chain.merge(now * 1_000_000))
    assertTrue(rates.take(6).zipWithNext().all { (a, b) -> b > a })
    assertEquals(listOf(2f, 2f, 1f), rates.takeLast(3))
  }

  @Test
  fun chainsKeepEveryPopButSpaceOutMeows() {
    director.onEvent(merge)
    now = 149
    director.onEvent(merge)
    now = 150
    director.onEvent(merge.copy(tier = CatTier.LION))
    assertEquals(listOf("Pop", "Meow", "Pop", "Pop", "Meow", "Chime"), cues)
  }

  @Test
  fun mutedEventsDoNotConsumeTheNextMeow() {
    director.muted = true
    director.onEvent(merge)
    director.onNewBest()
    assertTrue(cues.isEmpty())
    director.muted = false
    director.onEvent(GameEvent.LionsVanished(1f, 1f, 1000))
    assertEquals(listOf("Chime", "Meow"), cues)
  }

  @Test
  fun dropsLandingsWarningsAndRecordsHaveDistinctCues() {
    director.onEvent(GameEvent.Dropped(merge.tier, 1f))
    director.onEvent(GameEvent.Landed(1, merge.tier, 1f, 1f, 8f))
    director.onEvent(GameEvent.WarningStarted)
    director.onEvent(GameEvent.WarningEnded)
    director.onEvent(GameEvent.GameOver(30))
    director.onNewBest()
    assertEquals(listOf("Drop", "Land", "UhOh", "Relief", "Lullaby", "Chime"), cues)
  }

  @Test
  fun anUpdateReplacesCachedAudio() {
    val old = SoundCache(temp.root, 1).file(SynthSound.Pop)
    assertTrue(old.isFile)
    val fresh = SoundCache(temp.root, 2).file(SynthSound.Pop)
    assertFalse(old.exists())
    assertTrue(fresh.length() > 44)
  }
}
