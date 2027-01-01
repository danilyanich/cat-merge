package io.github.danilyanich.catmerge.ui.game

import io.github.danilyanich.catmerge.audio.GameSounds
import io.github.danilyanich.catmerge.audio.MusicMode
import io.github.danilyanich.catmerge.data.InMemoryGameStore
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameConfig
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.game.GameEvent
import io.github.danilyanich.catmerge.ui.game.GameViewModel.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameViewModelTest {

  private class RecordingSounds : GameSounds {
    override var muted = false
    var mode = MusicMode.Off
    override fun music(mode: MusicMode) { this.mode = mode }
    val events = mutableListOf<GameEvent>()
    var newBest = 0
    var twinkles = 0
    override fun onRecordCrossed() { twinkles++ }
    val intensities = mutableListOf<Int>()
    val discoveries = mutableListOf<CatTier>()
    override fun onDiscovery(tier: CatTier) {
      discoveries += tier
    }

    override fun onEvent(event: GameEvent, intensity: Int) {
      events += event
      if (event is GameEvent.Merged) intensities += intensity
    }

    override fun onNewBest() {
      newBest++
    }

    override fun release() = Unit
    override fun onPet(tier: CatTier) = Unit
    override fun onPoke(tier: CatTier) = Unit
    override fun onButton(back: Boolean) = Unit
  }

  private var clock = 1_000_000_000L

  /** Runs display frames at 90 Hz for about [seconds]. */
  private fun GameViewModel.runFrames(seconds: Float) {
    repeat((seconds * 90).toInt()) {
      onFrame(clock)
      clock += FRAME_NANOS
    }
  }

  private companion object {
    const val FRAME_NANOS = 11_111_111L
  }

  @Test fun simultaneousMergesBuildOneChainEvenWhenMutedAndRestartResetsIt() {
    val engine = GameEngine(seed = 6)
    val sounds = RecordingSounds()
    val game = GameViewModel(engine, sounds, InMemoryGameStore())
    game.toggleSound()
    game.play()
    fun pair(x: Float) {
      engine.spawn(CatTier.BLACK_KITTEN, x, 0.42f)
      engine.spawn(CatTier.BLACK_KITTEN, x + 0.83f, 0.42f)
    }
    pair(1f)
    pair(6f)
    game.runFrames(0.05f)
    val rings = game.animations.particles.items.filter { it.kind == Particles.Kind.Ring }
    assertTrue(rings[1].size > rings[0].size)
    assertEquals(TouchFeedback.Pulse.Discovery, game.feedback.take(clock))
    game.restart()
    pair(4f)
    game.runFrames(0.05f)
    assertEquals(listOf(0, 1, 0), sounds.intensities)
  }

  @Test fun pulsesFavorDiscoveryAndNeverQueueUpAfterAChainOrPause() {
    val feedback = TouchFeedback()
    feedback.request(TouchFeedback.Pulse.Merge)
    feedback.request(TouchFeedback.Pulse.Discovery)
    feedback.request(TouchFeedback.Pulse.Merge)
    assertEquals(TouchFeedback.Pulse.Discovery, feedback.take(0L))
    feedback.request(TouchFeedback.Pulse.Merge)
    assertNull(feedback.take(179_999_999L))
    assertNull(feedback.take(180_000_000L))
    feedback.request(TouchFeedback.Pulse.Merge)
    assertEquals(TouchFeedback.Pulse.Merge, feedback.take(180_000_000L))

    val game = GameViewModel(GameEngine(seed = 6), RecordingSounds(), InMemoryGameStore())
    game.play()
    game.drop()
    game.pause()
    assertNull(game.feedback.take(clock))
  }

  @Test fun theRefillFreezesOnPauseAndResumesFromTheSavedPosition() {
    val store = InMemoryGameStore()
    val game = GameViewModel(GameEngine(seed = 7), RecordingSounds(), store)
    game.play()
    val next = game.nextTier
    game.drop()
    assertEquals(0f, game.state.refillProgress, 0f)
    game.runFrames(0.25f)
    game.aim(3f)
    val halfway = game.state.refillProgress
    assertEquals(0.5f, halfway, 0.05f)
    game.pause()
    game.runFrames(2f)
    assertEquals(halfway, game.state.refillProgress, 0f)
    val restored = GameViewModel(GameEngine(seed = 8), RecordingSounds(), store)
    assertEquals(halfway, restored.state.refillProgress, 0.001f)
    restored.play()
    restored.runFrames(0.35f)
    assertEquals(next, restored.state.heldTier)
    assertEquals(3f, restored.state.aimX, 0f)
    assertEquals(1f, restored.state.refillProgress, 0f)
  }

  @Test
  fun onlyTheFirstDropOfATierCelebratesEvenAfterRestart() {
    val sounds = RecordingSounds()
    val store = InMemoryGameStore()
    val engine = GameEngine(GameConfig(spawnWeights = listOf(1, 0, 0, 0, 0)), seed = 12)
    val game = GameViewModel(engine, sounds, store)
    game.play()
    game.drop()
    assertTrue(game.animations.particles.items.any { it.kind == Particles.Kind.Sparkle })
    game.home()
    game.openGallery()
    game.home()
    game.play()
    game.restart()
    game.drop()
    assertEquals(listOf(CatTier.BLACK_KITTEN), sounds.discoveries)
    assertFalse(store.collection.unseen)
  }

  @Test
  fun visitingTheGalleryKeepsThePileAndDoesNotCountADropAsAMerge() {
    val store = InMemoryGameStore()
    val game = GameViewModel(GameEngine(seed = 9), RecordingSounds(), store)
    val tier = game.state.heldTier!!
    game.play()
    game.drop()
    game.pause()
    game.home()
    assertTrue(store.collection.unseen)
    game.openGallery()
    assertEquals(Screen.Gallery, game.screen)
    assertFalse(store.collection.unseen)
    game.drop()
    game.runFrames(1f)
    assertEquals(0.0, game.state.time, 0.0)
    game.home()
    game.play()
    assertEquals(tier, game.state.cats.single().tier)
    assertEquals(mapOf(tier to 0), game.collection.counts)
  }

  @Test
  fun theGameWaitsForThePlayButton() {
    val viewModel = GameViewModel(GameEngine(GameConfig(), seed = 1), RecordingSounds(), InMemoryGameStore())
    assertEquals(Screen.Menu, viewModel.screen)

    viewModel.runFrames(1f)
    assertEquals(0.0, viewModel.state.time, 0.0)

    viewModel.play()
    viewModel.runFrames(1f)
    assertTrue(viewModel.state.time > 0.9)
  }

  @Test
  fun activePlayCheckpointsWithoutPausing() {
    val store = InMemoryGameStore()
    val game = GameViewModel(GameEngine(seed = 7), RecordingSounds(), store)
    game.play()
    game.drop()
    game.runFrames(19f)
    assertNull(store.savedGame)
    game.runFrames(2f)
    assertEquals(Screen.Playing, game.screen)
    assertEquals(1, store.savedGame!!.cats.size)
    game.runFrames(20f)
    assertTrue(store.savedGame!!.time >= 40)
    game.restart()
    assertNull(store.savedGame)
  }

  @Test
  fun pausingSavesThePileAndANewViewModelRestoresIt() {
    val store = InMemoryGameStore()
    val first = GameViewModel(GameEngine(GameConfig(), seed = 2), RecordingSounds(), store)
    first.play()
    first.drop()
    first.runFrames(1.5f)

    first.pause()

    val saved = store.savedGame
    assertNotNull(saved)
    val second = GameViewModel(GameEngine(GameConfig(), seed = 3), RecordingSounds(), store)
    assertEquals(Screen.Menu, second.screen)
    assertEquals(first.collection, second.collection)
    second.play()
    assertEquals(Screen.Playing, second.screen)
    assertEquals(saved!!.cats.map { it.tier }, second.state.cats.map { it.tier })
    assertTrue(second.hasProgress)
  }

  @Test
  fun theVictoryPortraitIncludesDropsEvenIfNothingMerged() {
    val config = GameConfig(dangerLineY = 0.6f, spawnWeights = listOf(0, 0, 0, 0, 1))
    val game = GameViewModel(GameEngine(config, seed = 4), RecordingSounds(), InMemoryGameStore())
    game.play()
    game.drop()
    game.runFrames(6f)
    assertEquals(Screen.GameOver, game.screen)
    assertEquals(0, game.score)
    assertEquals(CatTier.SIAMESE, game.biggestTier)
    game.restart()
    assertNull(game.biggestTier)
  }

  @Test
  fun theGameOverKeepsANewBestScoreAndForgetsTheSave() {
    val store = InMemoryGameStore().apply { bestScore = 5 }
    val sounds = RecordingSounds()
    val engine = GameEngine(GameConfig(dangerLineY = 0.6f), seed = 4)
    val viewModel = GameViewModel(engine, sounds, store)
    viewModel.play()
    // Two kittens merge for 10 points; the white kitten then sits above the low yarn line.
    engine.spawn(CatTier.BLACK_KITTEN, 4f, CatTier.BLACK_KITTEN.radius)
    engine.spawn(CatTier.BLACK_KITTEN, 4f + 2 * CatTier.BLACK_KITTEN.radius - 0.01f, CatTier.BLACK_KITTEN.radius)

    viewModel.runFrames(4f)

    assertEquals(Screen.GameOver, viewModel.screen)
    assertEquals(10, store.bestScore)
    assertEquals(10, viewModel.bestScore)
    assertTrue(viewModel.isNewBest)
    assertNull(store.savedGame)
    assertEquals(1, sounds.newBest)
    assertTrue(sounds.events.any { it is GameEvent.GameOver })
    viewModel.home()
    viewModel.play()
    assertEquals(Screen.Playing, viewModel.screen)
    assertTrue(viewModel.state.cats.isEmpty())
    assertEquals(1, viewModel.collection.counts[CatTier.BLACK_KITTEN])
  }

  @Test
  fun passingARecordTwinklesOnceEvenAcrossRestore() {
    val store = InMemoryGameStore().apply { bestScore = 5 }
    val sounds = RecordingSounds()
    val engine = GameEngine(seed = 6)
    val game = GameViewModel(engine, sounds, store)
    game.play()
    for (x in listOf(2f, 7f)) {
      engine.spawn(CatTier.BLACK_KITTEN, x, 0.42f)
      engine.spawn(CatTier.BLACK_KITTEN, x + 0.83f, 0.42f)
      game.runFrames(1f)
    }
    assertEquals(1, game.crownPop)
    game.pause()
    val restored = GameViewModel(GameEngine(seed = 2), sounds, store)
    restored.play()
    restored.runFrames(1f)
    assertEquals(1, sounds.twinkles)
    assertEquals(0, restored.crownPop)
  }

  @Test
  fun restartingKeepsTheCrownWithoutPlayingGameOver() {
    val store = InMemoryGameStore()
    val sounds = RecordingSounds()
    val engine = GameEngine(seed = 6)
    val game = GameViewModel(engine, sounds, store)
    game.play()
    engine.spawn(CatTier.BLACK_KITTEN, 4f, 0.42f)
    engine.spawn(CatTier.BLACK_KITTEN, 4.83f, 0.42f)
    game.runFrames(1f)
    game.pause()
    game.restart()
    assertEquals(10, game.bestScore)
    assertEquals(0, sounds.newBest)
    game.restart()
    assertEquals(10, store.bestScore)
  }

  @Test
  fun restartStartsAnEmptyGame() {
    val viewModel = GameViewModel(GameEngine(GameConfig(), seed = 5), RecordingSounds(), InMemoryGameStore())
    viewModel.play()
    viewModel.drop()
    viewModel.runFrames(1f)

    viewModel.restart()

    assertEquals(Screen.Playing, viewModel.screen)
    assertTrue(viewModel.state.cats.isEmpty())
    assertEquals(0, viewModel.score)
    assertFalse(viewModel.hasProgress)
  }

  @Test
  fun musicTracksWarningPauseGameOverAndReplay() {
    val sounds = RecordingSounds()
    val engine = GameEngine(GameConfig(dangerLineY = 0.5f), seed = 12)
    val game = GameViewModel(engine, sounds, InMemoryGameStore())
    game.onAppVisible()
    game.play()
    assertEquals(MusicMode.Play, sounds.mode)
    engine.spawn(CatTier.BLACK_KITTEN, 4f, 0.42f)
    game.runFrames(0.6f)
    assertEquals(MusicMode.Warning, sounds.mode)
    game.pause()
    assertEquals(MusicMode.Calm, sounds.mode)
    game.play()
    assertEquals(MusicMode.Warning, sounds.mode)
    game.runFrames(3f)
    assertEquals(MusicMode.Off, sounds.mode)
    game.home()
    game.openGallery()
    assertEquals(MusicMode.Calm, sounds.mode)
    game.home()
    game.play()
    assertEquals(MusicMode.Play, sounds.mode)
  }

  @Test
  fun musicHasItsOwnSwitchAndPausesWhenHidden() {
    val store = InMemoryGameStore()
    val sounds = RecordingSounds()
    val game = GameViewModel(GameEngine(seed = 7), sounds, store)
    game.onAppVisible()
    game.toggleSound()
    assertEquals(MusicMode.Calm, sounds.mode)
    game.onAppHidden()
    assertEquals(MusicMode.Off, sounds.mode)
    game.onAppVisible()
    assertEquals(MusicMode.Calm, sounds.mode)
    assertTrue(sounds.muted)
    game.toggleMusic()
    game.toggleSound()
    game.onAppHidden()
    assertTrue(sounds.muted)
    assertTrue(store.soundOn)
    game.onAppVisible()
    assertFalse(sounds.muted)
    assertEquals(MusicMode.Off, sounds.mode)
    assertFalse(GameViewModel(GameEngine(seed = 8), sounds, store).musicOn)
  }

  @Test
  fun theSoundSettingIsRememberedAndMutesTheSounds() {
    val store = InMemoryGameStore()
    val sounds = RecordingSounds()
    val viewModel = GameViewModel(GameEngine(GameConfig(), seed = 6), sounds, store)

    viewModel.toggleSound()

    assertFalse(viewModel.soundOn)
    assertFalse(store.soundOn)
    assertTrue(sounds.muted)
    assertTrue("A new view model starts muted", GameViewModel(GameEngine(GameConfig(), seed = 7), sounds, store).soundOn.not())
  }

  @Test
  fun dropsOnlyWorkDuringPlay() {
    val viewModel = GameViewModel(GameEngine(GameConfig(), seed = 8), RecordingSounds(), InMemoryGameStore())
    viewModel.drop()
    assertTrue(viewModel.state.cats.isEmpty())

    viewModel.play()
    viewModel.drop()
    assertEquals(1, viewModel.state.cats.size)
  }
}
