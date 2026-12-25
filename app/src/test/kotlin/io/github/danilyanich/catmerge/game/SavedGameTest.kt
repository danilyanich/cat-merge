package io.github.danilyanich.catmerge.game

import io.github.danilyanich.catmerge.data.decodeSavedGame
import io.github.danilyanich.catmerge.data.encodeSavedGame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedGameTest {

  private fun playedEngine(): GameEngine {
    val engine = GameEngine(GameConfig(dangerLineY = 1000f), seed = 21)
    repeat(12) { index ->
      engine.aim(1.5f + index * 0.6f)
      engine.drop()
      engine.advanceUntil { engine.heldTier != null }
    }
    engine.advance(0.3f)
    return engine
  }

  @Test
  fun aRestoredGameHasTheSamePileScoreAndDropper() {
    val original = playedEngine()
    val saved = original.snapshot()

    val restored = GameEngine(GameConfig(dangerLineY = 1000f), seed = 99)
    restored.restore(saved)

    assertEquals(original.score, restored.score)
    assertEquals(original.heldTier, restored.heldTier)
    assertEquals(original.nextTier, restored.nextTier)
    assertEquals(original.aimX, restored.aimX, 1e-6f)
    assertEquals(original.biggestTier, restored.biggestTier)
    assertEquals(original.time, restored.time, 1e-9)
    assertEquals(original.cats.map { it.tier }, restored.cats.map { it.tier })
    original.cats.zip(restored.cats).forEach { (a, b) ->
      assertEquals(a.x, b.x, 1e-6f)
      assertEquals(a.y, b.y, 1e-6f)
      assertEquals(a.angle, b.angle, 1e-6f)
      assertEquals(a.bornAt, b.bornAt, 1e-9)
    }
  }

  @Test
  fun aRestoredGamePlaysOn() {
    val restored = GameEngine(GameConfig(dangerLineY = 1000f), seed = 5)
    restored.restore(playedEngine().snapshot())

    restored.advance(3f)
    restored.drop()
    restored.advance(2f)

    assertTrue(restored.cats.all { it.x.isFinite() && it.y.isFinite() && it.y > 0f })
    assertEquals(GameEngine.Phase.Playing, restored.phase)
  }

  @Test
  fun theSaveSurvivesTheTripThroughJson() {
    val saved = playedEngine().snapshot()
    assertEquals(saved, decodeSavedGame(encodeSavedGame(saved)))
  }

  @Test
  fun aDamagedOrOutdatedSaveStartsAFreshGame() {
    assertNull(decodeSavedGame("this is not a saved game"))
    val outdated = encodeSavedGame(playedEngine().snapshot().copy(version = SavedGame.CURRENT_VERSION + 1))
    assertNull(decodeSavedGame(outdated))
  }
}
